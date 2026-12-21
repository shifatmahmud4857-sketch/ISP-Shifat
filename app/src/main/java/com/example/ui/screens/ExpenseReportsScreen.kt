package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillRecordEntity
import com.example.data.CategoryTotalItem
import com.example.data.DailyExpenseTotalItem
import com.example.data.DateUtils
import com.example.data.ExpenseEntity
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExpenseRecordCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPartial
import java.util.Locale

@Composable
fun DailyExpenseScreen(
    dailyExpenses: List<DailyExpenseTotalItem>,
    allExpenses: List<ExpenseEntity>,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onExportDailyExpensePdf: (Long, List<ExpenseEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var selectedDate by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
    val selectedDayList = remember(allExpenses, selectedDate) {
        allExpenses.filter { it.expenseDateEpochDay == selectedDate }
    }
    val selectedTotal = remember(selectedDayList) { selectedDayList.sumOf { it.amountMinor } }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("daily_expense_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            DateSelectorField(label = s.selectDate, selectedEpochDay = selectedDate, onDateSelected = { selectedDate = it })
        }
        item {
            Surface(color = Navy900, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(DateUtils.formatDate(selectedDate, s.language), color = SkyAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text("${DateUtils.formatNumber(selectedDayList.size, s.language)} ${s.expensesUnit}", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
                        }
                        Text(DateUtils.formatMoney(selectedTotal, s.language, true), color = Color(0xFFFCA5A5), fontFamily = PlusJakartaFontFamily, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = { onExportDailyExpensePdf(selectedDate, selectedDayList) },
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.expensePdfBtn, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (selectedDayList.isEmpty()) {
            item { EmptyStateView(icon = Icons.Rounded.MoneyOff, title = s.emptyTitle, body = s.emptyBody) }
        } else {
            items(selectedDayList, key = { it.id }) { exp ->
                ExpenseRecordCard(expense = exp, onEdit = { onEditExpense(exp) }, onDelete = { onDeleteExpense(exp) })
            }
        }

        if (dailyExpenses.isNotEmpty()) {
            item {
                Text(s.dailyExpensesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            }
            items(dailyExpenses, key = { "day_${it.epochDay}" }) { item ->
                Surface(
                    onClick = { selectedDate = item.epochDay },
                    color = if (item.epochDay == selectedDate) SkyAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (item.epochDay == selectedDate) RoyalBlue else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(DateUtils.formatDate(item.epochDay, s.language), fontWeight = FontWeight.Bold)
                            Text("${DateUtils.formatNumber(item.count, s.language)} ${s.expensesUnit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("-${DateUtils.formatMoney(item.totalMinor, s.language, true)}", color = StatusOverdue, fontFamily = PlusJakartaFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyExpenseScreen(
    allExpenses: List<ExpenseEntity>,
    selectedYearMonth: String,
    onShiftMonth: (Int) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onExportMonthlyExpensePdf: (String, List<ExpenseEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val monthExpenses = remember(allExpenses, selectedYearMonth) { allExpenses.filter { it.yearMonth == selectedYearMonth } }
    val monthTotal = remember(monthExpenses) { monthExpenses.sumOf { it.amountMinor } }
    val categoryTotals = remember(monthExpenses) {
        monthExpenses.groupBy { it.category }.map { (cat, list) ->
            CategoryTotalItem(cat, list.sumOf { it.amountMinor }, list.size)
        }.sortedByDescending { it.totalMinor }
    }
    val dailyBreakdown = remember(monthExpenses) {
        monthExpenses.groupBy { it.expenseDateEpochDay }
            .entries
            .sortedByDescending { it.key }
            .map { (day, list) -> Triple(day, list.sumOf { it.amountMinor }, list.size) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("monthly_expense_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { onShiftMonth(-1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = s.prevMonth) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(DateUtils.formatMonthLabel(selectedYearMonth, s.language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Navy900)
                        Text("${DateUtils.formatMoney(monthTotal, s.language, true)} • ${DateUtils.formatNumber(monthExpenses.size, s.language)} ${s.expensesUnit}", style = MaterialTheme.typography.labelSmall, color = StatusOverdue, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onShiftMonth(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = s.nextMonth) }
                }
            }
        }

        if (categoryTotals.isNotEmpty()) {
            item {
                CategoryBreakdownCard(title = s.categoryBreakdownTitle, items = categoryTotals)
            }
        }

        if (dailyBreakdown.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s.dailyExpensesTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Navy900)
                        dailyBreakdown.forEachIndexed { idx, (day, total, count) ->
                            if (idx > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(DateUtils.formatDate(day, s.language), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("${DateUtils.formatNumber(count, s.language)} ${s.expensesUnit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "-${DateUtils.formatMoney(total, s.language, true)}",
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusOverdue
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onExportMonthlyExpensePdf(selectedYearMonth, monthExpenses) },
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = RoyalBlue)
                Spacer(Modifier.width(8.dp))
                Text(s.expensePdfBtn, fontWeight = FontWeight.Bold, color = RoyalBlue)
            }
        }

        if (monthExpenses.isEmpty()) {
            item { EmptyStateView(icon = Icons.Rounded.MoneyOff, title = s.emptyTitle, body = s.emptyBody) }
        } else {
            items(monthExpenses, key = { it.id }) { exp ->
                ExpenseRecordCard(expense = exp, onEdit = { onEditExpense(exp) }, onDelete = { onDeleteExpense(exp) })
            }
        }
    }
}

@Composable
fun YearlyExpenseScreen(
    allExpenses: List<ExpenseEntity>,
    selectedYear: Int,
    onYearChanged: (Int) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onExportYearlyExpensePdf: (Int, List<ExpenseEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val yearExpenses = remember(allExpenses, selectedYear) { allExpenses.filter { it.year == selectedYear } }
    val yearTotal = remember(yearExpenses) { yearExpenses.sumOf { it.amountMinor } }
    val categoryTotals = remember(yearExpenses) {
        yearExpenses.groupBy { it.category }.map { (cat, list) ->
            CategoryTotalItem(cat, list.sumOf { it.amountMinor }, list.size)
        }.sortedByDescending { it.totalMinor }
    }
    val monthlyTotals = remember(yearExpenses, selectedYear) {
        (1..12).map { m ->
            val ym = String.format(Locale.US, "%04d-%02d", selectedYear, m)
            Triple(m, yearExpenses.filter { it.yearMonth == ym }.sumOf { it.amountMinor }, yearExpenses.count { it.yearMonth == ym })
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("yearly_expense_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(color = Navy900, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = { onYearChanged(selectedYear - 1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = s.prevYear, tint = Color.White) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(DateUtils.formatNumber(selectedYear, s.language), color = Color.White, fontFamily = PlusJakartaFontFamily, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text("${DateUtils.formatMoney(yearTotal, s.language, true)} • ${DateUtils.formatNumber(yearExpenses.size, s.language)} ${s.expensesUnit}", color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { onYearChanged(selectedYear + 1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = s.nextYear, tint = Color.White) }
                    }
                    OutlinedButton(
                        onClick = { onExportYearlyExpensePdf(selectedYear, yearExpenses) },
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.expensePdfBtn, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (categoryTotals.isNotEmpty()) {
            item { CategoryBreakdownCard(title = s.categoryBreakdownTitle, items = categoryTotals) }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                monthlyTotals.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (m, amt, cnt) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(DateUtils.formatMonthNameOnly(m, s.language), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Navy900)
                                    Text(DateUtils.formatMoney(amt, s.language, true), fontFamily = PlusJakartaFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = if (amt > 0L) StatusOverdue else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${DateUtils.formatNumber(cnt, s.language)} ${s.expensesUnit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (yearExpenses.isEmpty()) {
            item { EmptyStateView(icon = Icons.Rounded.MoneyOff, title = s.emptyTitle, body = s.emptyBody) }
        } else {
            items(yearExpenses, key = { it.id }) { exp ->
                ExpenseRecordCard(expense = exp, onEdit = { onEditExpense(exp) }, onDelete = { onDeleteExpense(exp) })
            }
        }
    }
}

@Composable
fun IncomeExpenseSummaryScreen(
    allBills: List<BillRecordEntity>,
    allExpenses: List<ExpenseEntity>,
    onSaveSummaryPdf: (label: String, bills: List<BillRecordEntity>, expenses: List<ExpenseEntity>) -> Unit,
    onShareSummaryPdf: (label: String, bills: List<BillRecordEntity>, expenses: List<ExpenseEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var mode by remember { mutableIntStateOf(1) } // 0=Today, 1=Month, 2=Year, 3=All
    val today = DateUtils.todayEpochDay()
    val currentYm = DateUtils.currentYearMonth()
    val currentYear = DateUtils.currentYear()

    val (label, periodBills, periodExpenses) = remember(mode, allBills, allExpenses) {
        when (mode) {
            0 -> Triple(
                DateUtils.formatDate(today, s.language),
                allBills.filter { it.collectionDateEpochDay == today },
                allExpenses.filter { it.expenseDateEpochDay == today }
            )
            1 -> Triple(
                DateUtils.formatMonthLabel(currentYm, s.language),
                allBills.filter { it.yearMonth == currentYm },
                allExpenses.filter { it.yearMonth == currentYm }
            )
            2 -> Triple(
                DateUtils.formatNumber(currentYear, s.language),
                allBills.filter { it.year == currentYear },
                allExpenses.filter { it.year == currentYear }
            )
            else -> Triple(s.periodAll, allBills, allExpenses)
        }
    }

    val totalIncome = periodBills.sumOf { it.amountMinor }
    val totalExpense = periodExpenses.sumOf { it.amountMinor }
    val netBalance = totalIncome - totalExpense
    val handedOver = periodBills.filter { it.isHandedOver }.sumOf { it.amountMinor }
    val pendingHandover = totalIncome - handedOver
    val categoryTotals = remember(periodExpenses) {
        periodExpenses.groupBy { it.category }.map { (cat, list) ->
            CategoryTotalItem(cat, list.sumOf { it.amountMinor }, list.size)
        }.sortedByDescending { it.totalMinor }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("income_expense_summary_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(s.periodToday, s.periodMonth, s.periodYear, s.periodAll).forEachIndexed { idx, title ->
                FilterChip(selected = mode == idx, onClick = { mode = idx }, label = { Text(title, maxLines = 1) }, modifier = Modifier.weight(1f))
            }
        }

        // Main Income - Expense = Remaining Card
        Surface(color = Navy900, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(label, color = SkyAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                SummaryLine(s.dashTotalIncome, DateUtils.formatMoney(totalIncome, s.language, true), Color(0xFF34D399))
                SummaryLine(s.dashTotalExpense, "-${DateUtils.formatMoney(totalExpense, s.language, true)}", Color(0xFFFCA5A5))
                HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.dashNetBalance, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = DateUtils.formatMoney(netBalance, s.language, true),
                        color = SkyAccent,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(s.summaryFormulaHint, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
            }
        }

        // Separate Non-Double-Counted Office Handover Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.handoverTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Navy900)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.handedAmountLabel, style = MaterialTheme.typography.bodySmall)
                    Text(DateUtils.formatMoney(handedOver, s.language, true), color = StatusPaid, fontFamily = PlusJakartaFontFamily, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.pendingAmountLabel, style = MaterialTheme.typography.bodySmall)
                    Text(DateUtils.formatMoney(pendingHandover, s.language, true), color = StatusPartial, fontFamily = PlusJakartaFontFamily, fontWeight = FontWeight.Bold)
                }
                Text(s.handoverInfoNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (categoryTotals.isNotEmpty()) {
            CategoryBreakdownCard(title = s.categoryBreakdownTitle, items = categoryTotals)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onSaveSummaryPdf(label, periodBills, periodExpenses) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.savePdfBtn, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onShareSummaryPdf(label, periodBills, periodExpenses) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
        Text(value, color = valueColor, fontFamily = PlusJakartaFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CategoryBreakdownCard(title: String, items: List<CategoryTotalItem>) {
    val s = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Navy900)
            items.forEachIndexed { idx, cat ->
                if (idx > 0) HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cat.category, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${DateUtils.formatNumber(cat.count, s.language)} ${s.expensesUnit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = DateUtils.formatMoney(cat.totalMinor, s.language, true),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = StatusOverdue
                    )
                }
            }
        }
    }
}
