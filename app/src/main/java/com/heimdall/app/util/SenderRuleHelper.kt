package com.heimdall.app.util

import com.heimdall.app.data.SenderRule

object SenderRuleHelper {
    /** Keep digits and an optional leading plus; ignore visual separators only. */
    fun normalizeAddress(value: String): String {
        val trimmed = value.trim()
        val plusCount = trimmed.count { it == '+' }
        val allowed = trimmed.all { it.isDigit() || it in charArrayOf('+', ' ', '-', '(', ')', '.') }
        if (!allowed || plusCount > 1 || (plusCount == 1 && !trimmed.startsWith("+"))) return ""
        val digits = trimmed.filter { it.isDigit() }.map { char ->
            when (char) {
                in '۰'..'۹' -> ('0'.code + (char.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (char.code - '٠'.code)).toChar()
                else -> char
            }
        }.joinToString("")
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
