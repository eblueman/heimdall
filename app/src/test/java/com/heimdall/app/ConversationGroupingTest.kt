package com.heimdall.app

import com.heimdall.app.data.InspectedMessage
import com.heimdall.app.util.ContactDisplay
import com.heimdall.app.util.MessageCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class ConversationGroupingTest {
    private fun item(timestamp: Long, sender: String, contactKey: String? = null) =
        UiMessageItem(
            raw = InspectedMessage(timestamp, sender, "message", false, null),
            category = MessageCategory.CHAT,
            formattedTime = "time",
            contact = contactKey?.let { ContactDisplay(it, "Contact", null) }
        )

    @Test
    fun groupsInterleavedMessagesFromSameSender() {
        val groups = groupContiguousMessages(listOf(
            item(300, "+1 (555) 100-2000"),
            item(200, "+1 555 999 0000"),
            item(100, "+15551002000")
        ))
        assertEquals(2, groups.size)
        assertEquals(2, groups.first().totalCount)
        assertEquals(300L, groups.first().head.raw.timestamp)
        assertEquals(200L, groups.last().head.raw.timestamp)
    }

    @Test
    fun groupsDifferentNumbersBelongingToSameContact() {
        val groups = groupContiguousMessages(listOf(
            item(300, "111", "contact:42"),
            item(200, "222", "contact:42"),
            item(100, "333", "contact:99")
        ))
        assertEquals(2, groups.size)
        assertEquals(2, groups.first().totalCount)
        assertEquals(300L, groups.first().head.raw.timestamp)
    }

    @Test
    fun sortsMessagesAndConversationsByLatestTimestamp() {
        val groups = groupContiguousMessages(listOf(
            item(100, "111"),
            item(400, "222"),
            item(300, "111")
        ))
        assertEquals(400L, groups.first().head.raw.timestamp)
        assertEquals(300L, groups.last().head.raw.timestamp)
        assertEquals(listOf(300L, 100L), groups.last().allTimestamps)
    }
}
