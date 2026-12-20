package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AppSettings
import com.example.data.BillStatus
import com.example.data.CustomerBillingSummary
import com.example.data.DashboardMetrics
import com.example.data.DateUtils
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPartial
import com.example.viewmodel.CustomerFilter

@Composable
fun DashboardScreen(
    settings: AppSettings,
    metrics: DashboardMetrics,
    onToggleLanguage: () -> Unit,
    onLockClick: () -> Unit,
    onAddCustomer: () -> Unit,
    onOpenCustomers: (CustomerFilter) -> Unit,
    onOpenCustomerProfile: (Long) -> Unit,
    onCollectBill: (CustomerBillingSummary) -> Unit,
    onOpenDailyAddExpense: () -> Unit,
    onSendAlerts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val currentMonthLabel = DateUtils.formatMonthLabel(DateUtils.currentYearMonth(), s.language)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Navy Overview Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Navy900, Navy800, Navy700)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.businessName.ifBlank { s.appName },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${s.greetingTitle} • $currentMonthLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = SkyAccent
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = onToggleLanguage,
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("dashboard_lang_toggle")
                            ) {
                                Text(
                                    text = if (settings.language == AppLanguage.BN) "EN" else "বাং",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            if (settings.hasAdminPassword) {
                                IconButton(
                                    onClick = onLockClick,
                                    modifier = Modifier.testTag("dashboard_lock_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = s.lockAppNow,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Two big headline financial figures
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMoneyBox(
                            label = s.thisMonthCollection,
                            amount = DateUtils.formatCurrency(metrics.thisMonthCollection, s.language),
                            accent = Color(0xFF34D399),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMoneyBox(
                            label = s.totalDueAmount,
                            amount = DateUtils.formatCurrency(metrics.totalDueAmount, s.language),
                            accent = Color(0xFFFBBF24),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Reminder Alert Banner (3-day / 1-day / due day / overdue)
        if (metrics.reminderAlerts.isNotEmpty()) {
            item {
                Surface(
                    color = StatusOverdue.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, StatusOverdue.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(StatusOverdue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = StatusOverdue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${metrics.reminderAlerts.size} ${s.reminderAlertBanner}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = s.manualApprovalNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onSendAlerts,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("dashboard_send_alerts_btn")
                        ) {
                            Text(s.sendReminderNow, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = s.quickActions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        label = s.addCustomer,
                        icon = Icons.Rounded.Add,
                        color = RoyalBlue,
                        onClick = onAddCustomer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_customer_btn")
                    )
                    QuickActionTile(
                        label = s.collectBill,
                        icon = Icons.Rounded.Payments,
                        color = StatusPaid,
                        onClick = { onOpenCustomers(CustomerFilter.UNPAID) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_collect_bill_btn")
                    )
                    QuickActionTile(
                        label = s.addExpense,
                        icon = Icons.Rounded.ReceiptLong,
                        color = StatusPartial,
                        onClick = onOpenDailyAddExpense,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_expense_btn")
                    )
                }
            }
        }

        // Metric Grid - 4 rows of 2 cards covering all requested Dashboard KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = s.totalCustomers,
                        value = metrics.totalCustomers.toString(),
                        icon = Icons.Rounded.Group,
                        accentColor = RoyalBlue,
                        onClick = { onOpenCustomers(CustomerFilter.ALL) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = s.todayCollection,
                        value = DateUtils.formatCurrency(metrics.todayCollection, s.language),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accentColor = StatusPaid,
                        subtitle = "${metrics.todayPaidCustomers} ${s.todayPaidCustomers}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = s.activeCustomers,
                        value = metrics.activeCustomers.toString(),
                        icon = Icons.Rounded.Wifi,
                        accentColor = StatusPaid,
                        onClick = { onOpenCustomers(CustomerFilter.ALL) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = s.disabledCustomers,
                        value = metrics.disabledCustomers.toString(),
                        icon = Icons.Rounded.WifiOff,
                        accentColor = StatusOverdue,
                        onClick = { onOpenCustomers(CustomerFilter.DISABLED) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = s.unpaidCustomers,
                        value = metrics.unpaidCustomers.toString(),
                        icon = Icons.Rounded.PendingActions,
                        accentColor = StatusPartial,
                        onClick = { onOpenCustomers(CustomerFilter.UNPAID) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = s.overdueCustomers,
                        value = metrics.overdueCustomers.toString(),
                        icon = Icons.Rounded.WarningAmber,
                        accentColor = StatusOverdue,
                        onClick = { onOpenCustomers(CustomerFilter.OVERDUE) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(
                        title = s.todayPaidCustomers,
                        value = metrics.todayPaidCustomers.toString(),
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = StatusPaid,
                        onClick = { onOpenCustomers(CustomerFilter.PAID) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = s.thisMonthExpense,
                        value = DateUtils.formatCurrency(metrics.thisMonthExpense, s.language),
                        icon = Icons.Rounded.ReceiptLong,
                        accentColor = Navy700,
                        onClick = onOpenDailyAddExpense,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Upcoming Line Closing Section
        item {
            SectionHeader(
                title = s.upcomingLineClosing,
                actionLabel = if (metrics.upcomingClosings.isNotEmpty()) s.all else null,
                onActionClick = { onOpenCustomers(CustomerFilter.OVERDUE) }
            )
        }

        if (metrics.upcomingClosings.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (metrics.totalCustomers == 0) {
                        EmptyStateView(
                            icon = Icons.Rounded.Wifi,
                            title = s.emptyCustomersTitle,
                            body = s.emptyCustomersBody,
                            actionLabel = s.addCustomer,
                            onAction = onAddCustomer
                        )
                    } else {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusPaid
                            )
                            Text(
                                text = s.noUpcomingClosing,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(metrics.upcomingClosings, key = { it.customer.id }) { summary ->
                UpcomingClosingCard(
                    summary = summary,
                    onClick = { onOpenCustomerProfile(summary.customer.id) },
                    onCollect = { onCollectBill(summary) }
                )
            }
        }
    }
}

@Composable
private fun HeroMoneyBox(
    label: String,
    amount: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amount,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UpcomingClosingCard(
    summary: CustomerBillingSummary,
    onClick: () -> Unit,
    onCollect: () -> Unit
) {
    val s = LocalAppStrings.current
    val closeText = when {
        summary.daysUntilClose < 0L -> s.closeOverdue
        summary.daysUntilClose == 0L -> s.closeToday
        else -> "${summary.daysUntilClose} ${s.closeInDays}"
    }
    val urgencyColor = if (summary.daysUntilClose <= 1L || summary.status == BillStatus.OVERDUE) {
        StatusOverdue
    } else {
        StatusPartial
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, urgencyColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(urgencyColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = urgencyColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = summary.customer.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    BillStatusBadge(status = summary.status)
                }
                Text(
                    text = "${summary.customer.customerCode} • ${DateUtils.formatShortDate(summary.closingDateEpochDay, s.language)} ($closeText)",
                    style = MaterialTheme.typography.bodySmall,
                    color = urgencyColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = DateUtils.formatCurrency(summary.remainingDue, s.language),
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = onCollect,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusPaid, contentColor = Color.White),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(s.collectBill, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
