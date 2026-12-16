package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.EntryType
import com.example.data.local.LedgerEntryWithCustomer
import com.example.data.local.MonthlyCustomerBreakdownRow
import com.example.data.local.MonthlySummaryRow
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

@Composable
fun MonthlyReportScreen(
  selectedMonthKey: String,
  monthlySummaries: List<MonthlySummaryRow>,
  monthEntries: List<LedgerEntryWithCustomer>,
  monthBreakdown: List<MonthlyCustomerBreakdownRow>,
  onShiftMonth: (Int) -> Unit,
  onSelectMonth: (String) -> Unit,
  onOpenCustomer: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var viewMode by remember { mutableIntStateOf(0) } // 0 = By Customer, 1 = All Entries

  val activeSummary =
    remember(selectedMonthKey, monthlySummaries) {
      monthlySummaries.firstOrNull { it.monthKey == selectedMonthKey }
        ?: MonthlySummaryRow(
          monthKey = selectedMonthKey,
          totalDueTk = 0.0,
          totalPaidTk = 0.0,
          transactionCount = 0,
          activeCustomers = 0,
        )
    }

  val collectionRatio =
    if (activeSummary.totalDueTk > 0.0) {
      (activeSummary.totalPaidTk / activeSummary.totalDueTk).toFloat().coerceIn(0f, 1f)
    } else if (activeSummary.totalPaidTk > 0.0) {
      1f
    } else {
      0f
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "month_navigator") {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { onShiftMonth(-1) },
            modifier = Modifier.testTag("prev_month_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = "Previous month",
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = Formatters.formatMonthLabel(selectedMonthKey),
              style = MaterialTheme.typography.titleLarge,
              modifier = Modifier.testTag("selected_month_label"),
            )
          }
          IconButton(
            onClick = { onShiftMonth(1) },
            modifier = Modifier.testTag("next_month_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Next month",
            )
          }
        }
      }
    }

    if (monthlySummaries.isNotEmpty()) {
      item(key = "month_chips") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(monthlySummaries, key = { it.monthKey }) { month ->
            FilterChip(
              selected = month.monthKey == selectedMonthKey,
              onClick = { onSelectMonth(month.monthKey) },
              label = { Text(Formatters.formatShortMonthLabel(month.monthKey)) },
            )
          }
        }
      }
    }

    item(key = "month_summary_card") {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Monthly Summary",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "${activeSummary.transactionCount} entries • ${activeSummary.activeCustomers} customers",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MonthMetricTile(
              label = "Due Added",
              value = Formatters.formatTk(activeSummary.totalDueTk),
              bg = DueRedContainer,
              fg = DueRed,
              modifier = Modifier.weight(1f),
            )
            MonthMetricTile(
              label = "Tk Paid",
              value = Formatters.formatTk(activeSummary.totalPaidTk),
              bg = PaidGreenContainer,
              fg = PaidGreen,
              modifier = Modifier.weight(1f),
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Net Month Balance",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = Formatters.formatTk(activeSummary.netBalanceTk),
                style =
                  MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                color =
                  if (activeSummary.netBalanceTk > 0.009) DueRed else PaidGreen,
              )
            }
            LinearProgressIndicator(
              progress = { collectionRatio },
              color = PaidGreen,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              modifier =
                Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
            )
            Text(
              text = "${(collectionRatio * 100).toInt()}% of this month's credit collected",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item(key = "view_mode_toggle") {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = viewMode == 0,
          onClick = { viewMode = 0 },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        ) {
          Text("By Customer (${monthBreakdown.size})")
        }
        SegmentedButton(
          selected = viewMode == 1,
          onClick = { viewMode = 1 },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        ) {
          Text("All Entries (${monthEntries.size})")
        }
      }
    }

    if (viewMode == 0) {
      if (monthBreakdown.isEmpty()) {
        item(key = "empty_month_customers") {
          EmptyMonthCard(monthLabel = Formatters.formatMonthLabel(selectedMonthKey))
        }
      } else {
        items(monthBreakdown, key = { it.customerId }) { row ->
          Card(
            onClick = { onOpenCustomer(row.customerId) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Text(
                      text = "#${row.customerId}",
                      style =
                        MaterialTheme.typography.labelSmall.copy(
                          fontFamily = JetBrainsMonoFamily,
                          fontWeight = FontWeight.Bold,
                        ),
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                  Text(text = row.customerName, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    "Due ${Formatters.formatTk(row.monthDueTk)} • Paid ${Formatters.formatTk(row.monthPaidTk)}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = Formatters.formatTk(row.monthNetTk),
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                color = if (row.monthNetTk > 0.009) DueRed else PaidGreen,
              )
            }
          }
        }
      }
    } else {
      if (monthEntries.isEmpty()) {
        item(key = "empty_month_entries") {
          EmptyMonthCard(monthLabel = Formatters.formatMonthLabel(selectedMonthKey))
        }
      } else {
        items(monthEntries, key = { it.id }) { entry ->
          val isPaid = entry.type == EntryType.PAID
          Card(
            onClick = { onOpenCustomer(entry.customerId) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${entry.customerName} (#${entry.customerId})",
                  style = MaterialTheme.typography.titleSmall,
                )
                if (entry.note.isNotBlank()) {
                  Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = "${Formatters.formatDateTime(entry.timestamp)} • ${entry.operatorName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(8.dp))
                    .background(if (isPaid) PaidGreenContainer else DueRedContainer)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = (if (isPaid) "+ " else "") + Formatters.formatTk(entry.amountTk),
                  style =
                    MaterialTheme.typography.labelLarge.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontWeight = FontWeight.Bold,
                    ),
                  color = if (isPaid) PaidGreen else DueRed,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MonthMetricTile(
  label: String,
  value: String,
  bg: androidx.compose.ui.graphics.Color,
  fg: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(color = bg, shape = RoundedCornerShape(14.dp), modifier = modifier) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style =
          MaterialTheme.typography.titleMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = fg,
      )
    }
  }
}

@Composable
private fun EmptyMonthCard(monthLabel: String) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(text = "No Entries in $monthLabel", style = MaterialTheme.typography.titleMedium)
      Text(
        text = "Dues and Tk payments recorded during this month will appear here automatically.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
