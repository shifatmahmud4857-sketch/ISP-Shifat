package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BillConstants
import com.example.data.DateUtils
import com.example.data.ExpenseEntity
import com.example.ui.components.DateSelectorField
import com.example.ui.components.ExpenseRecordCard
import com.example.ui.components.TimeSelectorField
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid

@Composable
fun ExpensesScreen(
    allExpenses: List<ExpenseEntity>,
    onSaveExpense: (
        category: String,
        description: String,
        amountMinor: Long,
        epochDay: Long,
        timeMillis: Long,
        note: String,
        onDone: () -> Unit
    ) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var resetCounter by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("expenses_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(color = Navy900, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(StatusOverdue.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MoneyOff, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.addExpenseTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            text = "${DateUtils.formatNumber(allExpenses.size, s.language)} ${s.expensesUnit} • ${DateUtils.formatMoney(allExpenses.sumOf { it.amountMinor }, s.language, true)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                ExpenseFormContent(
                    resetKey = resetCounter,
                    existingExpense = null,
                    submitButtonLabel = s.saveExpenseBtn,
                    onSubmit = { cat, desc, amtMinor, epochDay, timeMillis, note ->
                        onSaveExpense(cat, desc, amtMinor, epochDay, timeMillis, note) { resetCounter++ }
                    },
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        if (allExpenses.isNotEmpty()) {
            item {
                Text(
                    text = s.dashRecentExpensesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(allExpenses.take(30), key = { it.id }) { exp ->
                ExpenseRecordCard(
                    expense = exp,
                    onEdit = { onEditExpense(exp) },
                    onDelete = { onDeleteExpense(exp) }
                )
            }
        }
    }
}

@Composable
fun EditExpenseDialog(
    existingExpense: ExpenseEntity,
    onSaveEdit: (
        category: String,
        description: String,
        amountMinor: Long,
        epochDay: Long,
        timeMillis: Long,
        note: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.editExpenseTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = s.close) }
                }
                HorizontalDivider()
                ExpenseFormContent(
                    resetKey = existingExpense.id.toInt(),
                    existingExpense = existingExpense,
                    submitButtonLabel = s.updateExpenseBtn,
                    onSubmit = onSaveEdit,
                    showCancelButton = true,
                    onCancel = onDismiss,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseFormContent(
    resetKey: Int,
    existingExpense: ExpenseEntity?,
    submitButtonLabel: String,
    onSubmit: (
        category: String,
        description: String,
        amountMinor: Long,
        epochDay: Long,
        timeMillis: Long,
        note: String
    ) -> Unit,
    modifier: Modifier = Modifier,
    showCancelButton: Boolean = false,
    onCancel: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val isPreset = existingExpense == null || BillConstants.EXPENSE_CATEGORIES.contains(existingExpense.category)

    var useCustomCategory by remember(resetKey, existingExpense) { mutableStateOf(!isPreset) }
    var selectedCategory by remember(resetKey, existingExpense) {
        mutableStateOf(
            if (existingExpense != null && isPreset) existingExpense.category else BillConstants.EXPENSE_CATEGORIES.first()
        )
    }
    var customCategory by remember(resetKey, existingExpense) {
        mutableStateOf(if (existingExpense != null && !isPreset) existingExpense.category else "")
    }
    var catExpanded by remember { mutableStateOf(false) }

    var description by remember(resetKey, existingExpense) { mutableStateOf(existingExpense?.description ?: "") }
    var amountText by remember(resetKey, existingExpense) {
        mutableStateOf(existingExpense?.let { DateUtils.formatMinorPlain(it.amountMinor) } ?: "")
    }
    var selectedEpochDay by remember(resetKey, existingExpense) {
        mutableLongStateOf(existingExpense?.expenseDateEpochDay ?: DateUtils.todayEpochDay())
    }
    val initialHm = remember(resetKey, existingExpense) {
        DateUtils.extractHourMinute(existingExpense?.createdAtMillis ?: System.currentTimeMillis())
    }
    var selectedHour by remember(resetKey, existingExpense) { mutableIntStateOf(initialHm.first) }
    var selectedMinute by remember(resetKey, existingExpense) { mutableIntStateOf(initialHm.second) }
    var note by remember(resetKey, existingExpense) { mutableStateOf(existingExpense?.note ?: "") }
    var errorMsg by remember(resetKey, existingExpense) { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Category Dropdown + Custom Category
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("1. ${s.expenseCategoryLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            ExposedDropdownMenuBox(
                expanded = catExpanded,
                onExpandedChange = { catExpanded = !catExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = if (useCustomCategory) s.customCategoryOption else selectedCategory,
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = { Icon(Icons.Rounded.Category, contentDescription = null, tint = StatusOverdue) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("expense_category_dropdown")
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    BillConstants.EXPENSE_CATEGORIES.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat, fontWeight = if (!useCustomCategory && selectedCategory == cat) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { useCustomCategory = false; selectedCategory = cat; catExpanded = false },
                            trailingIcon = if (!useCustomCategory && selectedCategory == cat) {
                                { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusPaid, modifier = Modifier.size(18.dp)) }
                            } else null
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(s.customCategoryOption, fontWeight = FontWeight.Bold, color = RoyalBlue) },
                        onClick = { useCustomCategory = true; catExpanded = false }
                    )
                }
            }
            if (useCustomCategory) {
                OutlinedTextField(
                    value = customCategory,
                    onValueChange = { customCategory = it; errorMsg = null },
                    label = { Text(s.customCategoryLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. Description
        OutlinedTextField(
            value = description,
            onValueChange = { description = it; errorMsg = null },
            label = { Text("2. ${s.expenseDescLabel}") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_desc_input")
        )

        // 3. Amount
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it; errorMsg = null },
            label = { Text("3. ${s.expenseAmountLabel}") },
            prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_amount_input")
        )

        // 4. Date & 5. Time
        DateSelectorField(label = "4. ${s.expenseDateLabel}", selectedEpochDay = selectedEpochDay, onDateSelected = { selectedEpochDay = it })
        TimeSelectorField(label = "5. ${s.expenseTimeLabel}", hour24 = selectedHour, minute = selectedMinute, onTimeSelected = { h, m -> selectedHour = h; selectedMinute = m })

        // 6. Optional Note
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("6. ${s.expenseNoteLabel}") },
            singleLine = false,
            maxLines = 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (errorMsg != null) {
            Text(errorMsg.orEmpty(), color = StatusOverdue, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showCancelButton) {
                TextButton(onClick = onCancel, modifier = Modifier.height(52.dp).weight(0.4f)) { Text(s.cancel) }
            }
            Button(
                onClick = {
                    val finalCat = if (useCustomCategory) customCategory.trim() else selectedCategory
                    if (finalCat.isBlank()) {
                        errorMsg = s.requiredField
                        return@Button
                    }
                    val amountMinor = DateUtils.parseAmountToMinor(amountText)
                    if (amountMinor == null || amountMinor <= 0L) {
                        errorMsg = s.invalidAmount
                        return@Button
                    }
                    val millis = DateUtils.combineDateAndTimeMillis(selectedEpochDay, selectedHour, selectedMinute)
                    onSubmit(finalCat, description.trim(), amountMinor, selectedEpochDay, millis, note.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = StatusOverdue, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(if (showCancelButton) 0.6f else 1f)
                    .height(52.dp)
                    .testTag("save_expense_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(submitButtonLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
