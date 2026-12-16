package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerSummaryRow
import com.example.data.local.EntryType
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.StaffProfileEntity
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomerSheet(
  existingCustomers: List<CustomerSummaryRow>,
  onDismiss: () -> Unit,
  onSaveCustomer: (id: String, name: String, amountTk: String, onError: (String) -> Unit) -> Unit,
  onSwitchToAddDue: (CustomerSummaryRow) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var customerId by remember { mutableStateOf("") }
  var customerName by remember { mutableStateOf("") }
  var amountTk by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val idFocusRequester = remember { FocusRequester() }
  val nameFocusRequester = remember { FocusRequester() }
  val amountFocusRequester = remember { FocusRequester() }

  val matchingExisting =
    remember(customerId, existingCustomers) {
      if (customerId.length == 6) existingCustomers.firstOrNull { it.customerId == customerId }
      else null
    }

  LaunchedEffect(Unit) { idFocusRequester.requestFocus() }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.PersonAdd,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(text = "Add New Customer", style = MaterialTheme.typography.titleLarge)
            Text(
              text = "Enter 6-digit ID, text-only name, and Tk due",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(imageVector = Icons.Filled.Close, contentDescription = "Close add customer")
        }
      }

      // Box 1: 6-digit Customer ID (Numbers only, auto-advances on 6th digit)
      OutlinedTextField(
        value = customerId,
        onValueChange = { raw ->
          val sanitized = Formatters.sanitizeSixDigitId(raw)
          val justCompletedSix = sanitized.length == 6 && customerId.length < 6
          customerId = sanitized
          errorText = null
          if (justCompletedSix) {
            nameFocusRequester.requestFocus()
          }
        },
        label = { Text("1. Customer ID (6 digits only)") },
        placeholder = { Text("e.g. 102456") },
        leadingIcon = { Icon(imageVector = Icons.Filled.Badge, contentDescription = null) },
        trailingIcon = {
          Text(
            text = "${customerId.length}/6",
            style =
              MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
              ),
            color =
              if (customerId.length == 6) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
          )
        },
        supportingText = {
          Text(
            if (customerId.length == 6) "6 digits complete — moved to Name"
            else "Numbers only (0–9). Auto-jumps to Name after 6 digits."
          )
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { nameFocusRequester.requestFocus() }),
        modifier =
          Modifier.fillMaxWidth().focusRequester(idFocusRequester).testTag("add_customer_id_input"),
      )

      if (matchingExisting != null) {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "ID #${matchingExisting.customerId} already exists",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text =
                  "${matchingExisting.name} • Balance ${Formatters.formatTk(matchingExisting.balanceDueTk)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
            TextButton(onClick = { onSwitchToAddDue(matchingExisting) }) { Text("Add Due") }
          }
        }
      }

      // Box 2: Customer Name (Text only, no numbers)
      OutlinedTextField(
        value = customerName,
        onValueChange = { raw ->
          customerName = Formatters.sanitizeTextOnlyName(raw)
          errorText = null
        },
        label = { Text("2. Customer Name (Text only)") },
        placeholder = { Text("e.g. Rahim Traders") },
        leadingIcon = { Icon(imageVector = Icons.Filled.Person, contentDescription = null) },
        supportingText = { Text("Letters only — numbers are automatically blocked.") },
        singleLine = true,
        keyboardOptions =
          KeyboardOptions(
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
          ),
        keyboardActions = KeyboardActions(onNext = { amountFocusRequester.requestFocus() }),
        modifier =
          Modifier.fillMaxWidth()
            .focusRequester(nameFocusRequester)
            .testTag("add_customer_name_input"),
      )

      // Box 3: Amount in Tk (Numbers only)
      OutlinedTextField(
        value = amountTk,
        onValueChange = { raw ->
          amountTk = Formatters.sanitizeNumericTk(raw)
          errorText = null
        },
        label = { Text("3. Due Amount in Tk (Numbers only)") },
        placeholder = { Text("e.g. 1500") },
        prefix = {
          Text(
            "Tk ",
            style =
              MaterialTheme.typography.bodyLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
              ),
          )
        },
        supportingText = { Text("Numbers only — enter initial credit amount.") },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        modifier =
          Modifier.fillMaxWidth()
            .focusRequester(amountFocusRequester)
            .testTag("add_customer_amount_input"),
      )

      if (errorText != null) {
        Text(
          text = errorText!!,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Cancel")
        }
        Button(
          onClick = {
            when {
              customerId.length != 6 -> errorText = "Customer ID must be exactly 6 digits."
              customerName.trim().isEmpty() -> errorText = "Please enter customer name (text only)."
              amountTk.toDoubleOrNull() == null || amountTk.toDouble() <= 0.0 ->
                errorText = "Please enter a valid Tk amount."
              else ->
                onSaveCustomer(customerId, customerName, amountTk) { err -> errorText = err }
            }
          },
          modifier = Modifier.weight(1.4f).height(48.dp).testTag("save_customer_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Save Customer")
        }
      }
    }
  }
}

