package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.data.BillRecordEntity
import com.example.data.DateUtils
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DeveloperFooter
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.BackupRestoreDialog
import com.example.ui.screens.BillFormDialog
import com.example.ui.screens.BillsListScreen
import com.example.ui.screens.DailyReportScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DayBillsDialog
import com.example.ui.screens.MonthlyReportScreen
import com.example.ui.theme.IspBillingTheme
import com.example.ui.theme.RoyalBlue
import com.example.viewmodel.BillViewModel

enum class BillTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    DAILY("daily", Icons.Rounded.Today, Icons.Outlined.Today),
    MONTHLY("monthly", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    BILLS("bills", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BillCollectApp()
        }
    }
}

@Composable
fun BillCollectApp(viewModel: BillViewModel = viewModel()) {
    val prefs by viewModel.appPrefs.collectAsStateWithLifecycle()
    val appStrings = remember(prefs.language) { stringsFor(prefs.language) }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        IspBillingTheme(darkTheme = false) {
            BillCollectShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun BillCollectShell(viewModel: BillViewModel) {
    val s = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.appPrefs.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val dailyTotals by viewModel.dailyTotals.collectAsStateWithLifecycle()
    val monthlyReport by viewModel.monthlyReport.collectAsStateWithLifecycle()
    val allBills by viewModel.allBills.collectAsStateWithLifecycle()
    val filteredBills by viewModel.filteredBills.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(BillTab.DASHBOARD) }
    var showBillForm by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<BillRecordEntity?>(null) }
    var formInitialEpochDay by remember { mutableStateOf(DateUtils.todayEpochDay()) }
    var selectedDayEpoch by remember { mutableStateOf<Long?>(null) }
    var billToDelete by remember { mutableStateOf<BillRecordEntity?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = currentTab != BillTab.DASHBOARD) {
        currentTab = BillTab.DASHBOARD
    }

    fun openNewBill(epochDay: Long = DateUtils.todayEpochDay()) {
        editingBill = null
        formInitialEpochDay = epochDay
        showBillForm = true
    }

    fun openEditBill(bill: BillRecordEntity) {
        editingBill = bill
        formInitialEpochDay = bill.collectionDateEpochDay
        showBillForm = true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (currentTab != BillTab.DASHBOARD) {
                FloatingActionButton(
                    onClick = { openNewBill() },
                    containerColor = RoyalBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("collect_bill_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = s.collectBillBtn)
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding()) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    windowInsets = WindowInsets(0.dp)
                ) {
                    BillTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val label = when (tab) {
                            BillTab.DASHBOARD -> s.navDashboard
                            BillTab.DAILY -> s.navDaily
                            BillTab.MONTHLY -> s.navMonthly
                            BillTab.BILLS -> s.navBills
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = RoyalBlue,
                                indicatorColor = RoyalBlue
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                        )
                    }
                }
                // Mandatory permanent footer visible on every screen
                DeveloperFooter()
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = currentTab, label = "bill_tab_crossfade") { tab ->
                when (tab) {
                    BillTab.DASHBOARD -> DashboardScreen(
                        state = dashboardState,
                        onToggleLanguage = {
                            viewModel.setLanguage(
                                if (prefs.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                            )
                        },
                        onOpenBackup = { showBackupDialog = true },
                        onCollectBill = { openNewBill() },
                        onOpenMonthlyTab = { currentTab = BillTab.MONTHLY },
                        onDayClick = { selectedDayEpoch = it }
                    )

                    BillTab.DAILY -> DailyReportScreen(
                        dailyTotals = dailyTotals,
                        onDayClick = { selectedDayEpoch = it },
                        onAddBillClick = { openNewBill() }
                    )

                    BillTab.MONTHLY -> MonthlyReportScreen(
                        report = monthlyReport,
                        onPrevMonth = { viewModel.shiftMonth(-1) },
                        onNextMonth = { viewModel.shiftMonth(1) },
                        onDayClick = { selectedDayEpoch = it }
                    )

                    BillTab.BILLS -> BillsListScreen(
                        bills = filteredBills,
                        searchQuery = searchQuery,
                        onSearchChange = viewModel::setSearchQuery,
                        onEditBill = ::openEditBill,
                        onDeleteBill = { billToDelete = it },
                        onAddBillClick = { openNewBill() }
                    )
                }
            }
        }
    }

    if (showBillForm) {
        BillFormDialog(
            existingBill = editingBill,
            initialEpochDay = formInitialEpochDay,
            onDismiss = { showBillForm = false },
            onSave = { custId, custName, amountMinor, dateEpoch ->
                val isEdit = editingBill != null
                viewModel.saveBill(
                    existing = editingBill,
                    customerId = custId,
                    customerName = custName,
                    amountMinor = amountMinor,
                    collectionDateEpochDay = dateEpoch,
                    successMsg = if (isEdit) s.billUpdatedMsg else s.billSavedMsg
                ) {
                    showBillForm = false
                }
            }
        )
    }

    selectedDayEpoch?.let { epoch ->
        val dayBills = remember(allBills, epoch) {
            allBills.filter { it.collectionDateEpochDay == epoch }
        }
        DayBillsDialog(
            epochDay = epoch,
            bills = dayBills,
            onDismiss = { selectedDayEpoch = null },
            onAddBillForDate = { d ->
                selectedDayEpoch = null
                openNewBill(d)
            },
            onEditBill = { bill -> openEditBill(bill) },
            onDeleteBill = { bill -> billToDelete = bill }
        )
    }

    billToDelete?.let { bill ->
        ConfirmDeleteDialog(
            title = s.deleteConfirmTitle,
            message = "${bill.customerName} (${bill.customerId}) — ${DateUtils.formatMoney(bill.amountMinor, s.language)}\n${s.deleteConfirmMsg}",
            confirmLabel = s.delete,
            onConfirm = {
                viewModel.deleteBill(bill, s.billDeletedMsg)
                billToDelete = null
            },
            onDismiss = { billToDelete = null }
        )
    }

    if (showBackupDialog) {
        BackupRestoreDialog(
            lastBackupMillis = prefs.lastBackupMillis,
            onDismiss = { showBackupDialog = false },
            onExportToUri = { uri ->
                viewModel.exportBackupToUri(uri, s.backupSuccessMsg, s.backupErrorMsg)
            },
            onShareBackup = {
                viewModel.shareBackup(s.backupErrorMsg) { file ->
                    viewModel.shareBackupFile(file, s.shareBackupBtn)
                }
            },
            onRestoreFromUri = { uri ->
                viewModel.restoreFromUri(uri, s.restoreSuccessMsg, s.backupErrorMsg)
            }
        )
    }
}
