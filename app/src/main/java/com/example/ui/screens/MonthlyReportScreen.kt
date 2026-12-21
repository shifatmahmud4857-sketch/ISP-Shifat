package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.MonthlyReport
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusPaid

@Composable
fun MonthlyReportScreen(
    report: MonthlyReport,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val today = DateUtils.todayEpochDay()
    val monthLabel = DateUtils.formatMonthLabel(report.yearMonth, s.language)

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Month Navigation Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = s.monthlyReportTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onPrevMonth,
                        modifier = Modifier.testTag("month_prev_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = s.prevMonth)
                    }
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Navy900
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("month_next_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = s.nextMonth)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(report.days, key = { it.epochDay }) { row ->
                val isToday = row.epochDay == today
                val hasAmount = row.totalMinor > 0L
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDayClick(row.epochDay) },
                    color = if (isToday) Color(0xFFE0F2FE) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (isToday) 1.5.dp else 1.dp,
                        color = if (isToday) SkyAccent else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${DateUtils.formatNumber(row.dayOfMonth, s.language)}.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isToday) Navy900 else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(28.dp)
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = DateUtils.formatDayMonth(row.epochDay, s.language),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (hasAmount || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isToday) Navy900 else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isToday) {
                                        Surface(color = RoyalBlue, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = s.todayBadge,
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (row.billCount > 0) {
                                    Text(
                                        text = "${DateUtils.formatNumber(row.billCount, s.language)} ${s.billsUnit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            text = DateUtils.formatMoney(row.totalMinor, s.language, withUnit = true),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (hasAmount) FontWeight.Bold else FontWeight.Normal,
                            color = if (hasAmount) StatusPaid else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Large Total Monthly Summary Card at Bottom
            item {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Navy900, Navy700)))
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${s.monthlyTotalLabel} ($monthLabel)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SkyAccent
                        )
                        Text(
                            text = DateUtils.formatMoney(report.totalMinor, s.language, withUnit = true),
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = Color.White
                        )
                        Text(
                            text = "${s.totalBillsPrefix}: ${DateUtils.formatNumber(report.totalBills, s.language)} ${s.billsUnit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}