@Composable
fun RecordEntryDialog(
  customer: CustomerSummaryRow,
  entryType: EntryType,
  onDismiss: () -> Unit,
  onConfirm: (amountTk: String, note: String, onError: (String) -> Unit) -> Unit,
) {
  var amountText by remember { mutableStateOf("") }
  var noteText by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val isPayment = entryType == EntryType.PAID
  val currentBalance = customer.balanceDueTk.coerceAtLeast(0.0)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (isPayment) "Record Tk Paid" else "Add New Due",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "${customer.name} (#${customer.customerId})",
              style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Current Balance Due: ${Formatters.formatTk(currentBalance)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (isPayment && currentBalance > 0.0) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AssistChip(
              onClick = {
                amountText = Formatters.formatPlainNumber(currentBalance)
                errorText = null
              },
              label = { Text("Full (${Formatters.formatTk(currentBalance)})") },
            )
            if (currentBalance >= 100.0) {
              AssistChip(
                onClick = {
                  amountText = Formatters.formatPlainNumber(currentBalance / 2.0)
                  errorText = null
                },
                label = { Text("Half") },
              )
            }
          }
        }

        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = Formatters.sanitizeNumericTk(it)
            errorText = null
          },
          label = { Text(if (isPayment) "Paid Amount (Tk)" else "Due Amount (Tk)") },
          prefix = {
            Text(
              "Tk ",
              style =
                MaterialTheme.typography.bodyLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                ),
            )
          },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth().testTag("entry_amount_input"),
        )

        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text("Note (optional)") },
          placeholder = {
            Text(if (isPayment) "e.g. Cash paid" else "e.g. Grocery items")
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("entry_note_input"),
        )

        if (errorText != null) {
          Text(
            text = errorText!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(amountText, noteText) { err -> errorText = err }
        },
        colors =
          if (isPayment) {
            ButtonDefaults.buttonColors(containerColor = PaidGreen)
          } else {
            ButtonDefaults.buttonColors()
          },
        modifier = Modifier.height(48.dp).testTag("confirm_entry_button"),
      ) {
        Text(if (isPayment) "Save Payment" else "Add Due")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
    },
  )
}

