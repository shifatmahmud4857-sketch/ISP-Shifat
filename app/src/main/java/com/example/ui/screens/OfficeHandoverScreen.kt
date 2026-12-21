package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillRecordEntity
import com.example.data.DateUtils
import com.example.data.ExpenseEntity
import com.example.data.OfficeHandoverSummary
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

@Composable
fun OfficeHandoverScreen(
    summary: OfficeHandoverSummary,
    dayExpenses: List<ExpenseEntity>,
    onDateChanged: (Long) -> Unit,
    onToggleHandover: (BillRecordEntity, Boolean) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onExportDailyPdf: (Long) -> Unit,
    onCustomerClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val dayExpenseTotal = dayExpenses.sumOf { it.amountMinor }
    val dayNetBalance = summary.totalMinor - dayExpenseTotal

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("office_handover_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Date Navigation Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = { onDateChanged(summary.epochDay - 1) },
                        modifier = Modifier.testTag("handover_prev_day")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                    }
                }
                DateSelectorField(
                    label = s.selectDate,
                    selectedEpochDay = summary.epochDay,
                    onDateSelected = onDateChanged,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = { onDateChanged(summary.epochDay + 1) },
                        modifier = Modifier.testTag("handover_next_day")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
            }
        }

        // Daily Closing Report / Office Handover Summary Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Navy900
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.dailyClosingTitle,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = DateUtils.formatDate(summary.epochDay, s.language),
                                color = SkyAccent,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${DateUtils.formatNumber(summary.uniqueCustomers, s.language)} ${s.customersUnit}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClosingMetric(
                            label = s.totalCollectedLabel,
                            amount = DateUtils.formatMoney(summary.totalMinor, s.language),
                            count = "${DateUtils.formatNumber(summary.totalBills, s.language)} ${s.billsUnit}",
                            accent = SkyAccent,
                            modifier = Modifier.weight(1f)
                        )
                        ClosingMetric(
                            label = s.handedAmountLabel,
                            amount = DateUtils.formatMoney(summary.handedOverMinor, s.language),
                            count = "${DateUtils.formatNumber(summary.handedOverBills, s.language)} ${s.billsUnit}",
                            accent = Color(0xFF34D399),
                            modifier = Modifier.weight(1f)
                        )
                        ClosingMetric(
                            label = s.pendingAmountLabel,
                            amount = DateUtils.formatMoney(summary.pendingMinor, s.language),
                            count = "${DateUtils.formatNumber(summary.pendingBills, s.language)} ${s.billsUnit}",
                            accent = Color(0xFFFBBF24),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClosingMetric(
                            label = s.dashTodayExpense,
                            amount = DateUtils.formatMoney(dayExpenseTotal, s.language),
                            count = "${DateUtils.formatNumber(dayExpenses.size, s.language)} ${s.expensesUnit}",
                            accent = Color(0xFFFCA5A5),
                            modifier = Modifier.weight(1f)
                        )
                        ClosingMetric(
                            label = s.dashNetBalance,
                            amount = DateUtils.formatMoney(dayNetBalance, s.language, true),
                            count = s.summaryFormulaHint,
                            accent = SkyAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedButton(
                        onClick = { onExportDailyPdf(summary.epochDay) },
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("handover_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.dailyPdfBtn, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Table Header Row
        if (summary.bills.isNotEmpty()) {
            item {
                Surface(
                    color = RoyalBlue.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Customer ID | নাম",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Navy900,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "বিল",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Navy900,
                            modifier = Modifier.padding(end = 14.dp)
                        )
                        Text(
                            text = s.handedOverShort,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Navy900
                        )
                    }
                }
            }
        }

        if (summary.bills.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.FactCheck,
                    title = s.emptyTitle,
                    body = s.emptyBody
                )
            }
        } else {
            items(summary.bills, key = { it.id }) { bill ->
                val bgColor = if (bill.isHandedOver) {
                    StatusPaid.copy(alpha = 0.08f)
                } else {
                    MaterialTheme.colorScheme.surface
                }
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (bill.isHandedOver) StatusPaid.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("handover_row_${bill.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onCustomerClick(bill.customerId) },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(color = Navy900, shape = RoundedCornerShape(5.dp)) {
                                    Text(
                                        text = bill.customerId,
                                        color = Color.White,
                                        fontFamily = PlusJakartaFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = bill.customerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (bill.isHandedOver) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = if (bill.isHandedOver) StatusPaid else StatusPartial,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (bill.isHandedOver) s.handedOverStatus else s.pendingStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bill.isHandedOver) StatusPaid else StatusPartial,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = DateUtils.formatMoney(bill.amountMinor, s.language),
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = Navy900,
                            modifier = Modifier.padding(end = 4.dp)
                        )

                        Checkbox(
                            checked = bill.isHandedOver,
                            onCheckedChange = { checked -> onToggleHandover(bill, checked) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = StatusPaid,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("handover_checkbox_${bill.id}")
                        )
                    }
                }
            }
        }

        if (dayExpenses.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.dailyExpensesTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Navy900
                    )
                    Text(
                        text = "-${DateUtils.formatMoney(dayExpenseTotal, s.language, true)}",
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = StatusOverdue
                    )
                }
            }
            items(dayExpenses, key = { "handover_exp_${it.id}" }) { exp ->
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
private fun ClosingMetric(
    label: String,
    amount: String,
    count: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = amount,
            color = accent,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1
        )
        Text(
            text = count,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp
        )
    }
}
