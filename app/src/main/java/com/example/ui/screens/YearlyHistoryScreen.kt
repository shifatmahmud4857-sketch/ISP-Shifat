package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillConstants
import com.example.data.BillRecordEntity
import com.example.data.DateUtils
import com.example.data.ExpenseEntity
import com.example.ui.components.BillRecordCard
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateView
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusPaid
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearlyHistoryScreen(
    allBills: List<BillRecordEntity>,
    allExpenses: List<ExpenseEntity>,
    selectedYear: Int,
    onYearChanged: (Int) -> Unit,
    onEditBill: (BillRecordEntity) -> Unit,
    onDeleteBill: (BillRecordEntity) -> Unit,
    onCustomerClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedMonth by remember { mutableStateOf<Int?>(null) } // 1..12 or null for all
    var selectedAddress by remember { mutableStateOf<String?>(null) }
    var selectedDateEpochDay by remember { mutableStateOf<Long?>(null) }
    var monthExpanded by remember { mutableStateOf(false) }
    var addressExpanded by remember { mutableStateOf(false) }

    val yearBills = remember(allBills, selectedYear) {
        allBills.filter { it.year == selectedYear }
    }
    val yearExpenses = remember(allExpenses, selectedYear) {
        allExpenses.filter { it.year == selectedYear }
    }
    val yearTotalMinor = remember(yearBills) { yearBills.sumOf { it.amountMinor } }
    val yearExpenseMinor = remember(yearExpenses) { yearExpenses.sumOf { it.amountMinor } }
    val yearNetMinor = yearTotalMinor - yearExpenseMinor

    val monthlyTotals = remember(yearBills, selectedYear) {
        (1..12).map { m ->
            val ym = String.format(Locale.US, "%04d-%02d", selectedYear, m)
            val list = yearBills.filter { it.yearMonth == ym }
            Triple(m, list.sumOf { it.amountMinor }, list.size)
        }
    }

    val filteredBills = remember(yearBills, searchQuery, selectedMonth, selectedAddress, selectedDateEpochDay) {
        val q = searchQuery.trim().lowercase()
        yearBills.filter { bill ->
            val matchQuery = q.isEmpty() ||
                bill.customerId.lowercase().contains(q) ||
                bill.customerName.lowercase().contains(q) ||
                bill.address.lowercase().contains(q)
            val matchMonth = selectedMonth == null ||
                bill.yearMonth == String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth)
            val matchAddress = selectedAddress == null || bill.address == selectedAddress
            val matchDate = selectedDateEpochDay == null || bill.collectionDateEpochDay == selectedDateEpochDay
            matchQuery && matchMonth && matchAddress && matchDate
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("yearly_history_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Year Switcher Card
        item {
            Surface(
                color = Navy900,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                onYearChanged(selectedYear - 1)
                                selectedDateEpochDay = null
                            },
                            modifier = Modifier.testTag("yearly_prev_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = s.prevYear, tint = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateUtils.formatNumber(selectedYear, s.language),
                                color = Color.White,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${DateUtils.formatMoney(yearTotalMinor, s.language, true)} • ${DateUtils.formatNumber(yearBills.size, s.language)} ${s.billsUnit}",
                                color = Color(0xFF34D399),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(
                            onClick = {
                                onYearChanged(selectedYear + 1)
                                selectedDateEpochDay = null
                            },
                            modifier = Modifier.testTag("yearly_next_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = s.nextYear, tint = Color.White)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${s.dashTotalExpense}: ${DateUtils.formatMoney(yearExpenseMinor, s.language)}",
                            color = Color(0xFFFCA5A5),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${s.dashNetBalance}: ${DateUtils.formatMoney(yearNetMinor, s.language, true)}",
                            color = SkyAccent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Multi-Filter Search Panel
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(s.searchBillsHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalBlue) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yearly_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Month dropdown
                        ExposedDropdownMenuBox(
                            expanded = monthExpanded,
                            onExpandedChange = { monthExpanded = !monthExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedMonth?.let { DateUtils.formatMonthNameOnly(it, s.language) } ?: s.allMonths,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(s.selectMonth) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = monthExpanded,
                                onDismissRequest = { monthExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(s.allMonths) },
                                    onClick = {
                                        selectedMonth = null
                                        monthExpanded = false
                                    }
                                )
                                (1..12).forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(DateUtils.formatMonthNameOnly(m, s.language)) },
                                        onClick = {
                                            selectedMonth = m
                                            monthExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Address dropdown
                        ExposedDropdownMenuBox(
                            expanded = addressExpanded,
                            onExpandedChange = { addressExpanded = !addressExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedAddress ?: s.allAddresses,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(s.selectAddress) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = addressExpanded) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = addressExpanded,
                                onDismissRequest = { addressExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(s.allAddresses) },
                                    onClick = {
                                        selectedAddress = null
                                        addressExpanded = false
                                    }
                                )
                                BillConstants.FIXED_ADDRESSES.forEach { addr ->
                                    DropdownMenuItem(
                                        text = { Text(addr) },
                                        onClick = {
                                            selectedAddress = addr
                                            addressExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateSelectorField(
                            label = s.selectDate,
                            selectedEpochDay = selectedDateEpochDay ?: DateUtils.todayEpochDay(),
                            onDateSelected = { selectedDateEpochDay = it },
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedDateEpochDay != null || selectedMonth != null || selectedAddress != null || searchQuery.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedMonth = null
                                    selectedAddress = null
                                    selectedDateEpochDay = null
                                }
                            ) {
                                Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Reset")
                            }
                        }
                    }
                }
            }
        }

        // 12-Month Breakdown (collapsed into clean 2-col grid inside item)
        if (searchQuery.isEmpty() && selectedMonth == null && selectedAddress == null && selectedDateEpochDay == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    monthlyTotals.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (monthNum, totalMinor, count) ->
                                Surface(
                                    onClick = { selectedMonth = monthNum },
                                    color = if (totalMinor > 0L) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (totalMinor > 0L) RoyalBlue.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = DateUtils.formatMonthNameOnly(monthNum, s.language),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Navy900
                                        )
                                        Text(
                                            text = DateUtils.formatMoney(totalMinor, s.language, true),
                                            fontFamily = PlusJakartaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = if (totalMinor > 0L) StatusPaid else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${DateUtils.formatNumber(count, s.language)} ${s.billsUnit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Filtered Result Summary
        item {
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${DateUtils.formatNumber(filteredBills.size, s.language)} ${s.billsUnit}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = DateUtils.formatMoney(filteredBills.sumOf { it.amountMinor }, s.language, true),
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = StatusPaid
                )
            }
        }

        if (filteredBills.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.History,
                    title = s.emptyTitle,
                    body = s.emptyBody
                )
            }
        } else {
            items(filteredBills, key = { it.id }) { bill ->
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
