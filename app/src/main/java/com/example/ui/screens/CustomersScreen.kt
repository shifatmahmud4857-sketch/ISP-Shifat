package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ConnectionStatus
import com.example.data.CustomerBillingSummary
import com.example.data.CustomerEntity
import com.example.data.DateUtils
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.ConnectionStatusDotBadge
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateView
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.viewmodel.CustomerFilter

@Composable
fun CustomersScreen(
    customers: List<CustomerBillingSummary>,
    totalCount: Int,
    searchQuery: String,
    activeFilter: CustomerFilter,
    onSearchChange: (String) -> Unit,
    onFilterChange: (CustomerFilter) -> Unit,
    onAddCustomerClick: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onCollectBill: (CustomerBillingSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header & Search Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.customersTitle} ($totalCount)",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${customers.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(s.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = s.search) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        CustomerFilter.ALL to s.filterAll,
                        CustomerFilter.OVERDUE to s.filterOverdue,
                        CustomerFilter.UNPAID to s.filterUnpaid,
                        CustomerFilter.PARTIAL to s.filterPartial,
                        CustomerFilter.PAID to s.filterPaid,
                        CustomerFilter.DISABLED to s.filterDisabled
                    )
                    filters.forEach { (filter, label) ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (customers.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Group,
                    title = s.emptyCustomersTitle,
                    body = s.emptyCustomersBody,
                    actionLabel = s.addCustomer,
                    onAction = onAddCustomerClick,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(customers, key = { it.customer.id }) { summary ->
                        CustomerListCard(
                            summary = summary,
                            onClick = { onOpenProfile(summary.customer.id) },
                            onCollect = { onCollectBill(summary) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddCustomerClick,
            containerColor = RoyalBlue,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_customer_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = s.addCustomer)
        }
    }
}

@Composable
private fun CustomerListCard(
    summary: CustomerBillingSummary,
    onClick: () -> Unit,
    onCollect: () -> Unit
) {
    val s = LocalAppStrings.current
    val c = summary.customer
    val initials = c.name.trim().split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "C" }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("customer_card_${c.customerCode}"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (summary.isActive) Navy900 else StatusOverdue.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = c.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        ConnectionStatusDotBadge(isActive = summary.isActive)
                    }
                    Text(
                        text = "${c.customerCode} • ${c.mobile} • ${c.packageName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BillStatusBadge(status = summary.status)
                    Column {
                        Text(
                            text = if (summary.remainingDue > 0.0) {
                                "${s.remainingDue}: ${DateUtils.formatCurrency(summary.remainingDue, s.language)}"
                            } else {
                                "${s.monthlyBill}: ${DateUtils.formatCurrency(c.monthlyBill, s.language)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.remainingDue > 0.0) StatusOverdue else StatusPaid
                        )
                        Text(
                            text = "${s.lineClosingDate}: ${DateUtils.formatShortDate(summary.closingDateEpochDay, s.language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (summary.remainingDue > 0.0) {
                    Button(
                        onClick = onCollect,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusPaid, contentColor = Color.White),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(s.collectBill, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditCustomerDialog(
    existingCustomer: CustomerEntity?,
    defaultDueDay: Int,
    defaultGraceDays: Int,
    suggestedCode: String,
    onDismiss: () -> Unit,
    onSave: (
        customerCode: String,
        name: String,
        mobile: String,
        address: String,
        monthlyBill: Double,
        previousDue: Double,
        connectionDateEpochDay: Long,
        dueDay: Int,
        graceDays: Int,
        packageName: String,
        connectionStatus: ConnectionStatus,
        pppoeUser: String,
        notes: String
    ) -> Unit
) {
    val s = LocalAppStrings.current
    var customerCode by remember(existingCustomer, suggestedCode) {
        mutableStateOf(existingCustomer?.customerCode ?: suggestedCode)
    }
    var name by remember(existingCustomer) { mutableStateOf(existingCustomer?.name ?: "") }
    var mobile by remember(existingCustomer) { mutableStateOf(existingCustomer?.mobile ?: "") }
    var address by remember(existingCustomer) { mutableStateOf(existingCustomer?.address ?: "") }
    var monthlyBillText by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.let { DateUtils.parseCurrencyPlain(it.monthlyBill) } ?: "")
    }
    var previousDueText by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.let { DateUtils.parseCurrencyPlain(it.previousDue) } ?: "0")
    }
    var connectionDate by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.connectionDateEpochDay ?: DateUtils.todayEpochDay())
    }
    var dueDayText by remember(existingCustomer) {
        mutableStateOf((existingCustomer?.dueDayOfMonth ?: defaultDueDay).toString())
    }
    var graceDaysText by remember(existingCustomer) {
        mutableStateOf((existingCustomer?.autoCloseGraceDays ?: defaultGraceDays).toString())
    }
    var packageName by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.packageName ?: "10 Mbps")
    }
    var isActive by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.connectionStatus != ConnectionStatus.DISABLED.key)
    }
    var pppoeUser by remember(existingCustomer) { mutableStateOf(existingCustomer?.pppoeUser ?: "") }
    var notes by remember(existingCustomer) { mutableStateOf(existingCustomer?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val presets = listOf("5 Mbps", "10 Mbps", "15 Mbps", "20 Mbps", "30 Mbps", "50 Mbps")

    LaunchedEffect(suggestedCode) {
        if (existingCustomer == null && customerCode.isBlank()) {
            customerCode = suggestedCode
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Navy900)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existingCustomer == null) s.newCustomer else s.editCustomer,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = s.close, tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            color = StatusOverdue,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerCode,
                            onValueChange = { customerCode = it },
                            label = { Text(s.customerId) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_customer_code")
                        )
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it },
                            label = { Text(s.mobileNumber) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("input_customer_mobile")
                        )
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(s.customerName) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_customer_name")
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(s.addressArea) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_customer_address")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = monthlyBillText,
                            onValueChange = { monthlyBillText = it },
                            label = { Text(s.monthlyBill) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_monthly_bill")
                        )
                        OutlinedTextField(
                            value = previousDueText,
                            onValueChange = { previousDueText = it },
                            label = { Text(s.previousDue) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_previous_due")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = packageName,
                            onValueChange = { packageName = it },
                            label = { Text(s.internetPackage) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_package_name")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presets.forEach { preset ->
                                FilterChip(
                                    selected = packageName.equals(preset, ignoreCase = true),
                                    onClick = { packageName = preset },
                                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    DateSelectorField(
                        label = s.connectionDate,
                        selectedEpochDay = connectionDate,
                        onDateSelected = { connectionDate = it }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dueDayText,
                            onValueChange = { dueDayText = it.filter(Char::isDigit).take(2) },
                            label = { Text(s.dueDayOfMonth) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = graceDaysText,
                            onValueChange = { graceDaysText = it.filter(Char::isDigit).take(2) },
                            label = { Text(s.graceDaysLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(s.connectionStatus, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (isActive) s.statusActive else s.statusDisabled,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) StatusPaid else StatusOverdue
                            )
                        }
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                    }

                    OutlinedTextField(
                        value = pppoeUser,
                        onValueChange = { pppoeUser = it },
                        label = { Text("${s.pppoeUsername} (${s.optional})") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("${s.notes} (${s.optional})") },
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Actions footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.cancel)
                    }
                    Button(
                        onClick = {
                            val billVal = monthlyBillText.toDoubleOrNull()
                            val prevVal = previousDueText.toDoubleOrNull() ?: 0.0
                            val dueDayVal = dueDayText.toIntOrNull()?.coerceIn(1, 28) ?: defaultDueDay
                            val graceVal = graceDaysText.toIntOrNull()?.coerceIn(0, 15) ?: defaultGraceDays
                            when {
                                customerCode.isBlank() || name.isBlank() || mobile.isBlank() -> {
                                    validationError = s.requiredField
                                }
                                billVal == null || billVal <= 0.0 -> {
                                    validationError = s.monthlyBill
                                }
                                else -> {
                                    validationError = null
                                    onSave(
                                        customerCode.trim(),
                                        name.trim(),
                                        mobile.trim(),
                                        address.trim(),
                                        billVal,
                                        prevVal.coerceAtLeast(0.0),
                                        connectionDate,
                                        dueDayVal,
                                        graceVal,
                                        packageName.trim().ifBlank { "Standard" },
                                        if (isActive) ConnectionStatus.ACTIVE else ConnectionStatus.DISABLED,
                                        pppoeUser.trim(),
                                        notes.trim()
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("save_customer_btn")
                    ) {
                        Text(s.save, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
