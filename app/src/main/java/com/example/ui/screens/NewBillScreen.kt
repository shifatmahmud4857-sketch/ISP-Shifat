package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillConstants
import com.example.data.BillRecordEntity
import com.example.data.DateUtils
import com.example.ui.components.DateSelectorField
import com.example.ui.components.TimeSelectorField
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPartial
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NewBillScreen(
    initialDateEpochDay: Long = DateUtils.todayEpochDay(),
    onLookupCustomer: suspend (String) -> BillRecordEntity?,
    onCheckDuplicate: suspend (String, Long) -> Boolean,
    onSaveBill: (
        rawCustomerId: String,
        customerName: String,
        address: String,
        previousAmountMinor: Long,
        amountMinor: Long,
        previousPaymentPaid: Boolean,
        epochDay: Long,
        collectionTimeMillis: Long,
        isDuplicate: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var resetCounter by remember { mutableIntStateOf(0) }
    var pendingDuplicateSubmit by remember { mutableStateOf<PendingBillSubmission?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Navy900,
            shape = RoundedCornerShape(18.dp)
        ) {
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
                        .background(SkyAccent.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = s.newBillTitle,
                        tint = SkyAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.newBillTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "DI- Prefix • 9 Areas • Auto Reminder",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            BillFormContent(
                resetKey = resetCounter,
                existingBill = null,
                initialDateEpochDay = initialDateEpochDay,
                submitButtonLabel = s.saveBillBtn,
                onLookupCustomer = onLookupCustomer,
                onSubmit = { rawId, name, address, prevMinor, currMinor, prevPaid, epochDay, timeMillis, _ ->
                    scope.launch {
                        val isDup = onCheckDuplicate(rawId, epochDay)
                        if (isDup) {
                            pendingDuplicateSubmit = PendingBillSubmission(
                                rawCustomerId = rawId,
                                customerName = name,
                                address = address,
                                previousAmountMinor = prevMinor,
                                amountMinor = currMinor,
                                previousPaymentPaid = prevPaid,
                                epochDay = epochDay,
                                collectionTimeMillis = timeMillis
                            )
                        } else {
                            onSaveBill(
                                rawId, name, address, prevMinor, currMinor, prevPaid, epochDay, timeMillis, false
                            ) { resetCounter++ }
                        }
                    }
                },
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    pendingDuplicateSubmit?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingDuplicateSubmit = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = s.duplicateAlertTitle,
                    tint = StatusPartial,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(text = s.duplicateAlertTitle, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = s.duplicateAlertMessage, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        color = StatusPartial.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${BillConstants.normalizeCustomerId(pending.rawCustomerId)} • ${pending.customerName}\n${DateUtils.formatMonthLabel(DateUtils.epochDayToYearMonth(pending.epochDay), s.language)} • ${DateUtils.formatMoney(pending.amountMinor, s.language, true)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDuplicateSubmit = null
                        onSaveBill(
                            pending.rawCustomerId,
                            pending.customerName,
                            pending.address,
                            pending.previousAmountMinor,
                            pending.amountMinor,
                            pending.previousPaymentPaid,
                            pending.epochDay,
                            pending.collectionTimeMillis,
                            true
                        ) { resetCounter++ }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                    modifier = Modifier.testTag("duplicate_continue_btn")
                ) {
                    Text(s.continueAction, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDuplicateSubmit = null },
                    modifier = Modifier.testTag("duplicate_cancel_btn")
                ) { Text(s.cancel) }
            }
        )
    }
}

private data class PendingBillSubmission(
    val rawCustomerId: String,
    val customerName: String,
    val address: String,
    val previousAmountMinor: Long,
    val amountMinor: Long,
    val previousPaymentPaid: Boolean,
    val epochDay: Long,
    val collectionTimeMillis: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillFormContent(
    resetKey: Int,
    existingBill: BillRecordEntity?,
    initialDateEpochDay: Long,
    submitButtonLabel: String,
    onLookupCustomer: suspend (String) -> BillRecordEntity?,
    onSubmit: (
        rawCustomerId: String,
        customerName: String,
        address: String,
        previousAmountMinor: Long,
        amountMinor: Long,
        previousPaymentPaid: Boolean,
        epochDay: Long,
        collectionTimeMillis: Long,
        isHandedOver: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier,
    showCancelButton: Boolean = false,
    onCancel: () -> Unit = {}
) {
    val s = LocalAppStrings.current

    var idSuffix by remember(resetKey, existingBill) {
        mutableStateOf(
            if (existingBill != null) BillConstants.extractCustomerSuffix(existingBill.customerId) else ""
        )
    }
    var customerName by remember(resetKey, existingBill) {
        mutableStateOf(existingBill?.customerName ?: "")
    }
    var selectedAddress by remember(resetKey, existingBill) {
        mutableStateOf(existingBill?.address ?: BillConstants.FIXED_ADDRESSES.first())
    }
    var addressExpanded by remember { mutableStateOf(false) }

    var previousAmountText by remember(resetKey, existingBill) {
        mutableStateOf(
            if (existingBill != null && existingBill.previousAmountMinor > 0L) {
                DateUtils.formatMinorPlain(existingBill.previousAmountMinor)
            } else {
                ""
            }
        )
    }

    val initialFixed = remember(resetKey, existingBill) {
        if (existingBill != null) {
            val whole = existingBill.amountMinor / 100
            val frac = existingBill.amountMinor % 100
            if (frac == 0L && BillConstants.FIXED_AMOUNTS.contains(whole.toInt())) whole.toInt() else null
        } else {
            BillConstants.FIXED_AMOUNTS.first()
        }
    }

    var isCustomAmount by remember(resetKey, existingBill) {
        mutableStateOf(existingBill != null && initialFixed == null)
    }
    var selectedFixedAmount by remember(resetKey, existingBill) {
        mutableIntStateOf(initialFixed ?: BillConstants.FIXED_AMOUNTS.first())
    }
    var customAmountText by remember(resetKey, existingBill) {
        mutableStateOf(
            if (existingBill != null && initialFixed == null) DateUtils.formatMinorPlain(existingBill.amountMinor) else ""
        )
    }
    var amountExpanded by remember { mutableStateOf(false) }

    var previousPaymentPaid by remember(resetKey, existingBill) {
        mutableStateOf(existingBill?.previousPaymentPaid ?: true)
    }

    var selectedEpochDay by remember(resetKey, existingBill, initialDateEpochDay) {
        mutableLongStateOf(existingBill?.collectionDateEpochDay ?: initialDateEpochDay)
    }

    val initialHm = remember(resetKey, existingBill) {
        DateUtils.extractHourMinute(existingBill?.createdAtMillis ?: System.currentTimeMillis())
    }
    var selectedHour by remember(resetKey, existingBill) { mutableIntStateOf(initialHm.first) }
    var selectedMinute by remember(resetKey, existingBill) { mutableIntStateOf(initialHm.second) }

    var isHandedOver by remember(resetKey, existingBill) {
        mutableStateOf(existingBill?.isHandedOver ?: false)
    }

    var autoFilledFromId by remember(resetKey, existingBill) { mutableStateOf<String?>(null) }
    var errorMessage by remember(resetKey, existingBill) { mutableStateOf<String?>(null) }

    // Auto-fill Customer Name, Address & Previous Bill Amount when existing DI- ID is entered
    LaunchedEffect(idSuffix, existingBill) {
        if (existingBill != null) return@LaunchedEffect
        val cleaned = idSuffix.trim()
        if (cleaned.isEmpty()) {
            autoFilledFromId = null
            return@LaunchedEffect
        }
        delay(220)
        val normalized = BillConstants.normalizeCustomerId(cleaned)
        val found = onLookupCustomer(normalized)
        if (found != null) {
            customerName = found.customerName
            if (found.address.isNotBlank()) selectedAddress = found.address
            previousAmountText = DateUtils.formatMinorPlain(found.amountMinor)
            autoFilledFromId = found.customerId
        } else {
            autoFilledFromId = null
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // 1. Customer ID (locked DI- prefix)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "1. ${s.customerIdLabel}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Navy900,
                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                    modifier = Modifier.height(56.dp)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = BillConstants.CUSTOMER_ID_PREFIX,
                            color = SkyAccent,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                }
                OutlinedTextField(
                    value = idSuffix,
                    onValueChange = { raw ->
                        val normalized = raw
                            .replace(BillConstants.CUSTOMER_ID_PREFIX, "", ignoreCase = true)
                            .filter { it.isDigit() || it.isLetter() }
                            .take(12)
                        idSuffix = normalized
                        errorMessage = null
                    },
                    placeholder = { Text(s.customerIdPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        capitalization = KeyboardCapitalization.Characters
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer_id_input")
                )
            }
            if (autoFilledFromId != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StatusPaid, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${s.autoFilledHint} ($autoFilledFromId)",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusPaid,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 2. Customer Name
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "2. ${s.customerNameLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it; errorMessage = null },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalBlue) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_name_input")
            )
        }

        // 3. Customer Address Dropdown (9 fixed Bengali addresses)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "3. ${s.addressLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            ExposedDropdownMenuBox(
                expanded = addressExpanded,
                onExpandedChange = { addressExpanded = !addressExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedAddress,
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = RoyalBlue) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = addressExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("address_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = addressExpanded,
                    onDismissRequest = { addressExpanded = false }
                ) {
                    BillConstants.FIXED_ADDRESSES.forEachIndexed { idx, addr ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${DateUtils.formatNumber(idx + 1, s.language)}. $addr",
                                    fontWeight = if (addr == selectedAddress) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                selectedAddress = addr
                                addressExpanded = false
                            },
                            trailingIcon = if (addr == selectedAddress) {
                                { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusPaid, modifier = Modifier.size(18.dp)) }
                            } else null
                        )
                    }
                }
            }
        }

        // 4. Previous Bill Amount
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "4. ${s.previousBillAmountLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = previousAmountText,
                onValueChange = { previousAmountText = it },
                placeholder = { Text("0") },
                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, tint = Navy900) },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("previous_amount_input")
            )
        }

        // 5. Current Bill Amount Dropdown (500-1500 + Custom Amount)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "5. ${s.currentBillAmountLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            ExposedDropdownMenuBox(
                expanded = amountExpanded,
                onExpandedChange = { amountExpanded = !amountExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = if (isCustomAmount) {
                        s.customAmountOption
                    } else {
                        DateUtils.formatMoney(selectedFixedAmount * 100L, s.language, true)
                    },
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null, tint = StatusPaid) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = amountExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("amount_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = amountExpanded,
                    onDismissRequest = { amountExpanded = false }
                ) {
                    BillConstants.FIXED_AMOUNTS.forEach { amt ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = DateUtils.formatMoney(amt * 100L, s.language, true),
                                    fontWeight = if (!isCustomAmount && selectedFixedAmount == amt) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                isCustomAmount = false
                                selectedFixedAmount = amt
                                amountExpanded = false
                                errorMessage = null
                            },
                            trailingIcon = if (!isCustomAmount && selectedFixedAmount == amt) {
                                { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusPaid, modifier = Modifier.size(18.dp)) }
                            } else null
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(s.customAmountOption, fontWeight = FontWeight.Bold, color = RoyalBlue) },
                        onClick = {
                            isCustomAmount = true
                            amountExpanded = false
                            errorMessage = null
                        }
                    )
                }
            }

            if (isCustomAmount) {
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = { customAmountText = it; errorMessage = null },
                    label = { Text(s.customAmountLabel) },
                    prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_amount_input")
                )
            }
        }

        // 6. Previous Payment Status (হ্যাঁ / না with checkmark)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "6. ${s.previousPaymentStatusLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = previousPaymentPaid,
                    onClick = { previousPaymentPaid = true },
                    label = {
                        Text(s.yesLabel, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                    },
                    leadingIcon = if (previousPaymentPaid) {
                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusPaid, modifier = Modifier.size(18.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StatusPaid.copy(alpha = 0.16f),
                        selectedLabelColor = StatusPaid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("prev_paid_yes")
                )
                FilterChip(
                    selected = !previousPaymentPaid,
                    onClick = { previousPaymentPaid = false },
                    label = {
                        Text(s.noLabel, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                    },
                    leadingIcon = if (!previousPaymentPaid) {
                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusOverdue, modifier = Modifier.size(18.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StatusOverdue.copy(alpha = 0.14f),
                        selectedLabelColor = StatusOverdue
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("prev_paid_no")
                )
            }
        }

        // 7. Bill Collection Date
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "7. ${s.collectionDateLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            DateSelectorField(
                label = s.collectionDateLabel,
                selectedEpochDay = selectedEpochDay,
                onDateSelected = { selectedEpochDay = it }
            )
        }

        // 8. Bill Collection Time
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "8. ${s.collectionTimeLabel}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            TimeSelectorField(
                label = s.collectionTimeLabel,
                hour24 = selectedHour,
                minute = selectedMinute,
                onTimeSelected = { h, m ->
                    selectedHour = h
                    selectedMinute = m
                }
            )
        }

        // Office Handover toggle when editing existing bill
        if (existingBill != null) {
            Surface(
                color = if (isHandedOver) StatusPaid.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.handoverStatusLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = isHandedOver,
                        onCheckedChange = { isHandedOver = it }
                    )
                }
            }
        }

        // Next-month reminder preview chip
        val nextColDay = remember(selectedEpochDay) { DateUtils.nextCollectionEpochDay(selectedEpochDay) }
        val remDay = nextColDay - 1L
        Surface(
            color = RoyalBlue.copy(alpha = 0.08f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${s.nextCollectionLabel}: ${DateUtils.formatDate(nextColDay, s.language)}  •  ${s.reminderOnLabel}: ${DateUtils.formatDate(remDay, s.language)}",
                style = MaterialTheme.typography.labelSmall,
                color = Navy900,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        if (errorMessage != null) {
            Surface(
                color = StatusOverdue.copy(alpha = 0.1f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    color = StatusOverdue,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showCancelButton) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .height(52.dp)
                        .weight(0.4f)
                ) { Text(s.cancel) }
            }
            Button(
                onClick = {
                    val trimmedSuffix = idSuffix.trim()
                    val trimmedName = customerName.trim()
                    if (trimmedSuffix.isEmpty() || trimmedName.isEmpty() || selectedAddress.isBlank()) {
                        errorMessage = s.requiredField
                        return@Button
                    }
                    val prevMinor = DateUtils.parseAmountToMinor(previousAmountText) ?: 0L
                    val amountMinor = if (isCustomAmount) {
                        DateUtils.parseAmountToMinor(customAmountText)
                    } else {
                        selectedFixedAmount * 100L
                    }
                    if (amountMinor == null || amountMinor <= 0L) {
                        errorMessage = s.invalidAmount
                        return@Button
                    }
                    val collectionTimeMillis = DateUtils.combineDateAndTimeMillis(
                        selectedEpochDay,
                        selectedHour,
                        selectedMinute
                    )
                    onSubmit(
                        trimmedSuffix,
                        trimmedName,
                        selectedAddress,
                        prevMinor,
                        amountMinor,
                        previousPaymentPaid,
                        selectedEpochDay,
                        collectionTimeMillis,
                        isHandedOver
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(if (showCancelButton) 0.6f else 1f)
                    .height(52.dp)
                    .testTag("save_bill_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = submitButtonLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
