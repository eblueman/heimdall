package com.heimdall.app.util

import com.heimdall.app.data.SenderRule

object SenderRuleHelper {
    /** Keep digits and an optional leading plus; ignore visual separators only. */
    fun normalizeAddress(value: String): String {
        val trimmed = value.trim()
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return (if (trimmed.startsWith("+")) "+" else "") + digits
    }

    fun matches(sender: String?, rules: List<SenderRule>): SenderRule? {
        val normalizedSender = normalizeAddress(sender.orEmpty())
        if (normalizedSender.isEmpty()) return null
        return rules.firstOrNull { rule ->
            val candidate = normalizeAddress(rule.pattern)
            candidate.isNotEmpty() && when (rule.matchType) {
                SenderRule.MATCH_EXACT -> normalizedSender == candidate
                SenderRule.MATCH_PREFIX -> normalizedSender.removePrefix("+").startsWith(candidate.removePrefix("+"))
                else -> false
            }
        }
    }
}
