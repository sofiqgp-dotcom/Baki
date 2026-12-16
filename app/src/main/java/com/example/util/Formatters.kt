package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
  private val wholeFormatter =
    DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
  private val decimalFormatter =
    DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))

  fun formatTk(amount: Double): String {
    val safe = if (amount.isFinite()) amount else 0.0
    val rounded = kotlin.math.round(safe * 100.0) / 100.0
    val numberPart =
      if (rounded % 1.0 == 0.0) {
        wholeFormatter.format(rounded.toLong())
      } else {
        decimalFormatter.format(rounded)
      }
    return "Tk $numberPart"
  }

  fun formatPlainNumber(amount: Double): String {
    val safe = if (amount.isFinite()) amount else 0.0
    val rounded = kotlin.math.round(safe * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
      rounded.toLong().toString()
    } else {
      String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
  }

  fun currentMonthKey(timestamp: Long = System.currentTimeMillis()): String {
    return SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timestamp))
  }

  fun formatMonthLabel(monthKey: String): String {
    return try {
      val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey)
      if (parsed != null) {
        SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(parsed)
      } else {
        monthKey
      }
    } catch (_: Exception) {
      monthKey
    }
  }

  fun formatShortMonthLabel(monthKey: String): String {
    return try {
      val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey)
      if (parsed != null) {
        SimpleDateFormat("MMM yyyy", Locale.ENGLISH).format(parsed)
      } else {
        monthKey
      }
    } catch (_: Exception) {
      monthKey
    }
  }

  fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
    return try {
      val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) ?: return currentMonthKey()
      val cal = Calendar.getInstance(Locale.US).apply {
        time = parsed
        add(Calendar.MONTH, deltaMonths)
      }
      SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    } catch (_: Exception) {
      currentMonthKey()
    }
  }

  fun formatDateTime(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.ENGLISH).format(Date(timestamp))
  }

  fun formatDateOnly(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH).format(Date(timestamp))
  }

  fun formatBackupFileTimestamp(timestamp: Long = System.currentTimeMillis()): String {
    return SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(timestamp))
  }

  fun sanitizeSixDigitId(input: String): String {
    return input.filter { it.isDigit() }.take(6)
  }

  fun sanitizeTextOnlyName(input: String): String {
    return input.filter { ch ->
      ch.isLetter() || ch == ' ' || ch == '.' || ch == '-' || ch == '\''
    }
  }

  fun sanitizeNumericTk(input: String): String {
    val builder = StringBuilder()
    var seenDot = false
    var decimals = 0
    for (ch in input) {
      if (ch.isDigit()) {
        if (!seenDot || decimals < 2) {
          builder.append(ch)
          if (seenDot) decimals++
        }
      } else if (ch == '.' && !seenDot && builder.isNotEmpty()) {
        seenDot = true
        builder.append(ch)
      }
    }
    return builder.toString()
  }
}
