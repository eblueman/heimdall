package com.heimdall.app.util

import com.heimdall.app.data.SenderRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SenderRuleHelperTest {
    @Test
    fun exactMatchIgnoresPhoneFormatting() {
        val rule = SenderRule("+1 555-123-4567", SenderRule.MATCH_EXACT)
        assertEquals(rule, SenderRuleHelper.matches("+1 (555) 123 4567", listOf(rule)))
    }

    @Test
    fun exactMatchDoesNotMatchDifferentNumber() {
        val rule = SenderRule("+15551234567", SenderRule.MATCH_EXACT)
        assertNull(SenderRuleHelper.matches("+15551234568", listOf(rule)))
    }

    @Test
    fun prefixMatchMatchesNumberRange() {
        val rule = SenderRule("+1555", SenderRule.MATCH_PREFIX)
        assertEquals(rule, SenderRuleHelper.matches("+1 555 987 6543", listOf(rule)))
    }

    @Test
    fun normalizesPersianAndArabicDigits() {
        assertEquals("+123456", SenderRuleHelper.normalizeAddress("+۱۲۳-٤٥٦"))
    }

    @Test
    fun rejectsLettersAndEmptyNumbers() {
        assertEquals("", SenderRuleHelper.normalizeAddress("spam123"))
        assertEquals("", SenderRuleHelper.normalizeAddress("---"))
    }
}
