package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.ConnectionStatus
import com.example.data.CustomerBillingSummary
import com.example.data.DateUtils
import com.example.data.PaymentEntity
import com.example.data.PaymentMethod
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ConnectionStatusDotBadge
import com.example.ui.components.DateSelectorField
import com.example.ui.components.MethodChipRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.paymentMethodColor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPartial

@Composable
fun CustomerProfileScreen(
    summary: CustomerBillingSummary,
    payments: List<PaymentEntity>,
    onBack: () -> Unit,
    onEditCustomer: () -> Unit,
    onDeleteCustomer: () -> Unit,
    onToggleConnection: (ConnectionStatus) -> Unit,
    onCollectBill: () -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val c = summary.customer

    var showDeleteCustomerDialog by remember { mutableStateOf(false) }
    var showToggleLineDialog by remember { mutableStateOf(false) }
    var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dark Navy Profile Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Navy900, Navy700)))
                    .padding(bottom = 20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_btn")) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Text(
                                text = s.customerProfile,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row {
                            IconButton(onClick = onEditCustomer, modifier = Modifier.testTag("profile_edit_btn")) {
                                Icon(Icons.Rounded.Edit, contentDescription = s.edit, tint = Color.White)
                            }
                            IconButton(onClick = { showDeleteCustomerDialog = true }, modifier = Modifier.testTag("profile_delete_btn")) {
                                Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = Color(0xFFFCA5A5))
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = c.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            ConnectionStatusDotBadge(isActive = summary.isActive)
                        }
                        Text(
                            text = "${c.customerCode} • ${c.packageName} • ${c.mobile}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SkyAccent
                        )
                        if (c.address.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = c.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        // Call / SMS actions
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.mobile}"))
                                    context.startActivity(intent)
                                },
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.callCustomer, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Surface(
                                onClick = {
                                    val msg = if (s.language == AppLanguage.BN) {
                                        "প্রিয় ${c.name} (${c.customerCode}), আপনার WiFi বিল ${DateUtils.formatCurrency(summary.remainingDue)} বাকি আছে। শেষ তারিখ: ${DateUtils.formatDate(c.nextDueDateEpochDay, s.language)}। ধন্যবাদ।"
                                    } else {
                                        "Dear ${c.name} (${c.customerCode}), your WiFi bill due is ${DateUtils.formatCurrency(summary.remainingDue)}. Due date: ${DateUtils.formatDate(c.nextDueDateEpochDay, s.language)}. Thank you."
                                    }
                                    val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${c.mobile}")).apply {
                                        putExtra("sms_body", msg)
                                    }
                                    context.startActivity(smsIntent)
                                },
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Sms, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.smsReminder, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Billing Summary Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = DateUtils.formatMonthLabel(DateUtils.currentYearMonth(), s.language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        BillStatusBadge(status = summary.status)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileStatTile(s.monthlyBill, DateUtils.formatCurrency(c.monthlyBill, s.language), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        ProfileStatTile(s.previousDue, DateUtils.formatCurrency(c.previousDue, s.language), StatusPartial, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileStatTile(s.paidThisMonth, DateUtils.formatCurrency(summary.paidThisMonth, s.language), StatusPaid, Modifier.weight(1f))
                        ProfileStatTile(s.remainingDue, DateUtils.formatCurrency(summary.remainingDue, s.language), if (summary.remainingDue > 0) StatusOverdue else StatusPaid, Modifier.weight(1f))
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(s.dueDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateUtils.formatDate(c.nextDueDateEpochDay, s.language), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(s.lineClosingDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = DateUtils.formatDate(summary.closingDateEpochDay, s.language),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.remainingDue > 0 && summary.daysUntilClose <= 1) StatusOverdue else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (c.pppoeUser.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Router, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                            Text(
                                text = "PPPoE: ${c.pppoeUser}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onCollectBill,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusPaid, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_collect_bill_btn")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.markPaidCollect, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Line Closing Control Card (Explicit Manual Admin Approval!)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        Text(s.manualApprovalNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = { showToggleLineDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (summary.isActive) StatusOverdue else StatusPaid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_toggle_line_btn")
                    ) {
                        Icon(
                            imageVector = if (summary.isActive) Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = if (summary.isActive) StatusOverdue else StatusPaid,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (summary.isActive) s.disableLine else s.enableLine,
                            color = if (summary.isActive) StatusOverdue else StatusPaid,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Payment History Header
        item {
            SectionHeader(
                title = "${s.paymentHistory} (${payments.size})",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (payments.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = s.noPaymentsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(payments, key = { it.id }) { payment ->
                val method = PaymentMethod.fromKey(payment.method)
                val accent = paymentMethodColor(method)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = DateUtils.formatCurrency(payment.amount, s.language),
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Surface(
                                    color = accent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = s.paymentMethodLabel(method),
                                        color = accent,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${DateUtils.formatDate(payment.paymentDateEpochDay, s.language)} • ${payment.billingMonth}" +
                                    if (payment.reference.isNotBlank()) " • ${payment.reference}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { paymentToDelete = payment }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = s.delete,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteCustomerDialog) {
        ConfirmActionDialog(
            title = s.deleteCustomerTitle,
            message = s.deleteCustomerMsg,
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = {
                showDeleteCustomerDialog = false
                onDeleteCustomer()
            },
            onDismiss = { showDeleteCustomerDialog = false }
        )
    }

    if (showToggleLineDialog) {
        val turningOff = summary.isActive
        ConfirmActionDialog(
            title = if (turningOff) s.disableConfirmTitle else s.enableConfirmTitle,
            message = if (turningOff) s.disableConfirmMsg else s.enableConfirmMsg,
            confirmLabel = if (turningOff) s.disableLine else s.enableLine,
            isDestructive = turningOff,
            onConfirm = {
                showToggleLineDialog = false
                onToggleConnection(if (turningOff) ConnectionStatus.DISABLED else ConnectionStatus.ACTIVE)
            },
            onDismiss = { showToggleLineDialog = false }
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
}

@Composable
private fun ProfileStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
fun RecordPaymentDialog(
    summary: CustomerBillingSummary,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, method: PaymentMethod, dateEpochDay: Long, billingMonth: String, ref: String, note: String) -> Unit
) {
    val s = LocalAppStrings.current
    val suggestedAmount = if (summary.remainingDue > 0.0) summary.remainingDue else summary.customer.monthlyBill
    var amountText by remember(summary) { mutableStateOf(DateUtils.parseCurrencyPlain(suggestedAmount)) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var dateEpochDay by remember { mutableStateOf(DateUtils.todayEpochDay()) }
    var billingMonth by remember { mutableStateOf(DateUtils.currentYearMonth()) }
    var reference by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(s.recordPaymentTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "${summary.customer.name} (${summary.customer.customerCode})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.remainingDue}: ${DateUtils.formatCurrency(summary.remainingDue, s.language)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (summary.remainingDue > 0) StatusOverdue else StatusPaid,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.remainingDue > 0.0) {
                        TextButton(onClick = { amountText = DateUtils.parseCurrencyPlain(summary.remainingDue) }) {
                            Text(s.fullDueFill, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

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
                        .testTag("payment_amount_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.paymentMethod, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MethodChipRow(selected = method, onSelect = { method = it })
                }

                DateSelectorField(
                    label = s.paymentDate,
                    selectedEpochDay = dateEpochDay,
                    onDateSelected = {
                        dateEpochDay = it
                        billingMonth = DateUtils.epochDayToYearMonth(it)
                    }
                )

                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("${s.trxReference} (${s.optional})") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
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
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        errorText = s.requiredField
                    } else {
                        onConfirm(amount, method, dateEpochDay, billingMonth, reference.trim(), note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = StatusPaid, contentColor = Color.White),
                modifier = Modifier.testTag("payment_confirm_btn")
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
