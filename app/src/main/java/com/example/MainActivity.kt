package com.example

import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.data.BillRecordEntity
import com.example.data.DateUtils
import com.example.data.ExpenseEntity
import com.example.notifications.ReminderWorker
import com.example.security.BiometricHelper
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DeveloperFooter
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.BillsListScreen
import com.example.ui.screens.CustomerHistoryScreen
import com.example.ui.screens.DailyExpenseScreen
import com.example.ui.screens.DailyReportScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DayBillsDialog
import com.example.ui.screens.EditBillDialog
import com.example.ui.screens.EditExpenseDialog
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.IncomeExpenseSummaryScreen
import com.example.ui.screens.MonthlyExpenseScreen
import com.example.ui.screens.MonthlyReportScreen
import com.example.ui.screens.NewBillScreen
import com.example.ui.screens.OfficeHandoverScreen
import com.example.ui.screens.PdfReportsScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.YearlyExpenseScreen
import com.example.ui.screens.YearlyHistoryScreen
import com.example.ui.theme.IspBillingTheme
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.viewmodel.BillViewModel
import kotlinx.coroutines.launch

enum class AppDestination(val icon: ImageVector) {
    DASHBOARD(Icons.Rounded.Dashboard),
    NEW_BILL(Icons.Rounded.AddCircle),
    ALL_BILLS(Icons.Rounded.ReceiptLong),
    DAILY_REPORT(Icons.Rounded.CalendarToday),
    MONTHLY_REPORT(Icons.Rounded.CalendarMonth),
    CUSTOMER_HISTORY(Icons.Rounded.People),
    YEARLY_HISTORY(Icons.Rounded.History),
    OFFICE_HANDOVER(Icons.Rounded.FactCheck),
    EXPENSES(Icons.Rounded.MoneyOff),
    DAILY_EXPENSE(Icons.Rounded.Today),
    MONTHLY_EXPENSE(Icons.Rounded.DateRange),
    YEARLY_EXPENSE(Icons.Rounded.TrendingDown),
    INCOME_EXPENSE_SUMMARY(Icons.Rounded.AccountBalanceWallet),
    PDF_REPORTS(Icons.Rounded.PictureAsPdf),
    SETTINGS(Icons.Rounded.Settings)
}

private fun AppDestination.label(s: AppStrings): String = when (this) {
    AppDestination.DASHBOARD -> s.menuDashboard
    AppDestination.NEW_BILL -> s.menuNewBill
    AppDestination.ALL_BILLS -> s.menuAllBills
    AppDestination.DAILY_REPORT -> s.menuDailyReport
    AppDestination.MONTHLY_REPORT -> s.menuMonthlyReport
    AppDestination.CUSTOMER_HISTORY -> s.menuCustomerHistory
    AppDestination.YEARLY_HISTORY -> s.menuYearlyHistory
    AppDestination.OFFICE_HANDOVER -> s.menuOfficeHandover
    AppDestination.EXPENSES -> s.menuExpenses
    AppDestination.DAILY_EXPENSE -> s.menuDailyExpense
    AppDestination.MONTHLY_EXPENSE -> s.menuMonthlyExpense
    AppDestination.YEARLY_EXPENSE -> s.menuYearlyExpense
    AppDestination.INCOME_EXPENSE_SUMMARY -> s.menuIncomeExpenseSummary
    AppDestination.PDF_REPORTS -> s.menuPdfReports
    AppDestination.SETTINGS -> s.menuSettings
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderWorker.ensureChannel(this)
        enableEdgeToEdge()
        setContent {
            IspBillingTheme(darkTheme = false) {
                BillCollectApp(activity = this)
            }
        }
    }
}

