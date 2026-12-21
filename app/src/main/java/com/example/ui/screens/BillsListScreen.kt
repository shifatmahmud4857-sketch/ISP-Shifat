package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BillConstants
import com.example.data.BillRecordEntity
import com.example.data.DateUtils
import com.example.ui.components.BillRecordCard
import com.example.ui.components.EmptyStateView
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusPaid

@Composable
fun BillsListScreen(
    allBills: List<BillRecordEntity>,
    onEditBill: (BillRecordEntity) -> Unit,
    onDeleteBill: (BillRecordEntity) -> Unit,
    onCustomerClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var selectedAddress by remember { mutableStateOf<String?>(null) }

    val filtered = remember(allBills, query, selectedAddress) {
        val q = query.trim().lowercase()
        allBills.filter { bill ->
            val matchAddress = selectedAddress == null || bill.address == selectedAddress
            val matchQuery = q.isEmpty() ||
                bill.customerId.lowercase().contains(q) ||
                bill.customerName.lowercase().contains(q) ||
                bill.address.lowercase().contains(q) ||
                DateUtils.formatDate(bill.collectionDateEpochDay, s.language).lowercase().contains(q)
            matchAddress && matchQuery
        }
    }
    val totalFilteredMinor = remember(filtered) { filtered.sumOf { it.amountMinor } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("bills_list_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchBillsHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalBlue) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("all_bills_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedAddress == null,
                    onClick = { selectedAddress = null },
                    label = { Text(s.allAddresses) }
                )
                BillConstants.FIXED_ADDRESSES.forEach { addr ->
                    FilterChip(
                        selected = selectedAddress == addr,
                        onClick = { selectedAddress = if (selectedAddress == addr) null else addr },
                        label = { Text(addr) }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${DateUtils.formatNumber(filtered.size, s.language)} ${s.billsUnit}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Navy900
                    )
                    Text(
                        text = DateUtils.formatMoney(totalFilteredMinor, s.language, true),
                        fontFamily = PlusJakartaFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = StatusPaid
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.ReceiptLong,
                title = s.emptyTitle,
                body = s.emptyBody,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(filtered, key = { it.id }) { bill ->
                    BillRecordCard(
                        bill = bill,
                        showDate = true,
                        onEdit = { onEditBill(bill) },
                        onDelete = { onDeleteBill(bill) },
                        onCustomerClick = { onCustomerClick(bill.customerId) }
                    )
                }
            }
        }
    }
}
