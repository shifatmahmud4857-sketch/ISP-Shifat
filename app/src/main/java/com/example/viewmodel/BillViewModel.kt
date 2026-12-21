package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.BackupManager
import com.example.data.BillDatabase
import com.example.data.BillPrefs
import com.example.data.BillPreferences
import com.example.data.BillRecordEntity
import com.example.data.BillRepository
import com.example.data.DailyTotalItem
import com.example.data.DashboardState
import com.example.data.DateUtils
import com.example.data.MonthlyReport
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class BillViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val database = BillDatabase.getInstance(context)
    private val prefs = BillPreferences(context)
    private val backupManager = BackupManager(context)
    private val repository = BillRepository(database, prefs, backupManager)

    val appPrefs: StateFlow<BillPrefs> = repository.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BillPrefs()
    )

    val allBills: StateFlow<List<BillRecordEntity>> = repository.allBillsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    private val _selectedYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
    val selectedYearMonth: StateFlow<String> = _selectedYearMonth.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val dashboardState: StateFlow<DashboardState> = allBills.map { bills ->
        val today = DateUtils.todayEpochDay()
        val currentYm = DateUtils.currentYearMonth()
        val todayBills = bills.filter { it.collectionDateEpochDay == today }
        val monthBills = bills.filter { it.yearMonth == currentYm }
        DashboardState(
            todayEpochDay = today,
            currentYearMonth = currentYm,
            todayTotalMinor = todayBills.sumOf { it.amountMinor },
            todayBillCount = todayBills.size,
            monthTotalMinor = monthBills.sumOf { it.amountMinor },
            monthBillCount = monthBills.size,
            currentMonthReport = DateUtils.buildMonthlyReport(currentYm, bills)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DashboardState(
            todayEpochDay = DateUtils.todayEpochDay(),
            currentYearMonth = DateUtils.currentYearMonth(),
            todayTotalMinor = 0L,
            todayBillCount = 0,
            monthTotalMinor = 0L,
            monthBillCount = 0,
            currentMonthReport = DateUtils.buildMonthlyReport(DateUtils.currentYearMonth(), emptyList())
        )
    )

    val dailyTotals: StateFlow<List<DailyTotalItem>> = allBills.map { bills ->
        bills.groupBy { it.collectionDateEpochDay }
            .entries
            .sortedByDescending { it.key }
            .map { (epochDay, dayBills) ->
                DailyTotalItem(
                    epochDay = epochDay,
                    totalMinor = dayBills.sumOf { it.amountMinor },
                    billCount = dayBills.size,
                    uniqueCustomerCount = dayBills.map { it.customerId.trim().lowercase() }.distinct().size
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val monthlyReport: StateFlow<MonthlyReport> = combine(
        _selectedYearMonth,
        allBills
    ) { ym, bills ->
        DateUtils.buildMonthlyReport(ym, bills)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DateUtils.buildMonthlyReport(DateUtils.currentYearMonth(), emptyList())
    )

    val filteredBills: StateFlow<List<BillRecordEntity>> = combine(
        allBills,
        _searchQuery
    ) { bills, query ->
        val q = query.trim().lowercase()
        if (q.isBlank()) {
            bills
        } else {
            bills.filter {
                it.customerId.lowercase().contains(q) ||
                    it.customerName.lowercase().contains(q)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun shiftMonth(delta: Int) {
        _selectedYearMonth.value = DateUtils.shiftYearMonth(_selectedYearMonth.value, delta)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveBill(
        existing: BillRecordEntity?,
        customerId: String,
        customerName: String,
        amountMinor: Long,
        collectionDateEpochDay: Long,
        successMsg: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val result: Result<Any> = if (existing == null) {
                repository.addBill(customerId, customerName, amountMinor, collectionDateEpochDay)
            } else {
                repository.updateBill(existing, customerId, customerName, amountMinor, collectionDateEpochDay)
            }
            result.onSuccess {
                _messages.tryEmit(successMsg)
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Error saving bill")
            }
        }
    }

    fun deleteBill(bill: BillRecordEntity, deletedMsg: String) {
        viewModelScope.launch {
            repository.deleteBill(bill)
                .onSuccess { _messages.tryEmit(deletedMsg) }
                .onFailure { err -> _messages.tryEmit(err.message ?: "Delete failed") }
        }
    }

    fun exportBackupToUri(uri: Uri, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            repository.exportBackupToUri(uri)
                .onSuccess { _messages.tryEmit(successMsg) }
                .onFailure { _messages.tryEmit(errorMsg) }
        }
    }

    fun shareBackup(errorMsg: String, onReady: (File) -> Unit) {
        viewModelScope.launch {
            repository.createShareableBackup()
                .onSuccess { onReady(it) }
                .onFailure { _messages.tryEmit(errorMsg) }
        }
    }

    fun shareBackupFile(file: File, chooserTitle: String) {
        backupManager.shareBackupFile(file, chooserTitle)
    }

    fun restoreFromUri(uri: Uri, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            repository.restoreFromUri(uri)
                .onSuccess { _messages.tryEmit(successMsg) }
                .onFailure { _messages.tryEmit(errorMsg) }
        }
    }
}
