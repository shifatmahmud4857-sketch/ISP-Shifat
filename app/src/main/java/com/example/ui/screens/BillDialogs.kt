package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BillRecordEntity
import com.example.data.DateUtils
import com.example.ui.components.BillRecordCard
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DateSelectorField
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid

@Composable
fun BillFormDialog(
    existingBill: BillRecordEntity?,
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onSave: (customerId: String, customerName: String, amountMinor: Long, collectionDateEpochDay: Long) -> Unit
) {
    val s = LocalAppStrings.current
    var customerId by remember(existingBill) { mutableStateOf(existingBill?.customerId ?: "") }
    var customerName by remember(existingBill) { mutableStateOf(existingBill?.customerName ?: "") }
    var amountText by remember(existingBill) {
        mutableStateOf(existingBill?.let { DateUtils.formatMinorPlain(it.amountMinor) } ?: "")
    }
    var collectionDate by remember(existingBill, initialEpochDay) {
        mutableStateOf(existingBill?.collectionDateEpochDay ?: initialEpochDay)
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Navy900)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existingBill == null) s.newBillTitle else s.editBillTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = s.close, tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = StatusOverdue,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedTextField(
                        value = customerId,
                        onValueChange = {
                            customerId = it
                            errorText = null
                        },
                        label = { Text(s.customerIdLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_form_id_input")
                    )

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = {
                            customerName = it
                            errorText = null
                        },
                        label = { Text(s.customerNameLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_form_name_input")
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            errorText = null
                        },
                        label = { Text(s.billAmountLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_form_amount_input")
                    )

                    DateSelectorField(
                        label = s.collectionDateLabel,
                        selectedEpochDay = collectionDate,
                        onDateSelected = { collectionDate = it }
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val minor = DateUtils.parseAmountToMinor(amountText)
                            when {
                                customerId.isBlank() || customerName.isBlank() -> {
                                    errorText = s.requiredField
                                }
                                minor == null -> {
                                    errorText = s.invalidAmount
                                }
                                else -> {
                                    onSave(customerId.trim(), customerName.trim(), minor, collectionDate)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("bill_form_save_btn")
                    ) {
                        Text(
                            text = if (existingBill == null) s.saveBillBtn else s.updateBillBtn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DayBillsDialog(
    epochDay: Long,
    bills: List<BillRecordEntity>,
    onDismiss: () -> Unit,
    onAddBillForDate: (Long) -> Unit,
    onEditBill: (BillRecordEntity) -> Unit,
    onDeleteBill: (BillRecordEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val dayTotalMinor = bills.sumOf { it.amountMinor }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Navy900)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateUtils.formatDate(epochDay, s.language),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${DateUtils.formatNumber(bills.size, s.language)} ${s.billsUnit} • ${DateUtils.formatMoney(dayTotalMinor, s.language, withUnit = true)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SkyAccent
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = s.close, tint = Color.White)
                    }
                }

                if (bills.isEmpty()) {
                    Text(
                        text = s.emptyBillsTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bills, key = { it.id }) { bill ->
                            BillRecordCard(
                                bill = bill,
                                showDate = false,
                                onEdit = { onEditBill(bill) },
                                onDelete = { onDeleteBill(bill) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onAddBillForDate(epochDay) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addBillForDate, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun BackupRestoreDialog(
    lastBackupMillis: Long,
    onDismiss: () -> Unit,
    onExportToUri: (Uri) -> Unit,
    onShareBackup: () -> Unit,
    onRestoreFromUri: (Uri) -> Unit
) {
    val s = LocalAppStrings.current
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportToUri(uri)
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Backup, contentDescription = null, tint = RoyalBlue) },
        title = { Text(s.backupRestoreTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${s.lastBackupLabel}: " + if (lastBackupMillis > 0L) {
                        DateUtils.formatTimestamp(lastBackupMillis, s.language)
                    } else {
                        s.neverLabel
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        saveLauncher.launch("bill_collect_backup_${DateUtils.formatDateIso(DateUtils.todayEpochDay())}.json")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusPaid, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.saveBackupBtn, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onShareBackup,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoyalBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.shareBackupBtn, color = RoyalBlue, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { openLauncher.launch(arrayOf("application/json", "*/*")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.restoreBackupBtn, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.close) }
        }
    )

    pendingRestoreUri?.let { uri ->
        ConfirmDeleteDialog(
            title = s.restoreConfirmTitle,
            message = s.restoreConfirmMsg,
            confirmLabel = s.confirm,
            onConfirm = {
                onRestoreFromUri(uri)
                pendingRestoreUri = null
                onDismiss()
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }
}
