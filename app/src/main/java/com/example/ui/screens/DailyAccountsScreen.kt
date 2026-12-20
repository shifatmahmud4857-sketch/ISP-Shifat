package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailySummary
import com.example.data.DateUtils
import com.example.data.ExpenseEntity
import com.example.data.PaymentEntity
import com.example.data.PaymentMethod
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MethodChipRow
import com.example.ui.components.paymentMethodColor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MethodBank
import com.example.ui.theme.MethodBkash
import com.example.ui.theme.MethodCash
import com.example.ui.theme.MethodNagad
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid

@Composable
fun DailyAccountsScreen(
    dailySummary: DailySummary,
    onDateChange: (Long) -> Unit,
    onAddExpenseClick: () -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val today = DateUtils.todayEpochDay()
    val isToday = dailySummary.epochDay == today
    var selectedTab by remember { mutableIntStateOf(0) }
    var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showDatePickerModal by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title & Date Navigator
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.dailyTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isToday) {
                            TextButton(onClick = { onDateChange(today) }) {
                                Text(s.todayLabel, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onDateChange(dailySummary.epochDay - 1) },
                                modifier = Modifier.testTag("daily_prev_day_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                            }
                            TextButton(
                                onClick = { showDatePickerModal = true },
                                modifier = Modifier.testTag("daily_pick_date_btn")
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = DateUtils.formatDate(dailySummary.epochDay, s.language) + if (isToday) " (${s.todayLabel})" else "",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { onDateChange(dailySummary.epochDay + 1) },
                                modifier = Modifier.testTag("daily_next_day_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                            }
                        }
                    }
                }
            }

            // Hero Daily Financial Summary
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Navy900, Navy700)))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DailyHeroFigure(s.dailyCollection, DateUtils.formatCurrency(dailySummary.totalCollection, s.language), Color(0xFF34D399), Modifier.weight(1f))
                            DailyHeroFigure(s.dailyExpense, DateUtils.formatCurrency(dailySummary.totalExpense, s.language), Color(0xFFFCA5A5), Modifier.weight(1f))
                            DailyHeroFigure(s.netBalance, DateUtils.formatCurrency(dailySummary.netBalance, s.language), SkyAccent, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${s.paidCountLabel}: ${dailySummary.paidCustomerCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${s.unpaidCountLabel}: ${dailySummary.unpaidCustomerCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Payment Method Breakdown (Cash, bKash, Nagad, Bank)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.methodBreakdown,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MethodTotalCard(s.methodCash, dailySummary.cashTotal, MethodCash, Modifier.weight(1f))
                        MethodTotalCard(s.methodBkash, dailySummary.bkashTotal, MethodBkash, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MethodTotalCard(s.methodNagad, dailySummary.nagadTotal, MethodNagad, Modifier.weight(1f))
                        MethodTotalCard(s.methodBank, dailySummary.bankTotal, MethodBank, Modifier.weight(1f))
                    }
                }
            }

            // Tabs: Payments / Expenses
            item {
                SecondaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("${s.dailyPaymentsTab} (${dailySummary.payments.size})", maxLines = 1) },
                        modifier = Modifier.testTag("daily_tab_payments")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("${s.dailyExpensesTab} (${dailySummary.expenses.size})", maxLines = 1) },
                        modifier = Modifier.testTag("daily_tab_expenses")
                    )
                }
            }

            if (selectedTab == 0) {
                if (dailySummary.payments.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Payments,
                            title = s.noDailyPayments,
                            body = DateUtils.formatDate(dailySummary.epochDay, s.language)
                        )
                    }
                } else {
                    items(dailySummary.payments, key = { it.id }) { pay ->
                        val method = PaymentMethod.fromKey(pay.method)
                        val accent = paymentMethodColor(method)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${pay.customerName} (${pay.customerCode})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(color = accent.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = s.paymentMethodLabel(method),
                                                color = accent,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (pay.reference.isNotBlank()) {
                                            Text(pay.reference, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = DateUtils.formatCurrency(pay.amount, s.language),
                                        fontFamily = PlusJakartaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusPaid
                                    )
                                    IconButton(onClick = { paymentToDelete = pay }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = s.delete, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (dailySummary.expenses.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.ReceiptLong,
                            title = s.noDailyExpenses,
                            body = DateUtils.formatDate(dailySummary.epochDay, s.language),
                            actionLabel = s.addExpense,
                            onAction = onAddExpenseClick
                        )
                    }
                } else {
                    items(dailySummary.expenses, key = { it.id }) { exp ->
                        val method = PaymentMethod.fromKey(exp.method)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = exp.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${exp.category} • ${s.paymentMethodLabel(method)}" + if (exp.note.isNotBlank()) " • ${exp.note}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "-${DateUtils.formatCurrency(exp.amount, s.language)}",
                                        fontFamily = PlusJakartaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusOverdue
                                    )
                                    IconButton(onClick = { expenseToDelete = exp }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = s.delete, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddExpenseClick,
            containerColor = RoyalBlue,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_expense_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = s.addExpense)
        }
    }

    if (showDatePickerModal) {
        AlertDialog(
            onDismissRequest = { showDatePickerModal = false },
            title = { Text(s.pickDate) },
            text = {
                DateSelectorField(
                    label = s.pickDate,
                    selectedEpochDay = dailySummary.epochDay,
                    onDateSelected = {
                        onDateChange(it)
                        showDatePickerModal = false
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showDatePickerModal = false }) { Text(s.close) }
            }
        )
    }

    paymentToDelete?.let { pay ->
        ConfirmActionDialog(
            title = s.delete,
            message = s.deletePaymentConfirm,
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = {
                onDeletePayment(pay)
                paymentToDelete = null
            },
            onDismiss = { paymentToDelete = null }
        )
    }

    expenseToDelete?.let { exp ->
        ConfirmActionDialog(
            title = s.delete,
            message = s.deleteExpenseConfirm,
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = {
                onDeleteExpense(exp)
                expenseToDelete = null
            },
            onDismiss = { expenseToDelete = null }
        )
    }
}

@Composable
private fun DailyHeroFigure(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MethodTotalCard(
    label: String,
    amount: Double,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent)
                )
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = DateUtils.formatCurrency(amount, s.language),
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AddExpenseDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: String, amount: Double, epochDay: Long, method: PaymentMethod, note: String) -> Unit
) {
    val s = LocalAppStrings.current
    val categories = listOf("Bandwidth", "Fiber/Cable", "Electricity", "Salary", "Router/Gear", "Other")
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.first()) }
    var amountText by remember { mutableStateOf("") }
    var epochDay by remember { mutableStateOf(initialEpochDay) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addExpense, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorText = null
                    },
                    label = { Text(s.expenseTitle) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text(s.amountReceived) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = errorText != null,
                    supportingText = errorText?.let { m -> { Text(m) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                MethodChipRow(selected = method, onSelect = { method = it })
                DateSelectorField(
                    label = s.pickDate,
                    selectedEpochDay = epochDay,
                    onDateSelected = { epochDay = it }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("${s.notes} (${s.optional})") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (title.isBlank() || amt == null || amt <= 0.0) {
                        errorText = s.requiredField
                    } else {
                        onConfirm(title.trim(), category, amt, epochDay, method, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                modifier = Modifier.testTag("expense_save_btn")
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