private sealed class PendingExportAction {
    data class DailyPdf(val epochDay: Long) : PendingExportAction()
    data class MonthlySummaryPdf(val yearMonth: String) : PendingExportAction()
    data class MonthlyDetailPdf(val yearMonth: String) : PendingExportAction()
    data class YearlyPdf(val year: Int) : PendingExportAction()
    data class ExpensesPdf(
        val title: String,
        val periodLabel: String,
        val expenses: List<ExpenseEntity>,
        val filePrefix: String
    ) : PendingExportAction()
    data class SummaryPdf(
        val periodLabel: String,
        val bills: List<BillRecordEntity>,
        val expenses: List<ExpenseEntity>,
        val filePrefix: String
    ) : PendingExportAction()
    data class MonthlyCsv(val yearMonth: String) : PendingExportAction()
    data object BackupJson : PendingExportAction()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillCollectApp(
    activity: FragmentActivity,
    vm: BillViewModel = viewModel()
) {
    val context = LocalContext.current
    val prefs by vm.appPrefs.collectAsStateWithLifecycle()
    val allBills by vm.allBills.collectAsStateWithLifecycle()
    val allExpenses by vm.allExpenses.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val expenseAuditLogs by vm.expenseAuditLogs.collectAsStateWithLifecycle()
    val dashboardState by vm.dashboardState.collectAsStateWithLifecycle()
    val dailyTotals by vm.dailyTotals.collectAsStateWithLifecycle()
    val dailyExpenseTotals by vm.dailyExpenseTotals.collectAsStateWithLifecycle()
    val monthlyReport by vm.monthlyReport.collectAsStateWithLifecycle()
    val handoverSummary by vm.handoverSummary.collectAsStateWithLifecycle()
    val customerHistories by vm.customerHistories.collectAsStateWithLifecycle()
    val selectedYearMonth by vm.selectedYearMonth.collectAsStateWithLifecycle()
    val selectedYear by vm.selectedYear.collectAsStateWithLifecycle()
    val authReady by vm.authReady.collectAsStateWithLifecycle()
    val isLocked by vm.isLocked.collectAsStateWithLifecycle()

    val s = remember(prefs.language) { stringsFor(prefs.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val biometricAvailable = remember(context) { BiometricHelper.isBiometricAvailable(context) }
    var hasNotificationPermission by remember {
        mutableStateOf(ReminderWorker.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    // Request POST_NOTIFICATIONS once on Android 13+ when app unlocks and reminders are enabled
    LaunchedEffect(authReady, isLocked, prefs.remindersEnabled) {
        if (authReady && !isLocked && prefs.remindersEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderWorker.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Lifecycle auto-lock & background lock check
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    hasNotificationPermission = ReminderWorker.hasNotificationPermission(context)
                    vm.evaluateAutoLock(isAppLaunch = false)
                }
                Lifecycle.Event.ON_STOP -> vm.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    CompositionLocalProvider(LocalAppStrings provides s) {
        if (!authReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Navy900),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = SkyAccent) }
            return@CompositionLocalProvider
        }

        if (isLocked) {
            val allowBio = prefs.biometricEnabled && biometricAvailable
            PinLockScreen(
                showBiometricButton = allowBio,
                onRequestBiometric = {
                    BiometricHelper.showPrompt(
                        activity = activity,
                        title = s.fingerprintPromptTitle,
                        subtitle = s.fingerprintPromptSubtitle,
                        negativeButtonText = s.usePinInstead,
                        onSuccess = vm::unlockAfterAuth,
                        onError = { /* User falls back to PIN */ }
                    )
                },
                onVerifyPin = vm::unlockWithPin
            )
            return@CompositionLocalProvider
        }

        var currentDest by remember { mutableStateOf(AppDestination.DASHBOARD) }
        var newBillInitialDate by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
        var selectedCustomerId by remember { mutableStateOf<String?>(null) }

        var viewingDayEpoch by remember { mutableStateOf<Long?>(null) }
        var editingBill by remember { mutableStateOf<BillRecordEntity?>(null) }
        var deletingBill by remember { mutableStateOf<BillRecordEntity?>(null) }
        var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
        var deletingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
        var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
        var pendingExport by remember { mutableStateOf<PendingExportAction?>(null) }

        val pdfCreateLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/pdf")
        ) { uri ->
            val action = pendingExport
            pendingExport = null
            if (uri != null && action != null) {
                when (action) {
                    is PendingExportAction.DailyPdf ->
                        vm.exportDailyPdf(action.epochDay, uri, s.exportSuccess, s.exportError)
                    is PendingExportAction.MonthlySummaryPdf ->
                        vm.exportMonthlyPdf(action.yearMonth, true, uri, s.exportSuccess, s.exportError)
                    is PendingExportAction.MonthlyDetailPdf ->
                        vm.exportMonthlyPdf(action.yearMonth, false, uri, s.exportSuccess, s.exportError)
                    is PendingExportAction.YearlyPdf ->
                        vm.exportYearlyPdf(action.year, uri, s.exportSuccess, s.exportError)
                    is PendingExportAction.ExpensesPdf ->
                        vm.exportExpensesPdf(
                            title = action.title,
                            periodLabel = action.periodLabel,
                            expenses = action.expenses,
                            fileNamePrefix = action.filePrefix,
                            targetUri = uri,
                            successMsg = s.exportSuccess,
                            errorMsg = s.exportError
                        )
                    is PendingExportAction.SummaryPdf ->
                        vm.exportSummaryPdf(
                            periodLabel = action.periodLabel,
                            bills = action.bills,
                            expenses = action.expenses,
                            fileNamePrefix = action.filePrefix,
                            targetUri = uri,
                            successMsg = s.exportSuccess,
                            errorMsg = s.exportError
                        )
                    else -> Unit
                }
            }
        }

        val csvCreateLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/csv")
        ) { uri ->
            val action = pendingExport
            pendingExport = null
            if (uri != null && action is PendingExportAction.MonthlyCsv) {
                val monthBills = allBills.filter { it.yearMonth == action.yearMonth }
                vm.exportCsv(
                    title = "Bill Collect - ${action.yearMonth}",
                    periodLabel = DateUtils.formatMonthLabel(action.yearMonth, AppLanguage.EN),
                    bills = monthBills,
                    fileNamePrefix = "bill_monthly_${action.yearMonth}",
                    targetUri = uri,
                    successMsg = s.exportSuccess,
                    errorMsg = s.exportError
                )
            }
        }

        val backupCreateLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            pendingExport = null
            if (uri != null) {
                vm.exportBackupToUri(uri, s.backupSuccessMsg, s.exportError)
            }
        }

        val restoreOpenLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) pendingRestoreUri = uri
        }

        BackHandler(enabled = drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
        BackHandler(enabled = !drawerState.isOpen && currentDest != AppDestination.DASHBOARD && !(currentDest == AppDestination.CUSTOMER_HISTORY && selectedCustomerId != null)) {
            currentDest = AppDestination.DASHBOARD
        }

        val navigateToCustomer: (String) -> Unit = { customerId ->
            selectedCustomerId = customerId
            currentDest = AppDestination.CUSTOMER_HISTORY
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(292.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Surface(color = Navy900, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 18.dp, vertical = 18.dp)
                            ) {
                                Text(
                                    text = s.appName,
                                    color = Color.White,
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "WiFi / ISP Bill Collection",
                                    color = SkyAccent,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        AppDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = dest.label(s),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                selected = selected,
                                onClick = {
                                    if (dest == AppDestination.NEW_BILL) newBillInitialDate = DateUtils.todayEpochDay()
                                    if (dest != AppDestination.CUSTOMER_HISTORY) selectedCustomerId = null
                                    currentDest = dest
                                    scope.launch { drawerState.close() }
                                },
                                icon = { Icon(dest.icon, contentDescription = dest.label(s)) },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = RoyalBlue.copy(alpha = 0.14f),
                                    selectedIconColor = RoyalBlue,
                                    selectedTextColor = Navy900
                                ),
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                                    .testTag("drawer_${dest.name.lowercase()}")
                            )
                        }

                        Spacer(Modifier.weight(1f))
                        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                        DeveloperFooter()
                    }
                }
            }
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (currentDest == AppDestination.DASHBOARD) s.appName else currentDest.label(s),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_btn")
                            ) { Icon(Icons.Rounded.Menu, contentDescription = "Menu") }
                        },
                        actions = {
                            Surface(
                                onClick = {
                                    val next = if (prefs.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                                    vm.setLanguage(next)
                                },
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("top_lang_toggle")
                            ) {
                                Text(
                                    text = if (prefs.language == AppLanguage.BN) "EN" else "বাং",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            if (prefs.hasPin && prefs.pinEnabled) {
                                IconButton(
                                    onClick = vm::lockAppNow,
                                    modifier = Modifier.testTag("top_lock_btn")
                                ) { Icon(Icons.Rounded.Lock, contentDescription = s.lockNowBtn, tint = SkyAccent) }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Navy900,
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        )
                    )
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Navy900)
                            .navigationBarsPadding()
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            val quickTabs = listOf(
                                Triple(AppDestination.DASHBOARD, s.navDashboard, Icons.Rounded.Dashboard),
                                Triple(AppDestination.NEW_BILL, s.navNewBill, Icons.Rounded.AddCircle),
                                Triple(AppDestination.EXPENSES, s.navExpenses, Icons.Rounded.MoneyOff),
                                Triple(AppDestination.OFFICE_HANDOVER, s.navHandover, Icons.Rounded.FactCheck)
                            )
                            quickTabs.forEach { (dest, label, icon) ->
                                val selected = currentDest == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (dest == AppDestination.NEW_BILL) newBillInitialDate = DateUtils.todayEpochDay()
                                        currentDest = dest
                                    },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RoyalBlue,
                                        selectedTextColor = RoyalBlue,
                                        indicatorColor = SkyAccent.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier.testTag("bottom_nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                        DeveloperFooter()
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (currentDest) {
                        AppDestination.DASHBOARD -> DashboardScreen(
                            state = dashboardState,
                            onNewBillClick = {
                                newBillInitialDate = DateUtils.todayEpochDay()
                                currentDest = AppDestination.NEW_BILL
                            },
                            onHandoverClick = { currentDest = AppDestination.OFFICE_HANDOVER },
                            onPdfReportsClick = { currentDest = AppDestination.PDF_REPORTS },
                            onOpenMonthlyReport = { currentDest = AppDestination.MONTHLY_REPORT },
                            onOpenAllBills = { currentDest = AppDestination.ALL_BILLS },
                            onOpenCustomers = { currentDest = AppDestination.CUSTOMER_HISTORY },
                            onOpenExpenses = { currentDest = AppDestination.EXPENSES },
                            onCustomerClick = navigateToCustomer,
                            onEditBill = { editingBill = it },
                            onDeleteBill = { deletingBill = it },
                            onEditExpense = { editingExpense = it },
                            onDeleteExpense = { deletingExpense = it },
                            onDayClick = { viewingDayEpoch = it }
                        )

                        AppDestination.NEW_BILL -> NewBillScreen(
                            initialDateEpochDay = newBillInitialDate,
                            onLookupCustomer = vm::findLatestCustomer,
                            onCheckDuplicate = vm::checkDuplicateInMonth,
                            onSaveBill = { rawId, name, addr, prevMinor, currMinor, prevPaid, epochDay, timeMillis, isDup, onDone ->
                                vm.saveNewBill(
                                    rawCustomerId = rawId,
                                    customerName = name,
                                    address = addr,
                                    previousAmountMinor = prevMinor,
                                    amountMinor = currMinor,
                                    previousPaymentPaid = prevPaid,
                                    epochDay = epochDay,
                                    collectionTimeMillis = timeMillis,
                                    isDuplicate = isDup,
                                    successMsg = s.billSavedMsg,
                                    onDone = onDone
                                )
                            }
                        )

                        AppDestination.ALL_BILLS -> BillsListScreen(
                            allBills = allBills,
                            onEditBill = { editingBill = it },
                            onDeleteBill = { deletingBill = it },
                            onCustomerClick = navigateToCustomer
                        )

                        AppDestination.DAILY_REPORT -> DailyReportScreen(
                            dailyTotals = dailyTotals,
                            onDayClick = { viewingDayEpoch = it },
                            onExportDailyPdf = { day ->
                                pendingExport = PendingExportAction.DailyPdf(day)
                                pdfCreateLauncher.launch("bill_daily_${DateUtils.formatDateIso(day)}.pdf")
                            }
                        )

                        AppDestination.MONTHLY_REPORT -> MonthlyReportScreen(
                            report = monthlyReport,
                            monthExpenses = allExpenses.filter { it.yearMonth == monthlyReport.yearMonth },
                            onShiftMonth = vm::shiftMonth,
                            onDayClick = { viewingDayEpoch = it },
                            onEditExpense = { editingExpense = it },
                            onDeleteExpense = { deletingExpense = it },
                            onExportMonthlyPdf = { ym ->
                                pendingExport = PendingExportAction.MonthlySummaryPdf(ym)
                                pdfCreateLauncher.launch("bill_monthly_summary_$ym.pdf")
                            }
                        )

                        AppDestination.CUSTOMER_HISTORY -> CustomerHistoryScreen(
                            customers = customerHistories,
                            selectedCustomerId = selectedCustomerId,
                            onSelectCustomer = { selectedCustomerId = it },
                            onEditBill = { editingBill = it },
                            onDeleteBill = { deletingBill = it }
                        )

                        AppDestination.YEARLY_HISTORY -> YearlyHistoryScreen(
                            allBills = allBills,
                            allExpenses = allExpenses,
                            selectedYear = selectedYear,
                            onYearChanged = vm::setSelectedYear,
                            onEditBill = { editingBill = it },
                            onDeleteBill = { deletingBill = it },
                            onCustomerClick = navigateToCustomer
                        )

                        AppDestination.OFFICE_HANDOVER -> OfficeHandoverScreen(
                            summary = handoverSummary,
                            dayExpenses = allExpenses.filter { it.expenseDateEpochDay == handoverSummary.epochDay },
                            onDateChanged = vm::setHandoverDate,
                            onToggleHandover = vm::toggleHandover,
                            onEditExpense = { editingExpense = it },
                            onDeleteExpense = { deletingExpense = it },
                            onExportDailyPdf = { day ->
                                pendingExport = PendingExportAction.DailyPdf(day)
                                pdfCreateLauncher.launch("bill_daily_${DateUtils.formatDateIso(day)}.pdf")
                            },
                            onCustomerClick = navigateToCustomer
                        )

                        AppDestination.EXPENSES -> ExpensesScreen(
                            allExpenses = allExpenses,
                            onSaveExpense = { cat, desc, amtMinor, epochDay, timeMillis, note, onDone ->
                                vm.saveExpense(
                                    category = cat,
                                    description = desc,
                                    amountMinor = amtMinor,
                                    expenseDateEpochDay = epochDay,
                                    expenseTimeMillis = timeMillis,
                                    note = note,
                                    successMsg = s.expenseSavedMsg,
                                    onDone = onDone
                                )
                            },
                            onEditExpense = { editingExpense = it },
                            onDeleteExpense = { deletingExpense = it }
                        )

                        AppDestination.DAILY_EXPENSE -> DailyExpenseScreen(
                            dailyExpenses = dailyExpenseTotals,
                            allExpenses = allExpenses,
                            onEditExpense = { editingExpense = it },
                            onDeleteExpense = { deletingExpense = it },
                            onExportDailyExpensePdf = { day, list ->
                                val iso = DateUtils.formatDateIso(day)
                                pendingExport = PendingExportAction.ExpensesPdf(
                                    title = "Bill Collect - Daily Expense Report",
                                    periodLabel = DateUtils.formatDate(day, AppLanguage.EN),
                                    expenses = list,
                                    filePrefix = "expense_daily_$iso"
                                )
                                pdfCreateLauncher.launch("expense_daily_$iso.pdf")
                            }
                        )

                        AppDestination.MONTHLY_EXPENSE -> MonthlyExpenseScreen(
                            allExpenses = allExpenses,
                            selectedYearMonth = selectedYearMonth,
                            onShiftMonth = vm::shiftMonth,
                            onEditExpense = { editingExpense = it },
                            onDeleteExpense = { deletingExpense = it },
                            onExportMonthlyExpensePdf = { ym, list ->
                                pendingExport = PendingExportAction.ExpensesPdf(
                                    title = "Bill Collect - Monthly Expense Report",
                                    periodLabel = DateUtils.formatMonthLabel(ym, AppLanguage.EN),
                                    expenses = list,
                                    filePrefix = "expense_monthly_$ym"
                                )
                                pdfCreateLauncher.launch("expense_monthly_$ym.pdf")
                            }
                        )

                        AppDestination.YEARLY_EXPENSE -> YearlyExpenseScreen(
                            allExpenses = allExpenses,
                            selectedYear = selectedYear,
                            onYearChanged = vm::setSelectedYear,
                            onEditExpense = { editingExpense = it },
                            onDeleteExpense = { deletingExpense = it },
                            onExportYearlyExpensePdf = { year, list ->
                                pendingExport = PendingExportAction.ExpensesPdf(
                                    title = "Bill Collect - Yearly Expense Report",
                                    periodLabel = year.toString(),
                                    expenses = list,
                                    filePrefix = "expense_yearly_$year"
                                )
                                pdfCreateLauncher.launch("expense_yearly_$year.pdf")
                            }
                        )

                        AppDestination.INCOME_EXPENSE_SUMMARY -> IncomeExpenseSummaryScreen(
                            allBills = allBills,
                            allExpenses = allExpenses,
                            onSaveSummaryPdf = { label, bills, exps ->
                                val prefix = "income_expense_summary_${DateUtils.formatDateIso(DateUtils.todayEpochDay())}"
                                pendingExport = PendingExportAction.SummaryPdf(label, bills, exps, prefix)
                                pdfCreateLauncher.launch("$prefix.pdf")
                            },
                            onShareSummaryPdf = { label, bills, exps ->
                                val prefix = "income_expense_summary_${DateUtils.formatDateIso(DateUtils.todayEpochDay())}"
                                vm.exportSummaryPdf(label, bills, exps, prefix, null, s.exportSuccess, s.exportError) { file ->
                                    vm.shareFile(file, "application/pdf", s.sharePdfBtn)
                                }
                            }
                        )

                        AppDestination.PDF_REPORTS -> PdfReportsScreen(
                            selectedYearMonth = selectedYearMonth,
                            selectedYear = selectedYear,
                            onShiftMonth = vm::shiftMonth,
                            onYearChanged = vm::setSelectedYear,
                            onSaveDailyPdf = { day ->
                                pendingExport = PendingExportAction.DailyPdf(day)
                                pdfCreateLauncher.launch("bill_daily_${DateUtils.formatDateIso(day)}.pdf")
                            },
                            onShareDailyPdf = { day ->
                                vm.exportDailyPdf(day, null, s.exportSuccess, s.exportError) { file ->
                                    vm.shareFile(file, "application/pdf", s.sharePdfBtn)
                                }
                            },
                            onSaveMonthlySummaryPdf = { ym ->
                                pendingExport = PendingExportAction.MonthlySummaryPdf(ym)
                                pdfCreateLauncher.launch("bill_monthly_summary_$ym.pdf")
                            },
                            onShareMonthlySummaryPdf = { ym ->
                                vm.exportMonthlyPdf(ym, true, null, s.exportSuccess, s.exportError) { file ->
                                    vm.shareFile(file, "application/pdf", s.sharePdfBtn)
                                }
                            },
                            onSaveMonthlyDetailPdf = { ym ->
                                pendingExport = PendingExportAction.MonthlyDetailPdf(ym)
                                pdfCreateLauncher.launch("bill_monthly_detail_$ym.pdf")
                            },
                            onShareMonthlyDetailPdf = { ym ->
                                vm.exportMonthlyPdf(ym, false, null, s.exportSuccess, s.exportError) { file ->
                                    vm.shareFile(file, "application/pdf", s.sharePdfBtn)
                                }
                            },
                            onSaveYearlyPdf = { year ->
                                pendingExport = PendingExportAction.YearlyPdf(year)
                                pdfCreateLauncher.launch("bill_yearly_$year.pdf")
                            },
                            onShareYearlyPdf = { year ->
                                vm.exportYearlyPdf(year, null, s.exportSuccess, s.exportError) { file ->
                                    vm.shareFile(file, "application/pdf", s.sharePdfBtn)
                                }
                            },
                            onSaveDailyExpensePdf = { day ->
                                val iso = DateUtils.formatDateIso(day)
                                val list = allExpenses.filter { it.expenseDateEpochDay == day }
                                pendingExport = PendingExportAction.ExpensesPdf(
                                    title = "Bill Collect - Daily Expense Report",
                                    periodLabel = DateUtils.formatDate(day, AppLanguage.EN),
                                    expenses = list,
                                    filePrefix = "expense_daily_$iso"
                                )
                                pdfCreateLauncher.launch("expense_daily_$iso.pdf")
                            },
                            onShareDailyExpensePdf = { day ->
                                val iso = DateUtils.formatDateIso(day)
                                val list = allExpenses.filter { it.expenseDateEpochDay == day }
                                vm.exportExpensesPdf(
                                    title = "Bill Collect - Daily Expense Report",
                                    periodLabel = DateUtils.formatDate(day, AppLanguage.EN),
                                    expenses = list,
                                    fileNamePrefix = "expense_daily_$iso",
                                    targetUri = null,
                                    successMsg = s.exportSuccess,
                                    errorMsg = s.exportError
                                ) { file -> vm.shareFile(file, "application/pdf", s.sharePdfBtn) }
                            },
                            onSaveMonthlyExpensePdf = { ym ->
                                val list = allExpenses.filter { it.yearMonth == ym }
                                pendingExport = PendingExportAction.ExpensesPdf(
                                    title = "Bill Collect - Monthly Expense Report",
                                    periodLabel = DateUtils.formatMonthLabel(ym, AppLanguage.EN),
                                    expenses = list,
                                    filePrefix = "expense_monthly_$ym"
                                )
                                pdfCreateLauncher.launch("expense_monthly_$ym.pdf")
                            },
                            onShareMonthlyExpensePdf = { ym ->
                                val list = allExpenses.filter { it.yearMonth == ym }
                                vm.exportExpensesPdf(
                                    title = "Bill Collect - Monthly Expense Report",
                                    periodLabel = DateUtils.formatMonthLabel(ym, AppLanguage.EN),
                                    expenses = list,
                                    fileNamePrefix = "expense_monthly_$ym",
                                    targetUri = null,
                                    successMsg = s.exportSuccess,
                                    errorMsg = s.exportError
                                ) { file -> vm.shareFile(file, "application/pdf", s.sharePdfBtn) }
                            },
                            onSaveYearlyExpensePdf = { year ->
                                val list = allExpenses.filter { it.year == year }
                                pendingExport = PendingExportAction.ExpensesPdf(
                                    title = "Bill Collect - Yearly Expense Report",
                                    periodLabel = year.toString(),
                                    expenses = list,
                                    filePrefix = "expense_yearly_$year"
                                )
                                pdfCreateLauncher.launch("expense_yearly_$year.pdf")
                            },
                            onShareYearlyExpensePdf = { year ->
                                val list = allExpenses.filter { it.year == year }
                                vm.exportExpensesPdf(
                                    title = "Bill Collect - Yearly Expense Report",
                                    periodLabel = year.toString(),
                                    expenses = list,
                                    fileNamePrefix = "expense_yearly_$year",
                                    targetUri = null,
                                    successMsg = s.exportSuccess,
                                    errorMsg = s.exportError
                                ) { file -> vm.shareFile(file, "application/pdf", s.sharePdfBtn) }
                            },
                            onSaveMonthlySummaryBalancePdf = { ym ->
                                val bills = allBills.filter { it.yearMonth == ym }
                                val exps = allExpenses.filter { it.yearMonth == ym }
                                val prefix = "income_expense_monthly_$ym"
                                pendingExport = PendingExportAction.SummaryPdf(
                                    DateUtils.formatMonthLabel(ym, AppLanguage.EN),
                                    bills,
                                    exps,
                                    prefix
                                )
                                pdfCreateLauncher.launch("$prefix.pdf")
                            },
                            onShareMonthlySummaryBalancePdf = { ym ->
                                val bills = allBills.filter { it.yearMonth == ym }
                                val exps = allExpenses.filter { it.yearMonth == ym }
                                vm.exportSummaryPdf(
                                    DateUtils.formatMonthLabel(ym, AppLanguage.EN),
                                    bills,
                                    exps,
                                    "income_expense_monthly_$ym",
                                    null,
                                    s.exportSuccess,
                                    s.exportError
                                ) { file -> vm.shareFile(file, "application/pdf", s.sharePdfBtn) }
                            },
                            onSaveYearlySummaryBalancePdf = { year ->
                                val bills = allBills.filter { it.year == year }
                                val exps = allExpenses.filter { it.year == year }
                                val prefix = "income_expense_yearly_$year"
                                pendingExport = PendingExportAction.SummaryPdf(year.toString(), bills, exps, prefix)
                                pdfCreateLauncher.launch("$prefix.pdf")
                            },
                            onShareYearlySummaryBalancePdf = { year ->
                                val bills = allBills.filter { it.year == year }
                                val exps = allExpenses.filter { it.year == year }
                                vm.exportSummaryPdf(
                                    year.toString(),
                                    bills,
                                    exps,
                                    "income_expense_yearly_$year",
                                    null,
                                    s.exportSuccess,
                                    s.exportError
                                ) { file -> vm.shareFile(file, "application/pdf", s.sharePdfBtn) }
                            },
                            onSaveMonthlyCsv = { ym ->
                                pendingExport = PendingExportAction.MonthlyCsv(ym)
                                csvCreateLauncher.launch("bill_monthly_$ym.csv")
                            },
                            onShareMonthlyCsv = { ym ->
                                val monthBills = allBills.filter { it.yearMonth == ym }
                                vm.exportCsv(
                                    title = "Bill Collect - $ym",
                                    periodLabel = DateUtils.formatMonthLabel(ym, AppLanguage.EN),
                                    bills = monthBills,
                                    fileNamePrefix = "bill_monthly_$ym",
                                    targetUri = null,
                                    successMsg = s.exportSuccess,
                                    errorMsg = s.exportError
                                ) { file -> vm.shareFile(file, "text/csv", s.shareExcelBtn) }
                            }
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            prefs = prefs,
                            auditLogs = auditLogs,
                            expenseAuditLogs = expenseAuditLogs,
                            biometricAvailable = biometricAvailable,
                            hasNotificationPermission = hasNotificationPermission,
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onLanguageChange = vm::setLanguage,
                            onSetPin = { pin ->
                                vm.setPin(pin) {
                                    scope.launch { snackbarHostState.showSnackbar(s.pinSavedMsg) }
                                }
                            },
                            onSetPinEnabled = vm::setPinEnabled,
                            onSetAutoLockMinutes = vm::setAutoLockMinutes,
                            onSetLockOnBackground = vm::setLockOnBackground,
                            onSetBiometricEnabled = vm::setBiometricEnabled,
                            onRemovePin = vm::removePin,
                            onLockNow = vm::lockAppNow,
                            onSetRemindersEnabled = vm::setRemindersEnabled,
                            onSetReminderTime = vm::setReminderTime,
                            onSaveBackup = {
                                pendingExport = PendingExportAction.BackupJson
                                backupCreateLauncher.launch("bill_collect_backup_${DateUtils.formatDateIso(DateUtils.todayEpochDay())}.json")
                            },
                            onShareBackup = {
                                vm.shareBackup(s.exportError) { file ->
                                    vm.shareFile(file, "application/json", s.shareBackupBtn)
                                }
                            },
                            onRestoreBackup = {
                                restoreOpenLauncher.launch(arrayOf("application/json", "text/*"))
                            }
                        )
                    }
                }
            }
        }

        viewingDayEpoch?.let { epochDay ->
            val dayBills = allBills.filter { it.collectionDateEpochDay == epochDay }
            DayBillsDialog(
                epochDay = epochDay,
                bills = dayBills,
                onAddForDate = {
                    viewingDayEpoch = null
                    newBillInitialDate = epochDay
                    currentDest = AppDestination.NEW_BILL
                },
                onEditBill = { bill -> editingBill = bill },
                onDeleteBill = { bill -> deletingBill = bill },
                onCustomerClick = navigateToCustomer,
                onDismiss = { viewingDayEpoch = null }
            )
        }

        editingBill?.let { existing ->
            EditBillDialog(
                existingBill = existing,
                onLookupCustomer = vm::findLatestCustomer,
                onSaveEdit = { rawId, name, addr, prevMinor, currMinor, prevPaid, epochDay, timeMillis, handedOver ->
                    vm.updateBill(
                        existing = existing,
                        rawCustomerId = rawId,
                        customerName = name,
                        address = addr,
                        previousAmountMinor = prevMinor,
                        amountMinor = currMinor,
                        previousPaymentPaid = prevPaid,
                        epochDay = epochDay,
                        collectionTimeMillis = timeMillis,
                        isHandedOver = handedOver,
                        successMsg = s.billUpdatedMsg,
                        onDone = { editingBill = null }
                    )
                },
                onDismiss = { editingBill = null }
            )
        }

        deletingBill?.let { bill ->
            ConfirmDeleteDialog(
                title = s.deleteConfirmTitle,
                message = s.deleteConfirmMessage,
                confirmLabel = s.confirmDelete,
                onConfirm = {
                    deletingBill = null
                    vm.deleteBill(bill, s.billDeletedMsg)
                },
                onDismiss = { deletingBill = null }
            )
        }

        editingExpense?.let { existing ->
            EditExpenseDialog(
                existingExpense = existing,
                onSaveEdit = { cat, desc, amtMinor, epochDay, timeMillis, note ->
                    vm.updateExpense(
                        existing = existing,
                        category = cat,
                        description = desc,
                        amountMinor = amtMinor,
                        expenseDateEpochDay = epochDay,
                        expenseTimeMillis = timeMillis,
                        note = note,
                        successMsg = s.expenseUpdatedMsg,
                        onDone = { editingExpense = null }
                    )
                },
                onDismiss = { editingExpense = null }
            )
        }

        deletingExpense?.let { expense ->
            ConfirmDeleteDialog(
                title = s.deleteConfirmTitle,
                message = s.deleteExpenseConfirmMsg,
                confirmLabel = s.confirmDelete,
                onConfirm = {
                    deletingExpense = null
                    vm.deleteExpense(expense, s.expenseDeletedMsg)
                },
                onDismiss = { deletingExpense = null }
            )
        }

        pendingRestoreUri?.let { uri ->
            AlertDialog(
                onDismissRequest = { pendingRestoreUri = null },
                title = { Text(s.restoreConfirmTitle, fontWeight = FontWeight.Bold) },
                text = { Text(s.restoreConfirmMsg) },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingRestoreUri = null
                            vm.restoreFromUri(uri, s.restoreSuccessMsg, s.exportError)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White)
                    ) { Text(s.confirm, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingRestoreUri = null }) { Text(s.cancel) }
                }
            )
        }
    }
}