@Composable
fun EditEntryDialog(
  entry: LedgerEntryEntity,
  onDismiss: () -> Unit,
  onSave: (newAmountTk: String, newNote: String, onError: (String) -> Unit) -> Unit,
) {
  var amountText by remember { mutableStateOf(Formatters.formatPlainNumber(entry.amountTk)) }
  var noteText by remember { mutableStateOf(entry.note) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (entry.type == EntryType.PAID) "Edit Payment Entry" else "Edit Due Entry",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = Formatters.sanitizeNumericTk(it)
            errorText = null
          },
          label = { Text("Amount (Tk)") },
          prefix = { Text("Tk ") },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text("Note") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorText != null) {
          Text(
            text = errorText!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(amountText, noteText) { err -> errorText = err } },
        modifier = Modifier.height(48.dp),
      ) {
        Text("Update")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailSheet(
  customer: CustomerSummaryRow,
  entries: List<LedgerEntryEntity>,
  onDismiss: () -> Unit,
  onRecordPayment: () -> Unit,
  onAddDue: () -> Unit,
  onEditEntry: (LedgerEntryEntity) -> Unit,
  onDeleteEntry: (LedgerEntryEntity) -> Unit,
  onDeleteCustomer: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var confirmDeleteCustomer by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = "ID #${customer.customerId}",
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                ),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(text = customer.name, style = MaterialTheme.typography.headlineSmall)
          Text(
            text = "Created by ${customer.createdBy} • Updated ${Formatters.formatDateTime(customer.updatedAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = { confirmDeleteCustomer = true }) {
          Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = "Delete customer",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetricMiniCard(
          label = "Total Due",
          value = Formatters.formatTk(customer.totalDueTk),
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          valueColor = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        MetricMiniCard(
          label = "Total Paid",
          value = Formatters.formatTk(customer.totalPaidTk),
          containerColor = PaidGreenContainer,
          valueColor = PaidGreen,
          modifier = Modifier.weight(1f),
        )
        val bal = customer.balanceDueTk.coerceAtLeast(0.0)
        MetricMiniCard(
          label = "Balance",
          value = Formatters.formatTk(bal),
          containerColor = if (bal > 0.009) DueRedContainer else PaidGreenContainer,
          valueColor = if (bal > 0.009) DueRed else PaidGreen,
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onRecordPayment,
          colors = ButtonDefaults.buttonColors(containerColor = PaidGreen),
          modifier = Modifier.weight(1f).height(48.dp).testTag("detail_tk_paid_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Payments,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Tk Paid")
        }
        FilledTonalButton(
          onClick = onAddDue,
          modifier = Modifier.weight(1f).height(48.dp).testTag("detail_add_due_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add Due")
        }
      }

      HorizontalDivider()

      Text(
        text = "Transaction History (${entries.size})",
        style = MaterialTheme.typography.titleMedium,
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
      ) {
        items(entries, key = { it.id }) { entry ->
          val isPaid = entry.type == EntryType.PAID
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.clip(RoundedCornerShape(6.dp))
                        .background(if (isPaid) PaidGreenContainer else DueRedContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = if (isPaid) "PAID" else "DUE",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = if (isPaid) PaidGreen else DueRed,
                    )
                  }
                  Text(
                    text = Formatters.formatTk(entry.amountTk),
                    style =
                      MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = if (isPaid) PaidGreen else MaterialTheme.colorScheme.onSurface,
                  )
                }
                if (entry.note.isNotBlank()) {
                  Spacer(modifier = Modifier.height(3.dp))
                  Text(text = entry.note, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${Formatters.formatDateTime(entry.timestamp)} • By ${entry.operatorName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row {
                IconButton(onClick = { onEditEntry(entry) }) {
                  Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit entry",
                    modifier = Modifier.size(18.dp),
                  )
                }
                IconButton(onClick = { onDeleteEntry(entry) }) {
                  Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete entry",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (confirmDeleteCustomer) {
    AlertDialog(
      onDismissRequest = { confirmDeleteCustomer = false },
      title = { Text("Delete Customer?") },
      text = {
        Text(
          "Delete ${customer.name} (#${customer.customerId}) and all their entries? This action is recorded in the audit log."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            confirmDeleteCustomer = false
            onDeleteCustomer()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.height(48.dp),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { confirmDeleteCustomer = false },
          modifier = Modifier.height(48.dp),
        ) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun MetricMiniCard(
  label: String,
  value: String,
  containerColor: androidx.compose.ui.graphics.Color,
  valueColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(color = containerColor, shape = RoundedCornerShape(12.dp), modifier = modifier) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style =
          MaterialTheme.typography.titleSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = valueColor,
      )
    }
  }
}

@Composable
fun OperatorSwitcherDialog(
  profiles: List<StaffProfileEntity>,
  onDismiss: () -> Unit,
  onSelectProfile: (Long) -> Unit,
  onAddProfile: (name: String, role: String) -> Unit,
) {
  var newStaffName by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Active Staff / Operator") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Every ledger change automatically records which operator made it and when.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        profiles.forEach { profile ->
          Surface(
            onClick = {
              onSelectProfile(profile.id)
              onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            color =
              if (profile.isActive) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(selected = profile.isActive, onClick = null)
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(text = profile.name, style = MaterialTheme.typography.titleSmall)
                Text(
                  text = profile.role,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        HorizontalDivider()

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = newStaffName,
            onValueChange = { newStaffName = Formatters.sanitizeTextOnlyName(it) },
            label = { Text("Add Staff Name") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          FilledTonalButton(
            onClick = {
              if (newStaffName.trim().isNotEmpty()) {
                onAddProfile(newStaffName.trim(), "Staff")
                newStaffName = ""
              }
            },
            modifier = Modifier.height(48.dp),
          ) {
            Text("Add")
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Done") }
    },
  )
}
