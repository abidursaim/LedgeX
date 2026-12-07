package com.example.ui

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
  private val moneyFormat = DecimalFormat("#,##0.00")
  private val compactTwoFormat = DecimalFormat("0.##")
  private val compactOneFormat = DecimalFormat("0.#")
  private val qtyFormat = DecimalFormat("#,##0.####")
  private val pctFormat = DecimalFormat("0.00")
  private val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
  private val dateTimeFormat = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())

  private fun formattedSymbolPrefix(symbol: String): String {
    val trimmed = symbol.trim()
    return if (trimmed.lastOrNull()?.isLetter() == true) "$trimmed " else trimmed
  }

  fun formatCurrency(value: Double, symbol: String, showSign: Boolean = false): String {
    val safeVal = if (abs(value) < 0.005) 0.0 else value
    val prefix =
      when {
        safeVal < 0 -> "-"
        showSign && safeVal > 0 -> "+"
        else -> ""
      }
    val sym = formattedSymbolPrefix(symbol)
    val num = synchronized(moneyFormat) { moneyFormat.format(abs(safeVal)) }
    return "$prefix$sym$num"
  }

  fun formatCompactCurrency(value: Double, symbol: String): String {
    val absVal = abs(value)
    val sign = if (value < 0) "-" else ""
    val sym = formattedSymbolPrefix(symbol)
    return when {
      absVal >= 1_000_000_000 ->
        "$sign$sym${synchronized(compactTwoFormat) { compactTwoFormat.format(absVal / 1_000_000_000) }}B"
      absVal >= 1_000_000 ->
        "$sign$sym${synchronized(compactTwoFormat) { compactTwoFormat.format(absVal / 1_000_000) }}M"
      absVal >= 10_000 ->
        "$sign$sym${synchronized(compactOneFormat) { compactOneFormat.format(absVal / 1_000) }}K"
      else -> formatCurrency(value, symbol)
    }
  }

  fun formatQuantity(qty: Double): String = synchronized(qtyFormat) { qtyFormat.format(qty) }

  fun formatPercent(pct: Double, showSign: Boolean = true): String {
    val safePct = if (abs(pct) < 0.005) 0.0 else pct
    val sign =
      when {
        safePct < 0 -> "-"
        showSign && safePct > 0 -> "+"
        else -> ""
      }
    val num = synchronized(pctFormat) { pctFormat.format(abs(safePct)) }
    return "$sign$num%"
  }

  fun formatDate(millis: Long): String =
    if (millis > 0L) synchronized(dateFormat) { dateFormat.format(Date(millis)) } else "—"

  fun formatDateTime(millis: Long): String =
    if (millis > 0L) synchronized(dateTimeFormat) { dateTimeFormat.format(Date(millis)) } else "—"
}
