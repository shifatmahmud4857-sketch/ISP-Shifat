package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BillRecordEntity
import com.example.data.DateUtils
import com.example.ui.components.BillRecordCard
import com.example.ui.components.EmptyStateView
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusPaid

@Composable
fun EditBillDialog(
    existingBill: BillRecordEntity,
    onLookupCustomer: suspend (String) -> BillRecordEntity?,
    onSaveEdit: (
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
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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
                    Text(
                        text = s.editBillTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = s.close)
                    }
                }
                HorizontalDivider()
                BillFormContent(
                    resetKey = existingBill.id.toInt(),
                    existingBill = existingBill,
                    initialDateEpochDay = existingBill.collectionDateEpochDay,
                    submitButtonLabel = s.updateBillBtn,
                    onLookupCustomer = onLookupCustomer,
                    onSubmit = onSaveEdit,
                    showCancelButton = true,
                    onCancel = onDismiss,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
fun DayBillsDialog(
    epochDay: Long,
    bills: List<BillRecordEntity>,
    onAddForDate: () -> Unit,
    onEditBill: (BillRecordEntity) -> Unit,
    onDeleteBill: (BillRecordEntity) -> Unit,
    onCustomerClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val totalMinor = bills.sumOf { it.amountMinor }
    val handedMinor = bills.filter { it.isHandedOver }.sumOf { it.amountMinor }
    val pendingMinor = totalMinor - handedMinor

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(color = Navy900, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateUtils.formatDate(epochDay, s.language),
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${DateUtils.formatMoney(totalMinor, s.language, true)} • ${DateUtils.formatNumber(bills.size, s.language)} ${s.billsUnit}",
                                color = SkyAccent,
                                fontFamily = PlusJakartaFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = s.close, tint = Color.White)
                        }
                    }
                }

                if (bills.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${s.handedAmountLabel}: ${DateUtils.formatMoney(handedMinor, s.language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusPaid,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${s.pendingAmountLabel}: ${DateUtils.formatMoney(pendingMinor, s.language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (bills.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.ReceiptLong,
                        title = s.emptyTitle,
                        body = s.emptyBody,
                        actionLabel = s.navNewBill,
                        onAction = onAddForDate
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bills, key = { it.id }) { bill ->
                            BillRecordCard(
                                bill = bill,
                                showDate = false,
                                onEdit = { onEditBill(bill) },
                                onDelete = { onDeleteBill(bill) },
                                onCustomerClick = {
                                    onDismiss()
                                    onCustomerClick(bill.customerId)
                                }
                            )
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onAddForDate,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.navNewBill, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
