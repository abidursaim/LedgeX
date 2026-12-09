package com.example

import com.example.easteregg.EasterEggManager
import com.example.easteregg.EasterEggState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EasterEggManagerTest {

  @Before
  fun setUp() {
    EasterEggManager.dismiss()
  }

  @Test
  fun triggerBullRun_setsBullRunState() {
    EasterEggManager.triggerBullRun()
    val egg = EasterEggManager.activeEgg
    assertNotNull(egg)
    assertTrue(egg is EasterEggState.BullRun)
    assertEquals("🚀 BULL RUN ACTIVATED!", (egg as EasterEggState.BullRun).title)
  }

  @Test
  fun triggerBuffettWisdom_setsWisdomState() {
    EasterEggManager.triggerBuffettWisdom()
    val egg = EasterEggManager.activeEgg
    assertNotNull(egg)
    assertTrue(egg is EasterEggState.WarrenBuffettQuote)
    assertEquals("Warren Buffett", (egg as EasterEggState.WarrenBuffettQuote).author)
  }

  @Test
  fun triggerTradingBell_setsTradingBellState() {
    EasterEggManager.triggerTradingBell("DSE & CSE")
    val egg = EasterEggManager.activeEgg
    assertNotNull(egg)
    assertTrue(egg is EasterEggState.FloorTradingBell)
    assertEquals("DSE & CSE", (egg as EasterEggState.FloorTradingBell).exchange)
  }

  @Test
  fun checkSearchQuery_triggersKeywordsCorrectly() {
    assertTrue(EasterEggManager.checkSearchQuery("hodl"))
    assertTrue(EasterEggManager.activeEgg is EasterEggState.BullRun)

    assertTrue(EasterEggManager.checkSearchQuery("WARREN"))
    assertTrue(EasterEggManager.activeEgg is EasterEggState.WarrenBuffettQuote)

    assertTrue(EasterEggManager.checkSearchQuery("bell"))
    assertTrue(EasterEggManager.activeEgg is EasterEggState.FloorTradingBell)

    assertFalse(EasterEggManager.checkSearchQuery("Apple Inc"))
  }

  @Test
  fun toggleMatrixMode_togglesFlagAndSetsState() {
    val initial = EasterEggManager.isMatrixModeActive
    EasterEggManager.toggleMatrixMode()
    assertEquals(!initial, EasterEggManager.isMatrixModeActive)
    assertTrue(EasterEggManager.activeEgg is EasterEggState.MatrixTerminalMode)

    EasterEggManager.dismiss()
    assertNull(EasterEggManager.activeEgg)
  }
}
