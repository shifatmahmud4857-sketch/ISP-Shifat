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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.CustomerBillingSummary
import com.example.data.CustomerEntity
import com.example.ui.components.DeveloperFooter
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AddEditCustomerDialog
import com.example.ui.screens.AddExpenseDialog
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.CustomerProfileScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DailyAccountsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FirstRunSecurityDialog
import com.example.ui.screens.RecordPaymentDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.IspBillingTheme
import com.example.ui.theme.RoyalBlue
import com.example.viewmodel.CustomerFilter
import com.example.viewmodel.IspViewModel
import kotlinx.coroutines.launch

enum class MainTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    CUSTOMERS("customers", Icons.Rounded.Group, Icons.Outlined.Group),
    DAILY("daily", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    REPORTS("reports", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    SETTINGS("settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IspBillingApp()
        }
    }
}

@Composable
fun IspBillingApp(viewModel: IspViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val authInitialized by viewModel.authInitialized.collectAsStateWithLifecycle()
    val appStrings = remember(settings.language) { stringsFor(settings.language) }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        IspBillingTheme(darkTheme = settings.darkTheme) {
            if (!authInitialized) {
                Box(modifier = Modifier.fillMaxSize())
            } else if (settings.adminLockEnabled && settings.hasAdminPassword && !isUnlocked) {
                AdminLoginScreen(
                    businessName = settings.businessName,
                    language = settings.language,
                    onLanguageChange = viewModel::setLanguage,
                    onVerifyPassword = viewModel::verifyAndUnlock
                )
            } else if (!settings.onboardingSecurityShown && !settings.hasAdminPassword) {
                FirstRunSecurityDialog(
                    onSetPassword = { pwd ->
                        viewModel.setAdminPassword(pwd) {
                            viewModel.emitMessage(appStrings.passwordSaved)
                        }
                    },
                    onSkip = viewModel::skipSecurityOnboarding
                )
            } else {
                MainAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MainAppShell(viewModel: IspViewModel) {
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val allSummaries by viewModel.billingSummaries.collectAsStateWithLifecycle()
    val filteredCustomers by viewModel.filteredCustomers.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val customerFilter by viewModel.customerFilter.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var activeProfileCustomerId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Shared dialogs state
    var showCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var suggestedCode by remember { mutableStateOf("ISP-1001") }
    var paymentTarget by remember { mutableStateOf<CustomerBillingSummary?>(null) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back button closes Customer Profile or returns to Dashboard
    BackHandler(enabled = activeProfileCustomerId != null) {
        activeProfileCustomerId = null
    }
    BackHandler(enabled = activeProfileCustomerId == null && currentTab != MainTab.DASHBOARD) {
        currentTab = MainTab.DASHBOARD
    }

    fun openAddCustomerDialog() {
        scope.launch {
            suggestedCode = viewModel.getNextCustomerCode()
            editingCustomer = null
            showCustomerDialog = true
        }
    }

    fun openEditCustomerDialog(customer: CustomerEntity) {
        editingCustomer = customer
        suggestedCode = customer.customerCode
        showCustomerDialog = true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding()) {
                // Bottom Navigation Bar hidden on deep profile sub-screen? Keep accessible OR clean bar + mandatory footer!
                if (activeProfileCustomerId == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        windowInsets = WindowInsets(0.dp)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = when (tab) {
                                MainTab.DASHBOARD -> s.navDashboard
                                MainTab.CUSTOMERS -> s.navCustomers
                                MainTab.DAILY -> s.navDaily
                                MainTab.REPORTS -> s.navReports
                                MainTab.SETTINGS -> s.navSettings
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    activeProfileCustomerId = null
                                    currentTab = tab
                                },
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
                }
                // Mandatory Developer Credit Footer visible on EVERY screen including Dashboard & Profile
                DeveloperFooter()
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val profileId = activeProfileCustomerId
            val profileSummary = profileId?.let { id -> allSummaries.firstOrNull { it.customer.id == id } }

            if (profileId != null && profileSummary != null) {
                val custPayments by viewModel.observePaymentsForCustomer(profileId)
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                CustomerProfileScreen(
                    summary = profileSummary,
                    payments = custPayments,
                    onBack = { activeProfileCustomerId = null },
                    onEditCustomer = { openEditCustomerDialog(profileSummary.customer) },
                    onDeleteCustomer = {
                        viewModel.deleteCustomer(profileSummary.customer) {
                            activeProfileCustomerId = null
                            viewModel.emitMessage(s.done)
                        }
                    },
                    onToggleConnection = { status ->
                        viewModel.setConnectionStatus(profileSummary.customer, status)
                        viewModel.emitMessage(s.savedMsg)
                    },
                    onCollectBill = { paymentTarget = profileSummary },
                    onDeletePayment = { pay -> viewModel.deletePayment(pay) }
                )
            } else {
                Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                    when (tab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            settings = settings,
                            metrics = metrics,
                            onToggleLanguage = {
                                viewModel.setLanguage(
                                    if (settings.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                                )
                            },
                            onLockClick = viewModel::lockNow,
                            onAddCustomer = ::openAddCustomerDialog,
                            onOpenCustomers = { filter ->
                                viewModel.setCustomerFilter(filter)
                                currentTab = MainTab.CUSTOMERS
                            },
                            onOpenCustomerProfile = { id -> activeProfileCustomerId = id },
                            onCollectBill = { paymentTarget = it },
                            onOpenDailyAddExpense = {
                                currentTab = MainTab.DAILY
                                showAddExpenseDialog = true
                            },
                            onSendAlerts = viewModel::sendAlertsNow
                        )

                        MainTab.CUSTOMERS -> CustomersScreen(
                            customers = filteredCustomers,
                            totalCount = allSummaries.size,
                            searchQuery = searchQuery,
                            activeFilter = customerFilter,
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterChange = viewModel::setCustomerFilter,
                            onAddCustomerClick = ::openAddCustomerDialog,
                            onOpenProfile = { id -> activeProfileCustomerId = id },
                            onCollectBill = { paymentTarget = it }
                        )

                        MainTab.DAILY -> DailyAccountsScreen(
                            dailySummary = dailySummary,
                            onDateChange = viewModel::setDailyEpochDay,
                            onAddExpenseClick = { showAddExpenseDialog = true },
                            onDeletePayment = viewModel::deletePayment,
                            onDeleteExpense = viewModel::deleteExpense
                        )

                        MainTab.REPORTS -> ReportsScreen(
                            customers = allSummaries,
                            buildReport = viewModel::buildReport,
                            onExportPdf = { report, prefix, uri, onShare ->
                                viewModel.exportReportPdf(
                                    report = report,
                                    filePrefix = prefix,
                                    targetUri = uri,
                                    successMsg = s.exportSuccess,
                                    failMsg = s.exportFailed,
                                    onShareFile = onShare
                                )
                            },
                            onExportExcel = { report, prefix, uri, onShare ->
                                viewModel.exportReportExcel(
                                    report = report,
                                    filePrefix = prefix,
                                    targetUri = uri,
                                    successMsg = s.exportSuccess,
                                    failMsg = s.exportFailed,
                                    onShareFile = onShare
                                )
                            }
                        )

                        MainTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onLanguageChange = viewModel::setLanguage,
                            onDarkThemeChange = viewModel::setDarkTheme,
                            onSaveBusinessProfile = { name, phone, addr ->
                                viewModel.updateBusinessProfile(name, phone, addr, s.savedMsg)
                            },
                            onSaveBillingDefaults = { due, grace, rem ->
                                viewModel.updateBillingDefaults(due, grace, rem, s.savedMsg)
                            },
                            onSendAlertsNow = viewModel::sendAlertsNow,
                            onSetPassword = { pwd ->
                                viewModel.setAdminPassword(pwd) {
                                    viewModel.emitMessage(s.passwordSaved)
                                }
                            },
                            onToggleLock = viewModel::setAdminLockEnabled,
                            onRemovePassword = {
                                viewModel.removeAdminPassword()
                                viewModel.emitMessage(s.savedMsg)
                            },
                            onLockNow = viewModel::lockNow,
                            onAutoBackupToggle = viewModel::setAutoBackupEnabled,
                            onBackupLocal = { viewModel.runManualBackup(s.backupSavedMsg) },
                            onExportBackupUri = { uri -> viewModel.exportBackupToUri(uri, s.backupSavedMsg) },
                            onShareBackup = viewModel::shareBackupFile,
                            onRestoreAutoBackup = { viewModel.restoreFromAutoBackup(s.restoreSuccessMsg) },
                            onRestoreUri = { uri -> viewModel.restoreFromUri(uri, s.restoreSuccessMsg) },
                            onSaveMikrotik = { h, p, u, prof ->
                                viewModel.updateMikrotikConfig(h, p, u, prof, s.savedMsg)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCustomerDialog) {
        AddEditCustomerDialog(
            existingCustomer = editingCustomer,
            defaultDueDay = settings.defaultDueDay,
            defaultGraceDays = settings.defaultGraceDays,
            suggestedCode = suggestedCode,
            onDismiss = { showCustomerDialog = false },
            onSave = { code, name, mobile, addr, bill, prevDue, connDate, dueDay, grace, pkg, status, pppoe, notes ->
                viewModel.saveCustomer(
                    existingId = editingCustomer?.id,
                    customerCode = code,
                    name = name,
                    mobile = mobile,
                    address = addr,
                    monthlyBill = bill,
                    previousDue = prevDue,
                    connectionDateEpochDay = connDate,
                    dueDayOfMonth = dueDay,
                    graceDays = grace,
                    packageName = pkg,
                    connectionStatus = status,
                    pppoeUser = pppoe,
                    notes = notes
                ) { result ->
                    result.onSuccess {
                        showCustomerDialog = false
                        viewModel.emitMessage(s.savedMsg)
                    }
                }
            }
        )
    }

    paymentTarget?.let { target ->
        RecordPaymentDialog(
            summary = target,
            onDismiss = { paymentTarget = null },
            onConfirm = { amount, method, date, ym, ref, note ->
                viewModel.recordPayment(
                    customer = target.customer,
                    amount = amount,
                    method = method,
                    paymentDateEpochDay = date,
                    billingMonth = ym,
                    reference = ref,
                    note = note
                ) {
                    paymentTarget = null
                    viewModel.emitMessage(s.savedMsg)
                }
            }
        )
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            initialEpochDay = dailySummary.epochDay,
            onDismiss = { showAddExpenseDialog = false },
            onConfirm = { title, cat, amt, day, method, note ->
                viewModel.addExpense(title, cat, amt, day, method, note) {
                    showAddExpenseDialog = false
                    viewModel.emitMessage(s.savedMsg)
                }
            }
        )
    }
}
