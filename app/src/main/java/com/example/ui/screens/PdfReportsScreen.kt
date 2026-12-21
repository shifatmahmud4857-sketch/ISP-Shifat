package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.ui.components.DateSelectorField
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid

@Composable
fun PdfReportsScreen(
    selectedYearMonth: String,
    selectedYear: Int,
    onShiftMonth: (Int) -> Unit,
    onYearChanged: (Int) -> Unit,
    onSaveDailyPdf: (Long) -> Unit,
    onShareDailyPdf: (Long) -> Unit,
    onSaveMonthlySummaryPdf: (String) -> Unit,
    onShareMonthlySummaryPdf: (String) -> Unit,
    onSaveMonthlyDetailPdf: (String) -> Unit,
    onShareMonthlyDetailPdf: (String) -> Unit,
    onSaveYearlyPdf: (Int) -> Unit,
    onShareYearlyPdf: (Int) -> Unit,
    onSaveDailyExpensePdf: (Long) -> Unit,
    onShareDailyExpensePdf: (Long) -> Unit,
    onSaveMonthlyExpensePdf: (String) -> Unit,
    onShareMonthlyExpensePdf: (String) -> Unit,
    onSaveYearlyExpensePdf: (Int) -> Unit,
    onShareYearlyExpensePdf: (Int) -> Unit,
    onSaveMonthlySummaryBalancePdf: (String) -> Unit,
    onShareMonthlySummaryBalancePdf: (String) -> Unit,
    onSaveYearlySummaryBalancePdf: (Int) -> Unit,
    onShareYearlySummaryBalancePdf: (Int) -> Unit,
    onSaveMonthlyCsv: (String) -> Unit,
    onShareMonthlyCsv: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var selectedEpochDay by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("pdf_reports_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily Report Export Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = RoyalBlue)
                    Text(
                        text = s.dailyPdfBtn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Navy900
                    )
                }

                DateSelectorField(
                    label = s.selectDate,
                    selectedEpochDay = selectedEpochDay,
                    onDateSelected = { selectedEpochDay = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveDailyPdf(selectedEpochDay) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_daily_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.savePdfBtn, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onShareDailyPdf(selectedEpochDay) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_daily_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Monthly Report Export Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { onShiftMonth(-1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = s.prevMonth)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = s.selectMonth,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = DateUtils.formatMonthLabel(selectedYearMonth, s.language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Navy900
                        )
                    }
                    IconButton(onClick = { onShiftMonth(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = s.nextMonth)
                    }
                }

                // Monthly Summary PDF
                Text(
                    text = s.monthlySummaryPdfBtn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveMonthlySummaryPdf(selectedYearMonth) },
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_monthly_summary_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.savePdfBtn, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onShareMonthlySummaryPdf(selectedYearMonth) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Monthly Detail PDF
                Text(
                    text = s.monthlyDetailPdfBtn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveMonthlyDetailPdf(selectedYearMonth) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.savePdfBtn, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onShareMonthlyDetailPdf(selectedYearMonth) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Excel / CSV Export
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, tint = StatusPaid, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Excel (CSV — UTF-8 বাংলা সাপোর্টসহ)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveMonthlyCsv(selectedYearMonth) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusPaid, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.saveExcelBtn, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onShareMonthlyCsv(selectedYearMonth) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.shareExcelBtn, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }

        // Yearly Combined & Summary PDF Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { onYearChanged(selectedYear - 1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = s.prevYear)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.selectYear, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = DateUtils.formatNumber(selectedYear, s.language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Navy900
                        )
                    }
                    IconButton(onClick = { onYearChanged(selectedYear + 1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = s.nextYear)
                    }
                }

                Text(s.yearlyPdfBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveYearlyPdf(selectedYear) },
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_yearly_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.savePdfBtn, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onShareYearlyPdf(selectedYear) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Expense PDFs Card (Daily, Monthly, Yearly)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.MoneyOff, contentDescription = null, tint = StatusOverdue)
                    Text(s.expensePdfBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Navy900)
                }

                Text("${s.dailyExpensesTitle} (${DateUtils.formatDate(selectedEpochDay, s.language)})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveDailyExpensePdf(selectedEpochDay) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusOverdue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.savePdfBtn, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { onShareDailyExpensePdf(selectedEpochDay) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold) }
                }

                Text("${s.monthlyExpenseTitle} (${DateUtils.formatMonthLabel(selectedYearMonth, s.language)})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveMonthlyExpensePdf(selectedYearMonth) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusOverdue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.savePdfBtn, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { onShareMonthlyExpensePdf(selectedYearMonth) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold) }
                }

                Text("${s.yearlyExpenseTitle} (${DateUtils.formatNumber(selectedYear, s.language)})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveYearlyExpensePdf(selectedYear) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusOverdue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.savePdfBtn, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { onShareYearlyExpensePdf(selectedYear) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold) }
                }
            }
        }

        // Income & Expense Summary PDF Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = RoyalBlue)
                    Text(s.summaryPdfBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Navy900)
                }

                Text(DateUtils.formatMonthLabel(selectedYearMonth, s.language), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveMonthlySummaryBalancePdf(selectedYearMonth) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_monthly_balance_pdf_btn")
                    ) { Text(s.savePdfBtn, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { onShareMonthlySummaryBalancePdf(selectedYearMonth) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold) }
                }

                Text(DateUtils.formatNumber(selectedYear, s.language), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveYearlySummaryBalancePdf(selectedYear) },
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.savePdfBtn, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { onShareYearlySummaryBalancePdf(selectedYear) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(s.sharePdfBtn, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}
