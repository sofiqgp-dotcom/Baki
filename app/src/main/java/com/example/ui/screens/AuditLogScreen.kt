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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditAction
import com.example.data.local.AuditLogEntity
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

private enum class AuditFilter(val label: String) {
  ALL("All"),
  PAYMENTS("Tk Paid"),
  DUES("Due Added"),
  CHANGES("Edits & Backups"),
}

@Composable
fun AuditLogScreen(
  logs: List<AuditLogEntity>,
  modifier: Modifier = Modifier,
) {
  var selectedFilter by remember { mutableStateOf(AuditFilter.ALL) }

  val filteredLogs =
    remember(logs, selectedFilter) {
      logs.filter { log ->
        when (selectedFilter) {
          AuditFilter.ALL -> true
          AuditFilter.PAYMENTS -> log.action == AuditAction.PAYMENT_RECEIVED
          AuditFilter.DUES ->
            log.action == AuditAction.DUE_ADDED || log.action == AuditAction.CUSTOMER_ADDED
          AuditFilter.CHANGES ->
            log.action == AuditAction.ENTRY_EDITED ||
              log.action == AuditAction.ENTRY_DELETED ||
              log.action == AuditAction.CUSTOMER_DELETED ||
              log.action == AuditAction.BACKUP_RESTORED
        }
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item(key = "audit_header") {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Column {
            Text(text = "Change & Audit History", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Tracks who changed every customer balance and exact timestamp",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item(key = "audit_filters") {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(AuditFilter.entries) { filter ->
          FilterChip(
            selected = selectedFilter == filter,
            onClick = { selectedFilter = filter },
            label = { Text(filter.label) },
          )
        }
      }
    }

    if (filteredLogs.isEmpty()) {
      item(key = "empty_audit") {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text("No Audit Records Yet", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Every customer addition, Tk payment, edit, and restore is logged here.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(filteredLogs, key = { it.id }) { log ->
        AuditLogCard(log = log)
      }
    }
  }
}

@Composable
private fun AuditLogCard(log: AuditLogEntity) {
  val (icon, fg, bg, badgeLabel) = auditVisuals(log.action)

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier = Modifier.size(38.dp).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = badgeLabel, tint = fg, modifier = Modifier.size(20.dp))
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = badgeLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = fg,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = "By ${log.operatorName}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }

        Text(
          text =
            if (log.customerId == "BACKUP") log.customerName
            else "${log.customerName} (#${log.customerId})",
          style = MaterialTheme.typography.titleSmall,
        )

        Text(
          text = log.summary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
          text = Formatters.formatDateTime(log.timestamp),
          style =
            MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

private data class AuditVisual(
  val icon: ImageVector,
  val fg: Color,
  val bg: Color,
  val label: String,
)

@Composable
private fun auditVisuals(action: AuditAction): AuditVisual {
  return when (action) {
    AuditAction.CUSTOMER_ADDED ->
      AuditVisual(
        Icons.Filled.PersonAdd,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.primaryContainer,
        "Customer Added",
      )
    AuditAction.DUE_ADDED ->
      AuditVisual(Icons.Filled.AddCircle, DueRed, DueRedContainer, "Due Added")
    AuditAction.PAYMENT_RECEIVED ->
      AuditVisual(Icons.Filled.Payments, PaidGreen, PaidGreenContainer, "Tk Paid")
    AuditAction.ENTRY_EDITED ->
      AuditVisual(
        Icons.Filled.Edit,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.tertiaryContainer,
        "Entry Edited",
      )
    AuditAction.ENTRY_DELETED ->
      AuditVisual(Icons.Filled.Delete, DueRed, DueRedContainer, "Entry Deleted")
    AuditAction.CUSTOMER_DELETED ->
      AuditVisual(Icons.Filled.Delete, DueRed, DueRedContainer, "Customer Deleted")
    AuditAction.BACKUP_RESTORED ->
      AuditVisual(
        Icons.Filled.Backup,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.primaryContainer,
        "Backup Restored",
      )
  }
}
