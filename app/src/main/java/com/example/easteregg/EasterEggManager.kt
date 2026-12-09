package com.example.easteregg

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

sealed class EasterEggState {
  data class BullRun(
    val title: String = "🚀 BULL RUN ACTIVATED!",
    val message: String = "Diamond hands mode engaged! May your green candles reach the stars. 🐂💎🙌",
  ) : EasterEggState()

  data class WarrenBuffettQuote(
    val quote: String = "The stock market is a device to transfer money from the 'impatient' to the 'patient'.",
    val author: String = "Warren Buffett",
    val rule: String = "Rule #1: Never lose money. Rule #2: Never forget rule #1.",
  ) : EasterEggState()

  data class FloorTradingBell(
    val exchange: String = "DSE & CSE",
    val message: String = "🔔 The Trading Floor Bell has rung! Market order books are open for trading.",
  ) : EasterEggState()

  data class MatrixTerminalMode(
    val active: Boolean,
  ) : EasterEggState()
}

object EasterEggManager {

  var activeEgg by mutableStateOf<EasterEggState?>(null)
    private set

  var isMatrixModeActive by mutableStateOf(false)
    private set

  fun triggerBullRun() {
    activeEgg = EasterEggState.BullRun()
  }

  fun triggerBuffettWisdom() {
    activeEgg = EasterEggState.WarrenBuffettQuote()
  }

  fun triggerTradingBell(exchangeName: String = "Dhaka & Chittagong") {
    activeEgg = EasterEggState.FloorTradingBell(exchange = exchangeName)
  }

  fun toggleMatrixMode() {
    isMatrixModeActive = !isMatrixModeActive
    activeEgg = EasterEggState.MatrixTerminalMode(active = isMatrixModeActive)
  }

  fun dismiss() {
    activeEgg = null
  }

  fun checkSearchQuery(query: String): Boolean {
    val clean = query.trim().uppercase()
    return when (clean) {
      "HODL", "MOON", "ROCKET", "BULL" -> {
        triggerBullRun()
        true
      }
      "WARREN", "BUFFETT", "VALUE" -> {
        triggerBuffettWisdom()
        true
      }
      "BELL", "RING", "FLOOR" -> {
        triggerTradingBell()
        true
      }
      "MATRIX", "TERMINAL", "HACKER" -> {
        toggleMatrixMode()
        true
      }
      else -> false
    }
  }
}
