package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.StaffProfileEntity
import com.example.data.security.SecurityState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

@Composable
fun SecurityBackupScreen(
  securityState: SecurityState,
  staffProfiles: List<StaffProfileEntity>,
  totalCustomers: Int,
  onEnablePin: (pin: String, onDone: () -> Unit) -> Unit,
  onChangePin: (current: String, next: String, onResult: (Boolean, String?) -> Unit) -> Unit,
  onDisablePin: (current: String, onResult: (Boolean, String?) -> Unit) -> Unit,
  onToggleLockOnLaunch: (Boolean) -> Unit,
  onLockNow: () -> Unit,
  onSelectStaff: (Long) -> Unit,
  onAddStaff: (name: String, role: String) -> Unit,
  onDeleteStaff: (Long) -> Unit,
  onExportJsonBackup: () -> Unit,
  onExportCsvReport: () -> Unit,
  onRestoreJsonBackup: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showSetPinDialog by remember { mutableStateOf(false) }
  var showChangePinDialog by remember { mutableStateOf(false) }
  var showDisablePinDialog by remember { mutableStateOf(false) }
  var showRestoreConfirm by remember { mutableStateOf(false) }
  var newStaffName by remember { mutableStateOf("") }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. PIN Lock Security Card
    item(key = "pin_security_card") {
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
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector =
                  if (securityState.isPinEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                contentDescription = null,
                tint =
                  if (securityState.isPinEnabled) PaidGreen else MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(text = "App PIN Lock", style = MaterialTheme.typography.titleMedium)
                Text(
                  text =
                    if (securityState.isPinEnabled) "Protected with 4-digit salted PIN"
                    else "Not protected — set a 4-digit PIN",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Surface(
              color =
                if (securityState.isPinEnabled) PaidGreenContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = if (securityState.isPinEnabled) "ON" else "OFF",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color =
                  if (securityState.isPinEnabled) PaidGreen
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          if (!securityState.isPinEnabled) {
            Button(
              onClick = { showSetPinDialog = true },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("setup_pin_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Set 4-Digit PIN")
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(text = "Lock automatically on launch", style = MaterialTheme.typography.bodyMedium)
              Switch(
                checked = securityState.lockOnLaunch,
                onCheckedChange = onToggleLockOnLaunch,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FilledTonalButton(
                onClick = { showChangePinDialog = true },
                modifier = Modifier.weight(1f).height(48.dp),
              ) {
                Text("Change PIN")
              }
              OutlinedButton(
                onClick = { showDisablePinDialog = true },
                modifier = Modifier.weight(1f).height(48.dp),
              ) {
                Text("Disable")
              }
            }
            Button(
              onClick = onLockNow,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lock_now_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Lock App Now")
            }
          }
        }
      }
    }

    // 2. Data Backup & Restore Card
    item(key = "backup_restore_card") {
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CloudDownload,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(text = "Data Backup & Export", style = MaterialTheme.typography.titleMedium)
              Text(
                text =
                  if (securityState.lastBackupTimestamp != null)
                    "Last backup: ${Formatters.formatDateTime(securityState.lastBackupTimestamp)}"
                  else "No local backup exported yet • $totalCustomers customers",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Button(
            onClick = onExportJsonBackup,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_json_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Export Full Backup (JSON)")
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            FilledTonalButton(
              onClick = onExportCsvReport,
              modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.TableView,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Export CSV")
            }
            OutlinedButton(
              onClick = { showRestoreConfirm = true },
              modifier = Modifier.weight(1f).height(48.dp).testTag("restore_json_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Restore,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Restore")
            }
          }
        }
      }
    }

    // 3. Staff / Operator Profiles Card
    item(key = "staff_profiles_card") {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Person,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(text = "Operators & Staff", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Select who is currently recording entries for the audit log",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          staffProfiles.forEach { profile ->
            Surface(
              onClick = { onSelectStaff(profile.id) },
              shape = RoundedCornerShape(12.dp),
              color =
                if (profile.isActive) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(selected = profile.isActive, onClick = { onSelectStaff(profile.id) })
                Column(modifier = Modifier.weight(1f)) {
                  Text(text = profile.name, style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = profile.role,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (staffProfiles.size > 1) {
                  IconButton(onClick = { onDeleteStaff(profile.id) }) {
                    Icon(
                      imageVector = Icons.Filled.Delete,
                      contentDescription = "Remove operator",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

          HorizontalDivider()

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = newStaffName,
              onValueChange = { newStaffName = Formatters.sanitizeTextOnlyName(it) },
              label = { Text("New Staff Name") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
              onClick = {
                if (newStaffName.trim().isNotEmpty()) {
                  onAddStaff(newStaffName.trim(), "Staff")
                  newStaffName = ""
                }
              },
              modifier = Modifier.height(48.dp),
            ) {
              Text("Add")
            }
          }
        }
      }
    }
  }

  if (showSetPinDialog) {
    SetPinDialog(
      onDismiss = { showSetPinDialog = false },
      onConfirm = { pin ->
        onEnablePin(pin) { showSetPinDialog = false }
      },
    )
  }

  if (showChangePinDialog) {
    ChangePinDialog(
      onDismiss = { showChangePinDialog = false },
      onConfirm = { cur, next, onErr ->
        onChangePin(cur, next) { ok, err ->
          if (ok) showChangePinDialog = false else onErr(err ?: "Incorrect PIN.")
        }
      },
    )
  }

  if (showDisablePinDialog) {
    DisablePinDialog(
      onDismiss = { showDisablePinDialog = false },
      onConfirm = { cur, onErr ->
        onDisablePin(cur) { ok, err ->
          if (ok) showDisablePinDialog = false else onErr(err ?: "Incorrect PIN.")
        }
      },
    )
  }

  if (showRestoreConfirm) {
    AlertDialog(
      onDismissRequest = { showRestoreConfirm = false },
      title = { Text("Restore Backup?") },
      text = {
        Text(
          "Restoring a JSON backup will replace the current customers and ledger entries on this device with the backup file contents."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showRestoreConfirm = false
            onRestoreJsonBackup()
          },
          modifier = Modifier.height(48.dp),
        ) {
          Text("Choose Backup File")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showRestoreConfirm = false },
          modifier = Modifier.height(48.dp),
        ) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun SetPinDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
  var pin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Set 4-Digit PIN") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = pin,
          onValueChange = {
            pin = it.filter { ch -> ch.isDigit() }.take(4)
            error = null
          },
          label = { Text("Enter 4-digit PIN") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("set_pin_input"),
        )
        OutlinedTextField(
          value = confirmPin,
          onValueChange = {
            confirmPin = it.filter { ch -> ch.isDigit() }.take(4)
            error = null
          },
          label = { Text("Confirm 4-digit PIN") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("confirm_pin_input"),
        )
        if (error != null) {
          Text(
            text = error!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            pin.length != 4 -> error = "PIN must be 4 digits."
            pin != confirmPin -> error = "PINs do not match."
            else -> onConfirm(pin)
          }
        },
        modifier = Modifier.height(48.dp).testTag("save_pin_button"),
      ) {
        Text("Enable PIN")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
    },
  )
}

@Composable
private fun ChangePinDialog(
  onDismiss: () -> Unit,
  onConfirm: (current: String, next: String, onError: (String) -> Unit) -> Unit,
) {
  var currentPin by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Change PIN") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = currentPin,
          onValueChange = {
            currentPin = it.filter { ch -> ch.isDigit() }.take(4)
            error = null
          },
          label = { Text("Current PIN") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = newPin,
          onValueChange = {
            newPin = it.filter { ch -> ch.isDigit() }.take(4)
            error = null
          },
          label = { Text("New 4-digit PIN") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
          Text(
            text = error!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            currentPin.length != 4 -> error = "Enter your current 4-digit PIN."
            newPin.length != 4 -> error = "New PIN must be 4 digits."
            else -> onConfirm(currentPin, newPin) { err -> error = err }
          }
        },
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

@Composable
private fun DisablePinDialog(
  onDismiss: () -> Unit,
  onConfirm: (current: String, onError: (String) -> Unit) -> Unit,
) {
  var currentPin by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Disable PIN Lock") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = currentPin,
          onValueChange = {
            currentPin = it.filter { ch -> ch.isDigit() }.take(4)
            error = null
          },
          label = { Text("Enter Current PIN") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
          Text(
            text = error!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (currentPin.length != 4) error = "Enter your 4-digit PIN."
          else onConfirm(currentPin) { err -> error = err }
        },
        modifier = Modifier.height(48.dp),
      ) {
        Text("Disable PIN")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
    },
  )
}
