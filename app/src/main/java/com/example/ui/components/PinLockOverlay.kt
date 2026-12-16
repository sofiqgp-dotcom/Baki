package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun PinLockScreen(
  onVerifyPin: (String, (Boolean) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  var enteredPin by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isChecking by remember { mutableStateOf(false) }

  fun submitIfReady(pin: String) {
    if (pin.length == 4 && !isChecking) {
      isChecking = true
      onVerifyPin(pin) { ok ->
        isChecking = false
        if (!ok) {
          enteredPin = ""
          errorMessage = "Incorrect PIN. Please try again."
        }
      }
    }
  }

  Surface(modifier = modifier, color = MaterialTheme.colorScheme.background) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 40.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier.size(68.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = "DueBook Locked",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(32.dp),
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "DueBook Locked",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Enter your 4-digit PIN to open the credit ledger",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(28.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        repeat(4) { index ->
          val filled = index < enteredPin.length
          Box(
            modifier =
              Modifier.size(18.dp)
                .clip(CircleShape)
                .background(
                  if (filled) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant
                )
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = errorMessage ?: " ",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        minLines = 1,
      )

      Spacer(modifier = Modifier.height(24.dp))

      val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { rowDigits ->
          Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            rowDigits.forEach { digit ->
              PinKeyButton(
                label = digit,
                enabled = !isChecking,
                onClick = {
                  if (enteredPin.length < 4) {
                    errorMessage = null
                    val next = enteredPin + digit
                    enteredPin = next
                    submitIfReady(next)
                  }
                },
              )
            }
          }
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = {
              enteredPin = ""
              errorMessage = null
            },
            modifier = Modifier.size(width = 76.dp, height = 60.dp),
          ) {
            Text("Clear", style = MaterialTheme.typography.labelLarge)
          }

          PinKeyButton(
            label = "0",
            enabled = !isChecking,
            onClick = {
              if (enteredPin.length < 4) {
                errorMessage = null
                val next = enteredPin + "0"
                enteredPin = next
                submitIfReady(next)
              }
            },
          )

          FilledTonalButton(
            onClick = {
              if (enteredPin.isNotEmpty()) {
                enteredPin = enteredPin.dropLast(1)
                errorMessage = null
              }
            },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.size(width = 76.dp, height = 60.dp).testTag("pin_backspace"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Backspace,
              contentDescription = "Backspace",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PinKeyButton(
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  FilledTonalButton(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.size(width = 76.dp, height = 60.dp).testTag("pin_key_$label"),
  ) {
    Text(
      text = label,
      style =
        MaterialTheme.typography.headlineSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
        ),
    )
  }
}
