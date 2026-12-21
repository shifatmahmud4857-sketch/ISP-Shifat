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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillRecordEntity
import com.example.data.DashboardState
import com.example.data.DateUtils
import com.example.data.ExpenseEntity
import com.example.ui.components.BillRecordCard
import com.example.ui.components.ExpenseRecordCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPartial

@Composable
fun DashboardScreen(
    state: DashboardState,
    onNewBillClick: () -> Unit,
    onHandoverClick: () -> Unit,
    onPdfReportsClick: () -> Unit,
    onOpenMonthlyReport: () -> Unit,
    onOpenAllBills: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenExpenses: () -> Unit,
    onCustomerClick: (String) -> Unit,
    onEditBill: (BillRecordEntity) -> Unit,
    onDeleteBill: (BillRecordEntity) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onDayClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Header Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Navy900, Navy800, RoyalBlue)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DateUtils.formatDate(state.todayEpochDay, s.language),
                                color = SkyAccent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = DateUtils.formatMonthLabel(state.currentYearMonth, s.language),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = s.dashTodayTotal,
                            color = Color.White.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = DateUtils.formatMoney(state.todayTotalMinor, s.language, true),
                            color = Color.White,
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onNewBillClick,
                                colors = ButtonDefaults.buttonColors(containerColor = SkyAccent, contentColor = Navy900),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dash_new_bill_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.navNewBill, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onHandoverClick,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dash_handover_btn")
                            ) {
                                Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.navHandover, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 8 Mandatory Dashboard KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardKpiCard(
                        icon = Icons.Rounded.Today,
                        accent = RoyalBlue,
                        label = s.dashTodayTotal,
                        value = DateUtils.formatMoney(state.todayTotalMinor, s.language),
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        icon = Icons.Rounded.CalendarMonth,
                        accent = Navy800,
                        label = s.dashMonthTotal,
                        value = DateUtils.formatMoney(state.monthTotalMinor, s.language),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardKpiCard(
                        icon = Icons.Rounded.Groups,
                        accent = StatusInfo,
                        label = s.dashTodayCustomers,
                        value = "${DateUtils.formatNumber(state.todayCustomerCount, s.language)} ${s.customersUnit}",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        icon = Icons.Rounded.ReceiptLong,
                        accent = RoyalBlue,
                        label = s.dashMonthBills,
                        value = "${DateUtils.formatNumber(state.monthBillCount, s.language)} ${s.billsUnit}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardKpiCard(
                        icon = Icons.Rounded.CheckCircle,
                        accent = StatusPaid,
                        label = "${s.dashTodayHandedOver} (${DateUtils.formatNumber(state.totalHandedOverBillCount, s.language)} ${s.billsUnit})",
                        value = DateUtils.formatMoney(state.totalHandedOverAllMinor, s.language),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onHandoverClick() }
                    )
                    DashboardKpiCard(
                        icon = Icons.Rounded.Schedule,
                        accent = StatusPartial,
                        label = "${s.dashTodayPending} (${DateUtils.formatNumber(state.totalPendingBillCount, s.language)} ${s.billsUnit})",
                        value = DateUtils.formatMoney(state.totalPendingAllMinor, s.language),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onHandoverClick() }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardKpiCard(
                        icon = Icons.Rounded.People,
                        accent = Navy900,
                        label = s.dashTotalCustomers,
                        value = "${DateUtils.formatNumber(state.totalCustomerCount, s.language)} ${s.customersUnit}",
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenCustomers() }
                    )
                    DashboardKpiCard(
                        icon = Icons.Rounded.TrendingUp,
                        accent = StatusPaid,
                        label = s.dashMonthlyTotal,
                        value = DateUtils.formatMoney(state.currentMonthReport.totalMinor, s.language),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenMonthlyReport() }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardKpiCard(
                        icon = Icons.Rounded.MoneyOff,
                        accent = StatusOverdue,
                        label = s.dashTodayExpense,
                        value = DateUtils.formatMoney(state.todayExpenseMinor, s.language),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenExpenses() }
                    )
                    DashboardKpiCard(
                        icon = Icons.Rounded.MoneyOff,
                        accent = StatusOverdue,
                        label = s.dashMonthExpense,
                        value = DateUtils.formatMoney(state.monthExpenseMinor, s.language),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenExpenses() }
                    )
                }
                // Total Income, Total Expense & Net Balance (Income - Expense) Summary Card
                Surface(
                    color = Navy900,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dash_net_balance_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = s.dashNetBalance,
                                tint = SkyAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = s.menuIncomeExpenseSummary,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                    .padding(8.dp)
                            ) {
                                Text(s.dashTotalIncome, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(DateUtils.formatMoney(state.totalIncomeAllMinor, s.language), color = Color(0xFF34D399), fontFamily = PlusJakartaFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                    .padding(8.dp)
                            ) {
                                Text(s.dashTotalExpense, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(DateUtils.formatMoney(state.totalExpenseAllMinor, s.language), color = Color(0xFFFCA5A5), fontFamily = PlusJakartaFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SkyAccent.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.dashNetBalance,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = DateUtils.formatMoney(state.netBalanceAllMinor, s.language, true),
                                color = SkyAccent,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Next Bill Collection Reminders Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                        Text(
                            text = s.dashRemindersTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Navy900
                        )
                    }
                    if (state.upcomingReminders.isEmpty()) {
                        Text(
                            text = s.dashNoReminders,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.upcomingReminders.forEach { r ->
                            Surface(
                                color = SkyAccent.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCustomerClick(r.customerId) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${r.customerId} • ${r.customerName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Navy900,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${s.nextCollectionLabel}: ${DateUtils.formatDate(r.nextCollectionEpochDay, s.language)}  |  ${s.reminderOnLabel}: ${DateUtils.formatDayMonth(r.reminderEpochDay, s.language)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = DateUtils.formatMoney(r.previousAmountMinor, s.language),
                                        fontFamily = PlusJakartaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = RoyalBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick PDF Report shortcut
        item {
            OutlinedButton(
                onClick = onPdfReportsClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dash_pdf_btn")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = RoyalBlue)
                Spacer(Modifier.width(8.dp))
                Text(s.menuPdfReports, fontWeight = FontWeight.Bold, color = RoyalBlue)
            }
        }

        // Recent Bill Collections Section
        if (state.recentBills.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.dashRecentTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onOpenAllBills) {
                        Text(s.viewAll, fontWeight = FontWeight.Bold, color = RoyalBlue)
                    }
                }
            }
            items(state.recentBills, key = { "recent_${it.id}" }) { bill ->
                BillRecordCard(
                    bill = bill,
                    showDate = true,
                    onEdit = { onEditBill(bill) },
                    onDelete = { onDeleteBill(bill) },
                    onCustomerClick = { onCustomerClick(bill.customerId) }
                )
            }
        }

        // Recent Expenses Section
        if (state.recentExpenses.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.dashRecentExpensesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onOpenExpenses) {
                        Text(s.viewAll, fontWeight = FontWeight.Bold, color = StatusOverdue)
                    }
                }
            }
            items(state.recentExpenses, key = { "recent_exp_${it.id}" }) { exp ->
                ExpenseRecordCard(
                    expense = exp,
                    onEdit = { onEditExpense(exp) },
                    onDelete = { onDeleteExpense(exp) }
                )
            }
        }

        // Current Month Serial Breakdown header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.monthSummaryTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenMonthlyReport) {
                    Text(s.viewAll, fontWeight = FontWeight.Bold, color = RoyalBlue)
                }
            }
        }

        // Serial day list for current month
        items(state.currentMonthReport.days, key = { it.epochDay }) { row ->
            val isToday = row.epochDay == state.todayEpochDay
            Surface(
                onClick = { onDayClick(row.epochDay) },
                color = if (isToday) SkyAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (isToday) 1.5.dp else 1.dp,
                    color = if (isToday) RoyalBlue else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = if (isToday) RoyalBlue else Navy900.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = DateUtils.formatNumber(row.dayOfMonth, s.language),
                                color = if (isToday) Color.White else Navy900,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = DateUtils.formatDayMonth(row.epochDay, s.language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (isToday) {
                                    Surface(color = RoyalBlue, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = s.todayBadge,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            if (row.billCount > 0) {
                                Text(
                                    text = "${DateUtils.formatNumber(row.customerCount, s.language)} ${s.customersUnit} • ${DateUtils.formatNumber(row.billCount, s.language)} ${s.billsUnit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = DateUtils.formatMoney(row.totalMinor, s.language, true),
                            fontWeight = FontWeight.Bold,
                            color = if (row.totalMinor > 0L) StatusPaid else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.5.sp
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Large Month Total Summary Card at Bottom
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
                color = Navy900,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = s.dashMonthlyTotal,
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${DateUtils.formatNumber(state.currentMonthReport.totalBills, s.language)} ${s.billsUnit} • ${DateUtils.formatNumber(state.currentMonthReport.uniqueCustomers, s.language)} ${s.customersUnit}",
                            color = SkyAccent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = DateUtils.formatMoney(state.currentMonthReport.totalMinor, s.language, true),
                        color = Color.White,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiCard(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(19.dp))
            }
            Text(
                text = value,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp
            )
        }
    }
}
