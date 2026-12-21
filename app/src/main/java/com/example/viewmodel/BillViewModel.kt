package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.AuditLogEntity
import com.example.data.BackupManager
import com.example.data.BillConstants
import com.example.data.BillDatabase
import com.example.data.BillPrefs
import com.example.data.BillPreferences
import com.example.data.BillRecordEntity
import com.example.data.BillRepository
import com.example.data.CustomerHistorySummary
import com.example.data.DailyTotalItem
import com.example.data.DashboardState
import com.example.data.DateUtils
import com.example.data.MonthlyReport
import com.example.data.OfficeHandoverSummary
import com.example.data.PinSecurityUtils
import com.example.data.ReportExporter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.allAuditLogsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    // Security Auto-Lock state (1 hour timeout or manual lock)
    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _authReady = MutableStateFlow(false)
    val authReady: StateFlow<Boolean> = _authReady.asStateFlow()

    // Month/Date selections
    private val _selectedYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
    val selectedYearMonth: StateFlow<String> = _selectedYearMonth.asStateFlow()

    private val _selectedHandoverDate = MutableStateFlow(DateUtils.todayEpochDay())
    val selectedHandoverDate: StateFlow<Long> = _selectedHandoverDate.asStateFlow()

    private val _selectedYear = MutableStateFlow(DateUtils.currentYear())
    val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

    val dashboardState: StateFlow<DashboardState> = allBills.map { bills ->
        val today = DateUtils.todayEpochDay()
        val currentYm = DateUtils.currentYearMonth()
        val todayBills = bills.filter { it.collectionDateEpochDay == today }
        val monthBills = bills.filter { it.yearMonth == currentYm }
        val todayTotal = todayBills.sumOf { it.amountMinor }
        val todayHanded = todayBills.filter { it.isHandedOver }.sumOf { it.amountMinor }
        val totalPendingAll = bills.filter { !it.isHandedOver }.sumOf { it.amountMinor }

        DashboardState(
            todayEpochDay = today,
            currentYearMonth = currentYm,
            todayTotalMinor = todayTotal,
            todayBillCount = todayBills.size,
            todayCustomerCount = todayBills.map { it.customerId.uppercase() }.distinct().size,
            todayHandedOverMinor = todayHanded,
            todayPendingMinor = todayTotal - todayHanded,
            totalPendingAllMinor = totalPendingAll,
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
            todayCustomerCount = 0,
            todayHandedOverMinor = 0L,
            todayPendingMinor = 0L,
            totalPendingAllMinor = 0L,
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
                val total = dayBills.sumOf { it.amountMinor }
                val handedBills = dayBills.filter { it.isHandedOver }
                val handed = handedBills.sumOf { it.amountMinor }
                DailyTotalItem(
                    epochDay = epochDay,
                    totalMinor = total,
                    handedOverMinor = handed,
                    pendingMinor = total - handed,
                    billCount = dayBills.size,
                    handedOverCount = handedBills.size,
                    pendingCount = dayBills.size - handedBills.size,
                    uniqueCustomerCount = dayBills.map { it.customerId.uppercase() }.distinct().size
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val monthlyReport: StateFlow<MonthlyReport> = combine(_selectedYearMonth, allBills) { ym, bills ->
        DateUtils.buildMonthlyReport(ym, bills)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DateUtils.buildMonthlyReport(DateUtils.currentYearMonth(), emptyList())
    )

    val handoverSummary: StateFlow<OfficeHandoverSummary> = combine(_selectedHandoverDate, allBills) { day, bills ->
        DateUtils.buildOfficeHandoverSummary(day, bills)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DateUtils.buildOfficeHandoverSummary(DateUtils.todayEpochDay(), emptyList())
    )

    val customerHistories: StateFlow<List<CustomerHistorySummary>> = allBills.map { bills ->
        bills.groupBy { it.customerId.uppercase() }
            .entries
            .sortedBy { it.key }
            .map { (cid, list) ->
                val latest = list.maxWithOrNull(compareBy({ it.collectionDateEpochDay }, { it.createdAtMillis }))
                CustomerHistorySummary(
                    customerId = cid,
                    customerName = latest?.customerName ?: cid,
                    address = latest?.address ?: "",
                    totalBills = list.size,
                    totalAmountMinor = list.sumOf { it.amountMinor },
                    lastCollectionEpochDay = latest?.collectionDateEpochDay ?: 0L,
                    bills = list.sortedWith(compareByDescending<BillRecordEntity> { it.collectionDateEpochDay }.thenByDescending { it.createdAtMillis })
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            evaluateAutoLock()
            _authReady.value = true
        }
    }

    /**
     * Checks whether the app should lock based on manual lock OR >= 1 hour elapsed since last activity.
     */
    fun evaluateAutoLock() {
        viewModelScope.launch {
            val current = prefs.getOnce()
            if (current.pinEnabled && current.hasPin) {
                val now = System.currentTimeMillis()
                val elapsed = now - current.lastActiveMillis
                val timedOut = current.lastActiveMillis == 0L || elapsed >= BillConstants.AUTO_LOCK_TIMEOUT_MILLIS
                if (current.isManuallyLocked || timedOut) {
                    _isLocked.value = true
                } else {
                    _isLocked.value = false
                    prefs.recordActiveNow()
                }
            } else {
                _isLocked.value = false
            }
        }
    }

    fun recordActivityIfUnlocked() {
        if (!_isLocked.value && appPrefs.value.pinEnabled && appPrefs.value.hasPin) {
            viewModelScope.launch { prefs.recordActiveNow() }
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val current = appPrefs.value
        val ok = PinSecurityUtils.verifyPin(pin, current.pinSalt, current.pinHash)
        if (ok) {
            _isLocked.value = false
            viewModelScope.launch { prefs.setManuallyLocked(false) }
        }
        return ok
    }

    fun lockAppNow() {
        if (appPrefs.value.hasPin) {
            _isLocked.value = true
            viewModelScope.launch { prefs.setManuallyLocked(true) }
        }
    }

    fun setPin(pin: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            prefs.setPin(pin)
            _isLocked.value = false
            onDone()
        }
    }

    fun setPinEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setPinEnabled(enabled)
            if (!enabled) _isLocked.value = false
        }
    }

    fun removePin() {
        viewModelScope.launch {
            prefs.removePin()
            _isLocked.value = false
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun setSelectedMonth(yearMonth: String) {
        _selectedYearMonth.value = yearMonth
    }

    fun shiftMonth(delta: Int) {
        _selectedYearMonth.value = DateUtils.shiftYearMonth(_selectedYearMonth.value, delta)
    }

    fun setHandoverDate(epochDay: Long) {
        _selectedHandoverDate.value = epochDay
    }

    fun setSelectedYear(year: Int) {
        _selectedYear.value = year
    }

    suspend fun findLatestCustomer(rawCustomerId: String): BillRecordEntity? =
        repository.findLatestCustomer(rawCustomerId)

    suspend fun checkDuplicateInMonth(rawCustomerId: String, epochDay: Long): Boolean =
        repository.isDuplicateInMonth(rawCustomerId, epochDay)

    fun saveNewBill(
        rawCustomerId: String,
        customerName: String,
        address: String,
        amountMinor: Long,
        epochDay: Long,
        isDuplicate: Boolean,
        successMsg: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addBill(rawCustomerId, customerName, address, amountMinor, epochDay, isDuplicate)
                .onSuccess {
                    recordActivityIfUnlocked()
                    _messages.tryEmit(successMsg)
                    onDone()
                }
                .onFailure { err -> _messages.tryEmit(err.message ?: "Save failed") }
        }
    }

    fun updateBill(
        existing: BillRecordEntity,
        rawCustomerId: String,
        customerName: String,
        address: String,
        amountMinor: Long,
        epochDay: Long,
        successMsg: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateBillWithAudit(existing, rawCustomerId, customerName, address, amountMinor, epochDay)
                .onSuccess {
                    recordActivityIfUnlocked()
                    _messages.tryEmit(successMsg)
                    onDone()
                }
                .onFailure { err -> _messages.tryEmit(err.message ?: "Update failed") }
        }
    }

    fun deleteBill(bill: BillRecordEntity, deletedMsg: String) {
        viewModelScope.launch {
            repository.deleteBillWithAudit(bill)
                .onSuccess {
                    recordActivityIfUnlocked()
                    _messages.tryEmit(deletedMsg)
                }
                .onFailure { err -> _messages.tryEmit(err.message ?: "Delete failed") }
        }
    }

    fun toggleHandover(bill: BillRecordEntity, checked: Boolean) {
        viewModelScope.launch {
            repository.setHandoverStatus(bill.id, checked)
                .onSuccess { recordActivityIfUnlocked() }
                .onFailure { err -> _messages.tryEmit(err.message ?: "Update failed") }
        }
    }

    fun exportDailyPdf(
        epochDay: Long,
        targetUri: Uri?,
        successMsg: String,
        errorMsg: String,
        onShareFile: ((File) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val dayBills = allBills.value.filter { it.collectionDateEpochDay == epochDay }
            ReportExporter.exportBillsPdf(
                context = context,
                title = "Bill Collect - Daily Report",
                periodLabel = DateUtils.formatDate(epochDay, AppLanguage.EN),
                bills = dayBills,
                fileNamePrefix = "bill_daily_${DateUtils.formatDateIso(epochDay)}",
                targetUri = targetUri
            ).onSuccess { file ->
                _messages.tryEmit(successMsg)
                if (file != null && onShareFile != null) onShareFile(file)
            }.onFailure { _messages.tryEmit(errorMsg) }
        }
    }

    fun exportMonthlyPdf(
        yearMonth: String,
        includeSummaryOnly: Boolean,
        targetUri: Uri?,
        successMsg: String,
        errorMsg: String,
        onShareFile: ((File) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = if (includeSummaryOnly) {
                val report = DateUtils.buildMonthlyReport(yearMonth, allBills.value)
                ReportExporter.exportMonthlySummaryPdf(
                    context = context,
                    report = report,
                    fileNamePrefix = "bill_monthly_summary_$yearMonth",
                    targetUri = targetUri
                )
            } else {
                val monthBills = allBills.value.filter { it.yearMonth == yearMonth }
                ReportExporter.exportBillsPdf(
                    context = context,
                    title = "Bill Collect - Monthly Report",
                    periodLabel = DateUtils.formatMonthLabel(yearMonth, AppLanguage.EN),
                    bills = monthBills,
                    fileNamePrefix = "bill_monthly_detail_$yearMonth",
                    targetUri = targetUri
                )
            }
            result.onSuccess { file ->
                _messages.tryEmit(successMsg)
                if (file != null && onShareFile != null) onShareFile(file)
            }.onFailure { _messages.tryEmit(errorMsg) }
        }
    }

    fun exportCsv(
        title: String,
        periodLabel: String,
        bills: List<BillRecordEntity>,
        fileNamePrefix: String,
        targetUri: Uri?,
        successMsg: String,
        errorMsg: String,
        onShareFile: ((File) -> Unit)? = null
    ) {
        viewModelScope.launch {
            ReportExporter.exportBillsCsv(
                context = context,
                title = title,
                periodLabel = periodLabel,
                bills = bills,
                fileNamePrefix = fileNamePrefix,
                targetUri = targetUri
            ).onSuccess { file ->
                _messages.tryEmit(successMsg)
                if (file != null && onShareFile != null) onShareFile(file)
            }.onFailure { _messages.tryEmit(errorMsg) }
        }
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        backupManager.shareFile(file, mimeType, chooserTitle)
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

    fun restoreFromUri(uri: Uri, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            repository.restoreFromUri(uri)
                .onSuccess { _messages.tryEmit(successMsg) }
                .onFailure { _messages.tryEmit(errorMsg) }
        }
    }
}
