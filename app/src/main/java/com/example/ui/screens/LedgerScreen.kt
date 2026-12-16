package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CustomerSummaryRow
import com.example.ui.CustomerFilter
import com.example.ui.LedgerOverviewTotals
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

@Composable
fun LedgerScreen(
  totals: LedgerOverviewTotals,
  customers: List<CustomerSummaryRow>,
  searchQuery: String,
  selectedFilter: CustomerFilter,
  onSearchQueryChange: (String) -> Unit,
  onFilterChange: (CustomerFilter) -> Unit,
  onOpenAddCustomer: () -> Unit,
  onOpenCustomerDetail: (CustomerSummaryRow) -> Unit,
  onQuickPay: (CustomerSummaryRow) -> Unit,
  onQuickAddDue: (CustomerSummaryRow) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "hero_totals") { LedgerHeroSummaryCard(totals = totals) }

    item(key = "search_bar") {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search by 6-digit ID or customer name...") },
        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = "Search") },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(imageVector = Icons.Filled.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          ),
        modifier = Modifier.fillMaxWidth().testTag("search_customer_input"),
      )
    }

    item(key = "filter_chips") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = selectedFilter == CustomerFilter.ALL,
          onClick = { onFilterChange(CustomerFilter.ALL) },
          label = { Text("All (${totals.totalCustomers})") },
          modifier = Modifier.testTag("filter_all"),
        )
        FilterChip(
          selected = selectedFilter == CustomerFilter.HAS_DUE,
          onClick = { onFilterChange(CustomerFilter.HAS_DUE) },
          label = { Text("Has Due (${totals.dueCustomerCount})") },
          modifier = Modifier.testTag("filter_due"),
        )
        FilterChip(
          selected = selectedFilter == CustomerFilter.SETTLED,
          onClick = { onFilterChange(CustomerFilter.SETTLED) },
          label = { Text("Paid (${totals.settledCustomerCount})") },
          modifier = Modifier.testTag("filter_settled"),
        )
      }
    }

    if (customers.isEmpty()) {
      item(key = "empty_state") {
        EmptyLedgerCard(
          hasSearch = searchQuery.isNotBlank() || selectedFilter != CustomerFilter.ALL,
          onClearSearch = {
            onSearchQueryChange("")
            onFilterChange(CustomerFilter.ALL)
          },
          onAddCustomer = onOpenAddCustomer,
        )
      }
    } else {
      items(customers, key = { it.customerId }) { customer ->
        CustomerLedgerCard(
          customer = customer,
          onClick = { onOpenCustomerDetail(customer) },
          onQuickPay = { onQuickPay(customer) },
          onQuickAddDue = { onQuickAddDue(customer) },
        )
      }
    }
  }
}

@Composable
private fun LedgerHeroSummaryCard(totals: LedgerOverviewTotals) {
  val gradient =
    Brush.linearGradient(
      colors = listOf(EmeraldPrimary, Color(0xFF0A4F3B), Color(0xFF134E4A))
    )

  Surface(
    shape = RoundedCornerShape(22.dp),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.background(gradient).padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "TOTAL OUTSTANDING DUE",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.8f),
        )
        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = "${totals.totalCustomers} Customers",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = Formatters.formatTk(totals.totalOutstandingTk),
        style =
          MaterialTheme.typography.displaySmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = Color.White,
        modifier = Modifier.testTag("total_outstanding_text"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        HeroStatPill(
          label = "Total Due Given",
          value = Formatters.formatTk(totals.totalDueGivenTk),
          modifier = Modifier.weight(1f),
        )
        HeroStatPill(
          label = "Total Tk Paid",
          value = Formatters.formatTk(totals.totalPaidTk),
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun HeroStatPill(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    color = Color.White.copy(alpha = 0.14f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.8f),
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style =
          MaterialTheme.typography.titleMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CustomerLedgerCard(
  customer: CustomerSummaryRow,
  onClick: () -> Unit,
  onQuickPay: () -> Unit,
  onQuickAddDue: () -> Unit,
) {
  val balance = customer.balanceDueTk.coerceAtLeast(0.0)
  val isSettled = balance <= 0.009

  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth().testTag("customer_card_${customer.customerId}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = "#${customer.customerId}",
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Text(
              text = customer.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Updated ${Formatters.formatDateTime(customer.updatedAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(10.dp))
              .background(if (isSettled) PaidGreenContainer else DueRedContainer)
              .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (isSettled) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = PaidGreen,
                modifier = Modifier.size(14.dp),
              )
            }
            Text(
              text = if (isSettled) "Settled" else Formatters.formatTk(balance),
              style =
                MaterialTheme.typography.labelLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                ),
              color = if (isSettled) PaidGreen else DueRed,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Due: ${Formatters.formatTk(customer.totalDueTk)}",
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Paid: ${Formatters.formatTk(customer.totalPaidTk)}",
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
          color = PaidGreen,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onQuickPay,
          colors = ButtonDefaults.buttonColors(containerColor = PaidGreen),
          contentPadding = PaddingValues(horizontal = 12.dp),
          modifier =
            Modifier.weight(1f).height(48.dp).testTag("pay_customer_${customer.customerId}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Payments,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Tk Paid")
        }
        FilledTonalButton(
          onClick = onQuickAddDue,
          contentPadding = PaddingValues(horizontal = 12.dp),
          modifier =
            Modifier.weight(1f).height(48.dp).testTag("add_due_${customer.customerId}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("+ Due")
        }
      }
    }
  }
}

@Composable
private fun EmptyLedgerCard(
  hasSearch: Boolean,
  onClearSearch: () -> Unit,
  onAddCustomer: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_ledger_empty_1797421294803),
        contentDescription = "Empty ledger illustration",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(14.dp)),
      )
      Text(
        text = if (hasSearch) "No Matching Customers" else "Your Credit Ledger Is Ready",
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text =
          if (hasSearch) "Try a different 6-digit ID, name, or switch the filter."
          else "Tap Add Customer to record a 6-digit customer ID, name, and due amount in Tk.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      if (hasSearch) {
        FilledTonalButton(onClick = onClearSearch, modifier = Modifier.height(48.dp)) {
          Text("Reset Search & Filter")
        }
      } else {
        Button(onClick = onAddCustomer, modifier = Modifier.height(48.dp)) {
          Icon(
            imageVector = Icons.Filled.PersonAdd,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Add First Customer")
        }
      }
    }
  }
}
