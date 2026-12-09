package com.example

import com.example.widget.WidgetPrivacyPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPrivacyPolicyTest {

  @Test
  fun defaultWidgetState_isAlwaysMasked() {
    assertFalse(
      WidgetPrivacyPolicy.shouldRevealValues(
        isGlobalPrivacyEnabled = false,
        isIndividuallyRevealed = false,
      )
    )
    assertEquals(
      WidgetPrivacyPolicy.MASKED_VALUE,
      WidgetPrivacyPolicy.maskIfHidden(
        rawValue = "৳125,000.00",
        isGlobalPrivacyEnabled = false,
        isIndividuallyRevealed = false,
      ),
    )
  }

  @Test
  fun individualReveal_showsValueOnlyWhenGlobalPrivacyDisabled() {
    assertTrue(
      WidgetPrivacyPolicy.shouldRevealValues(
        isGlobalPrivacyEnabled = false,
        isIndividuallyRevealed = true,
      )
    )
    assertEquals(
      "৳125,000.00",
      WidgetPrivacyPolicy.maskIfHidden(
        rawValue = "৳125,000.00",
        isGlobalPrivacyEnabled = false,
        isIndividuallyRevealed = true,
      ),
    )
  }

  @Test
  fun globalPrivacyEnabled_overridesIndividualRevealAndMasksValue() {
    assertFalse(
      WidgetPrivacyPolicy.shouldRevealValues(
        isGlobalPrivacyEnabled = true,
        isIndividuallyRevealed = true,
      )
    )
    assertEquals(
      WidgetPrivacyPolicy.MASKED_VALUE,
      WidgetPrivacyPolicy.maskIfHidden(
        rawValue = "+৳12,450.00",
        isGlobalPrivacyEnabled = true,
        isIndividuallyRevealed = true,
      ),
    )
  }
}
