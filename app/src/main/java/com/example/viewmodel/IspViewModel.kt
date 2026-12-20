package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.AppSettings
import com.example.data.BackupManager
import com.example.data.BillStatus
import com.example.data.ConnectionStatus
import com.example.data.CustomerBillingSummary
import com.example.data.CustomerEntity
import com.example.data.DailySummary
import com.example.data.DashboardMetrics
import com.example.data.DateUtils
import com.example.data.ExpenseEntity
import com.example.data.GeneratedReportData
import com.example.data.IspDatabase
import com.example.data.IspRepository
import com.example.data.NotificationHelper
import com.example.data.PaymentEntity
import com.example.data.PaymentMethod
import com.example.data.PreferencesManager
import com.example.data.ReportExporter
import com.example.data.ReportType
import com.example.data.SecurityUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class CustomerFilter {
    ALL, PAID, PARTIAL, UNPAID, OVERDUE, DISABLED
}

class IspViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val database = IspDatabase.getInstance(context)
    private val prefs = PreferencesManager(context)
    private val backupManager = BackupManager(context)
    val repository = IspRepository(context, database, prefs, backupManager)

    val settings: StateFlow<AppSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    val billingSummaries: StateFlow<List<CustomerBillingSummary>> = repository.billingSummariesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val allPayments: StateFlow<List<PaymentEntity>> = repository.paymentsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val allExpenses: StateFlow<List<ExpenseEntity>> = repository.expensesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        billingSummaries,
        allPayments,
        allExpenses
    ) { summaries, payments, expenses ->
        repository.computeDashboardMetrics(summaries, payments, expenses)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DashboardMetrics(
            totalCustomers = 0,
            activeCustomers = 0,
            disabledCustomers = 0,
            todayCollection = 0.0,
            thisMonthCollection = 0.0,
            thisMonthExpense = 0.0,
            totalDueAmount = 0.0,
            todayPaidCustomers = 0,
            unpaidCustomers = 0,
            overdueCustomers = 0,
            upcomingClosings = emptyList(),
            reminderAlerts = emptyList()
        )
    )

    // Session security state
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _authInitialized = MutableStateFlow(false)
    val authInitialized: StateFlow<Boolean> = _authInitialized.asStateFlow()

    // Search & filter state for Customers screen
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _customerFilter = MutableStateFlow(CustomerFilter.ALL)
    val customerFilter: StateFlow<CustomerFilter> = _customerFilter.asStateFlow()

    val filteredCustomers: StateFlow<List<CustomerBillingSummary>> = combine(
        billingSummaries,
        _searchQuery,
        _customerFilter
    ) { list, query, filter ->
        val q = query.trim().lowercase()
        list.filter { summary ->
            val matchesQuery = q.isBlank() ||
                summary.customer.name.lowercase().contains(q) ||
                summary.customer.mobile.lowercase().contains(q) ||
                summary.customer.customerCode.lowercase().contains(q) ||
                summary.customer.address.lowercase().contains(q)
            val matchesFilter = when (filter) {
                CustomerFilter.ALL -> true
                CustomerFilter.PAID -> summary.status == BillStatus.PAID
                CustomerFilter.PARTIAL -> summary.status == BillStatus.PARTIAL
                CustomerFilter.UNPAID -> summary.status == BillStatus.UNPAID
                CustomerFilter.OVERDUE -> summary.status == BillStatus.OVERDUE
                CustomerFilter.DISABLED -> !summary.isActive
            }
            matchesQuery && matchesFilter
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Selected date for Daily Accounts
    private val _selectedDailyEpochDay = MutableStateFlow(DateUtils.todayEpochDay())
    val selectedDailyEpochDay: StateFlow<Long> = _selectedDailyEpochDay.asStateFlow()

    val dailySummary: StateFlow<DailySummary> = combine(
        _selectedDailyEpochDay,
        billingSummaries,
        allPayments,
        allExpenses
    ) { day, summaries, payments, expenses ->
        repository.computeDailySummary(day, summaries, payments, expenses)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DailySummary(
            epochDay = DateUtils.todayEpochDay(),
            totalCollection = 0.0,
            totalExpense = 0.0,
            netBalance = 0.0,
            paidCustomerCount = 0,
            unpaidCustomerCount = 0,
            cashTotal = 0.0,
            bkashTotal = 0.0,
            nagadTotal = 0.0,
            bankTotal = 0.0,
            payments = emptyList(),
            expenses = emptyList()
        )
    )

    // One-shot toast/snackbar messages
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            NotificationHelper.ensureChannel(context)
            val currentSettings = prefs.settingsFlow.first()
            _isUnlocked.value = !(currentSettings.adminLockEnabled && currentSettings.hasAdminPassword)
            _authInitialized.value = true

            repository.runMonthlyRolloverIfNeeded()
        }
        viewModelScope.launch {
            billingSummaries.collect { list ->
                if (list.isNotEmpty()) {
                    repository.triggerDailyRemindersIfNeeded(list)
                }
            }
        }
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    // Security Actions
    fun verifyAndUnlock(password: String): Boolean {
        val s = settings.value
        val ok = SecurityUtils.verifyPassword(password, s.adminPasswordSalt, s.adminPasswordHash)
        if (ok) {
            _isUnlocked.value = true
        }
        return ok
    }

    fun lockNow() {
        if (settings.value.hasAdminPassword) {
            _isUnlocked.value = false
        }
    }

    fun setAdminPassword(newPassword: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            prefs.setAdminPassword(newPassword)
            _isUnlocked.value = true
            onComplete()
        }
    }

    fun setAdminLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setAdminLockEnabled(enabled) }
    }

    fun removeAdminPassword() {
        viewModelScope.launch {
            prefs.removeAdminPassword()
            _isUnlocked.value = true
        }
    }

    fun skipSecurityOnboarding() {
        viewModelScope.launch {
            prefs.markOnboardingSecurityShown()
            _isUnlocked.value = true
        }
    }

    // Preferences Actions
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkTheme(enabled) }
    }

    fun updateBusinessProfile(name: String, phone: String, address: String, doneMsg: String) {
        viewModelScope.launch {
            prefs.updateBusinessProfile(name, phone, address)
            emitMessage(doneMsg)
        }
    }

    fun updateBillingDefaults(dueDay: Int, graceDays: Int, remindersEnabled: Boolean, doneMsg: String) {
        viewModelScope.launch {
            prefs.updateBillingDefaults(dueDay, graceDays, remindersEnabled)
            emitMessage(doneMsg)
        }
    }

    fun updateMikrotikConfig(host: String, port: String, user: String, disabledProfile: String, doneMsg: String) {
        viewModelScope.launch {
            prefs.updateMikrotikConfig(host, port, user, disabledProfile)
            emitMessage(doneMsg)
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoBackupEnabled(enabled) }
    }

    fun sendAlertsNow() {
        viewModelScope.launch {
            val alerts = dashboardMetrics.value.reminderAlerts
            val lang = settings.value.language
            if (alerts.isEmpty()) {
                emitMessage(
                    if (lang == AppLanguage.BN) "এই মুহূর্তে কোনো রিমাইন্ডার নেই।" else "No active billing alerts right now."
                )
            } else {
                NotificationHelper.postBillingReminders(context, alerts, lang)
                emitMessage(
                    if (lang == AppLanguage.BN) "${alerts.size} জন গ্রাহকের রিমাইন্ডার পাঠানো হয়েছে।" else "Sent alert for ${alerts.size} customers."
                )
            }
        }
    }

    // Search & Filter Actions
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCustomerFilter(filter: CustomerFilter) {
        _customerFilter.value = filter
    }

    fun setDailyEpochDay(epochDay: Long) {
        _selectedDailyEpochDay.value = epochDay
    }

    // Customer Actions
    fun observeCustomerById(id: Long): Flow<CustomerEntity?> = repository.observeCustomerById(id)
    fun observePaymentsForCustomer(id: Long): Flow<List<PaymentEntity>> = repository.observePaymentsForCustomer(id)

    suspend fun getNextCustomerCode(): String = repository.generateNextCustomerCode()

    fun saveCustomer(
        existingId: Long?,
        customerCode: String,
        name: String,
        mobile: String,
        address: String,
        monthlyBill: Double,
        previousDue: Double,
        connectionDateEpochDay: Long,
        dueDayOfMonth: Int,
        graceDays: Int,
        packageName: String,
        connectionStatus: ConnectionStatus,
        pppoeUser: String,
        notes: String,
        onResult: (Result<Long>) -> Unit
    ) {
        viewModelScope.launch {
            val currentYm = DateUtils.currentYearMonth()
            val nextDue = DateUtils.nextMonthSameDay(currentYm, dueDayOfMonth)
            val entity = if (existingId == null) {
                CustomerEntity(
                    customerCode = customerCode,
                    name = name.trim(),
                    mobile = mobile.trim(),
                    address = address.trim(),
                    monthlyBill = monthlyBill,
                    previousDue = previousDue,
                    connectionDateEpochDay = connectionDateEpochDay,
                    dueDayOfMonth = dueDayOfMonth.coerceIn(1, 28),
                    nextDueDateEpochDay = nextDue,
                    autoCloseGraceDays = graceDays.coerceIn(0, 15),
                    packageName = packageName.trim(),
                    connectionStatus = connectionStatus.key,
                    pppoeUser = pppoeUser.trim(),
                    notes = notes.trim()
                )
            } else {
                val old = billingSummaries.value.firstOrNull { it.customer.id == existingId }?.customer
                CustomerEntity(
                    id = existingId,
                    customerCode = customerCode,
                    name = name.trim(),
                    mobile = mobile.trim(),
                    address = address.trim(),
                    monthlyBill = monthlyBill,
                    previousDue = previousDue,
                    connectionDateEpochDay = connectionDateEpochDay,
                    dueDayOfMonth = dueDayOfMonth.coerceIn(1, 28),
                    nextDueDateEpochDay = nextDue,
                    autoCloseGraceDays = graceDays.coerceIn(0, 15),
                    packageName = packageName.trim(),
                    connectionStatus = connectionStatus.key,
                    pppoeUser = pppoeUser.trim(),
                    notes = notes.trim(),
                    lastPaidMonth = old?.lastPaidMonth ?: "",
                    createdAtMillis = old?.createdAtMillis ?: System.currentTimeMillis()
                )
            }
            val result: Result<Long> = if (existingId == null) {
                repository.addCustomer(entity)
            } else {
                repository.updateCustomer(entity).map { existingId }
            }
            result.onFailure { emitMessage(it.message ?: "Error saving customer") }
            onResult(result)
        }
    }

    fun deleteCustomer(customer: CustomerEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Delete failed") }
        }
    }

    fun setConnectionStatus(customer: CustomerEntity, status: ConnectionStatus) {
        viewModelScope.launch {
            repository.setCustomerConnectionStatus(customer, status)
                .onFailure { emitMessage(it.message ?: "Status update failed") }
        }
    }

    // Payment Actions
    fun recordPayment(
        customer: CustomerEntity,
        amount: Double,
        method: PaymentMethod,
        paymentDateEpochDay: Long,
        billingMonth: String,
        reference: String,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordPayment(
                customer = customer,
                amount = amount,
                method = method,
                paymentDateEpochDay = paymentDateEpochDay,
                billingMonth = billingMonth,
                reference = reference,
                note = note
            ).onSuccess {
                onSuccess()
            }.onFailure {
                emitMessage(it.message ?: "Payment failed")
            }
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment)
                .onFailure { emitMessage(it.message ?: "Delete payment failed") }
        }
    }

    // Expense Actions
    fun addExpense(
        title: String,
        category: String,
        amount: Double,
        epochDay: Long,
        method: PaymentMethod,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addExpense(
                ExpenseEntity(
                    title = title.trim(),
                    category = category,
                    amount = amount,
                    expenseDateEpochDay = epochDay,
                    method = method.key,
                    note = note.trim()
                )
            ).onSuccess {
                onSuccess()
            }.onFailure {
                emitMessage(it.message ?: "Failed to add expense")
            }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
                .onFailure { emitMessage(it.message ?: "Delete expense failed") }
        }
    }

    // Backup & Restore Actions
    fun runManualBackup(successMsg: String) {
        viewModelScope.launch {
            repository.runManualLocalBackup()
                .onSuccess { emitMessage(successMsg) }
                .onFailure { emitMessage(it.message ?: "Backup failed") }
        }
    }

    fun exportBackupToUri(uri: Uri, successMsg: String) {
        viewModelScope.launch {
            repository.exportBackupToUri(uri)
                .onSuccess { emitMessage(successMsg) }
                .onFailure { emitMessage(it.message ?: "Export failed") }
        }
    }

    fun shareBackupFile(onReady: (File) -> Unit) {
        viewModelScope.launch {
            val payload = repository.buildBackupPayload()
            backupManager.createShareableBackupFile(payload)
                .onSuccess { onReady(it) }
                .onFailure { emitMessage(it.message ?: "Share backup failed") }
        }
    }

    fun restoreFromAutoBackup(successMsg: String) {
        viewModelScope.launch {
            repository.restoreFromAutoBackup()
                .onSuccess { emitMessage(successMsg) }
                .onFailure { emitMessage(it.message ?: "No backup found") }
        }
    }

    fun restoreFromUri(uri: Uri, successMsg: String) {
        viewModelScope.launch {
            repository.restoreFromUri(uri)
                .onSuccess { emitMessage(successMsg) }
                .onFailure { emitMessage(it.message ?: "Restore failed") }
        }
    }

    // Report Builder
    fun buildReport(
        type: ReportType,
        selectedEpochDay: Long,
        selectedYearMonth: String,
        selectedYear: Int,
        selectedCustomerId: Long?
    ): GeneratedReportData {
        val summaries = billingSummaries.value
        val payments = allPayments.value
        val expenses = allExpenses.value

        return when (type) {
            ReportType.DAILY -> {
                val daily = repository.computeDailySummary(selectedEpochDay, summaries, payments, expenses)
                GeneratedReportData(
                    title = "Daily Collection Report",
                    subtitle = DateUtils.formatDate(selectedEpochDay, AppLanguage.EN),
                    headers = listOf("ID", "Customer", "Method", "Ref", "Amount"),
                    columnWeights = listOf(1.1f, 2.2f, 1.0f, 1.3f, 1.1f),
                    rows = daily.payments.map {
                        listOf(
                            it.customerCode,
                            it.customerName,
                            it.method,
                            it.reference.ifBlank { "-" },
                            DateUtils.formatCurrency(it.amount)
                        )
                    },
                    summaryItems = listOf(
                        "Collection" to DateUtils.formatCurrency(daily.totalCollection),
                        "Expense" to DateUtils.formatCurrency(daily.totalExpense),
                        "Net Income" to DateUtils.formatCurrency(daily.netBalance),
                        "Paid Count" to daily.paidCustomerCount.toString()
                    )
                )
            }

            ReportType.MONTHLY -> {
                val monthPayments = payments.filter { it.billingMonth == selectedYearMonth }
                val monthExpenses = expenses.filter { DateUtils.epochDayToYearMonth(it.expenseDateEpochDay) == selectedYearMonth }
                val totalCol = monthPayments.sumOf { it.amount }
                val totalExp = monthExpenses.sumOf { it.amount }
                val totalDue = summaries.sumOf { it.remainingDue }
                GeneratedReportData(
                    title = "Monthly Billing Report",
                    subtitle = DateUtils.formatMonthLabel(selectedYearMonth, AppLanguage.EN),
                    headers = listOf("Date", "ID", "Customer", "Method", "Amount"),
                    columnWeights = listOf(1.2f, 1.0f, 2.2f, 0.9f, 1.1f),
                    rows = monthPayments.map {
                        listOf(
                            DateUtils.formatShortDate(it.paymentDateEpochDay, AppLanguage.EN),
                            it.customerCode,
                            it.customerName,
                            it.method,
                            DateUtils.formatCurrency(it.amount)
                        )
                    },
                    summaryItems = listOf(
                        "Collection" to DateUtils.formatCurrency(totalCol),
                        "Expense" to DateUtils.formatCurrency(totalExp),
                        "Net" to DateUtils.formatCurrency(totalCol - totalExp),
                        "Total Due" to DateUtils.formatCurrency(totalDue)
                    )
                )
            }

            ReportType.YEARLY -> {
                val yearPayments = payments.filter { DateUtils.epochDayToYear(it.paymentDateEpochDay) == selectedYear }
                val yearExpenses = expenses.filter { DateUtils.epochDayToYear(it.expenseDateEpochDay) == selectedYear }
                val monthRows = (1..12).map { m ->
                    val ym = String.format("%04d-%02d", selectedYear, m)
                    val col = yearPayments.filter { it.billingMonth == ym }.sumOf { it.amount }
                    val exp = yearExpenses.filter { DateUtils.epochDayToYearMonth(it.expenseDateEpochDay) == ym }.sumOf { it.amount }
                    val cnt = yearPayments.filter { it.billingMonth == ym }.map { it.customerId }.distinct().size
                    listOf(
                        DateUtils.formatMonthLabel(ym, AppLanguage.EN),
                        cnt.toString(),
                        DateUtils.formatCurrency(col),
                        DateUtils.formatCurrency(exp),
                        DateUtils.formatCurrency(col - exp)
                    )
                }
                val totalCol = yearPayments.sumOf { it.amount }
                val totalExp = yearExpenses.sumOf { it.amount }
                GeneratedReportData(
                    title = "Yearly Financial Summary",
                    subtitle = "Year $selectedYear",
                    headers = listOf("Month", "Paid", "Collection", "Expense", "Net"),
                    columnWeights = listOf(1.8f, 0.7f, 1.2f, 1.1f, 1.2f),
                    rows = monthRows,
                    summaryItems = listOf(
                        "Year Collection" to DateUtils.formatCurrency(totalCol),
                        "Year Expense" to DateUtils.formatCurrency(totalExp),
                        "Net Profit" to DateUtils.formatCurrency(totalCol - totalExp),
                        "Transactions" to yearPayments.size.toString()
                    )
                )
            }

            ReportType.CUSTOMER_WISE -> {
                val target = summaries.firstOrNull { it.customer.id == selectedCustomerId }
                val custPayments = if (target != null) {
                    payments.filter { it.customerId == target.customer.id }
                } else {
                    emptyList()
                }
                val totalPaidAll = custPayments.sumOf { it.amount }
                GeneratedReportData(
                    title = "Customer Statement",
                    subtitle = if (target != null) "${target.customer.name} (${target.customer.customerCode})" else "No customer selected",
                    headers = listOf("Date", "Month", "Method", "TrxID", "Amount"),
                    columnWeights = listOf(1.2f, 1.0f, 1.0f, 1.3f, 1.1f),
                    rows = custPayments.map {
                        listOf(
                            DateUtils.formatDate(it.paymentDateEpochDay, AppLanguage.EN),
                            it.billingMonth,
                            it.method,
                            it.reference.ifBlank { "-" },
                            DateUtils.formatCurrency(it.amount)
                        )
                    },
                    summaryItems = listOf(
                        "Monthly Bill" to DateUtils.formatCurrency(target?.customer?.monthlyBill ?: 0.0),
                        "Total Paid" to DateUtils.formatCurrency(totalPaidAll),
                        "Current Due" to DateUtils.formatCurrency(target?.remainingDue ?: 0.0),
                        "Status" to (target?.status?.name ?: "-")
                    )
                )
            }

            ReportType.DUE -> {
                val dueList = summaries.filter { it.remainingDue > 0.0 }.sortedByDescending { it.remainingDue }
                GeneratedReportData(
                    title = "Customer Due Report",
                    subtitle = "As of ${DateUtils.formatDate(DateUtils.todayEpochDay(), AppLanguage.EN)}",
                    headers = listOf("ID", "Name", "Mobile", "Close Date", "Due"),
                    columnWeights = listOf(1.0f, 2.0f, 1.4f, 1.2f, 1.0f),
                    rows = dueList.map {
                        listOf(
                            it.customer.customerCode,
                            it.customer.name,
                            it.customer.mobile,
                            DateUtils.formatShortDate(it.closingDateEpochDay, AppLanguage.EN),
                            DateUtils.formatCurrency(it.remainingDue)
                        )
                    },
                    summaryItems = listOf(
                        "Due Customers" to dueList.size.toString(),
                        "Overdue" to dueList.count { it.status == BillStatus.OVERDUE }.toString(),
                        "Total Due" to DateUtils.formatCurrency(dueList.sumOf { it.remainingDue }),
                        "Active Due" to dueList.count { it.isActive }.toString()
                    )
                )
            }

            ReportType.PAYMENT -> {
                val filtered = payments.filter { it.billingMonth == selectedYearMonth }
                GeneratedReportData(
                    title = "Payment Ledger Report",
                    subtitle = DateUtils.formatMonthLabel(selectedYearMonth, AppLanguage.EN),
                    headers = listOf("Date", "ID", "Customer", "Method", "Amount"),
                    columnWeights = listOf(1.2f, 1.0f, 2.1f, 0.9f, 1.1f),
                    rows = filtered.map {
                        listOf(
                            DateUtils.formatShortDate(it.paymentDateEpochDay, AppLanguage.EN),
                            it.customerCode,
                            it.customerName,
                            it.method,
                            DateUtils.formatCurrency(it.amount)
                        )
                    },
                    summaryItems = listOf(
                        "Total Paid" to DateUtils.formatCurrency(filtered.sumOf { it.amount }),
                        "Cash" to DateUtils.formatCurrency(filtered.filter { it.method == PaymentMethod.CASH.key }.sumOf { it.amount }),
                        "bKash" to DateUtils.formatCurrency(filtered.filter { it.method == PaymentMethod.BKASH.key }.sumOf { it.amount }),
                        "Nagad" to DateUtils.formatCurrency(filtered.filter { it.method == PaymentMethod.NAGAD.key }.sumOf { it.amount })
                    )
                )
            }
        }
    }

    fun exportReportPdf(
        report: GeneratedReportData,
        filePrefix: String,
        targetUri: Uri?,
        successMsg: String,
        failMsg: String,
        onShareFile: ((File) -> Unit)? = null
    ) {
        viewModelScope.launch {
            ReportExporter.exportToPdf(
                context = context,
                businessName = settings.value.businessName,
                report = report,
                fileNamePrefix = filePrefix,
                targetUri = targetUri
            ).onSuccess { file ->
                emitMessage(successMsg)
                if (file != null && onShareFile != null) {
                    onShareFile(file)
                }
            }.onFailure {
                emitMessage("$failMsg: ${it.message ?: ""}")
            }
        }
    }

    fun exportReportExcel(
        report: GeneratedReportData,
        filePrefix: String,
        targetUri: Uri?,
        successMsg: String,
        failMsg: String,
        onShareFile: ((File) -> Unit)? = null
    ) {
        viewModelScope.launch {
            ReportExporter.exportToExcelCsv(
                context = context,
                businessName = settings.value.businessName,
                report = report,
                fileNamePrefix = filePrefix,
                targetUri = targetUri
            ).onSuccess { file ->
                emitMessage(successMsg)
                if (file != null && onShareFile != null) {
                    onShareFile(file)
                }
            }.onFailure {
                emitMessage("$failMsg: ${it.message ?: ""}")
            }
        }
    }
}
