package com.openjarvis.assistant

import com.openjarvis.assistant.ai.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatContextBuilderTest {
    @Test
    fun preservesSystemPromptAndOnlyLastThirtyConversationMessages() {
        val messages = listOf(ChatMessage("system", "private instruction")) +
            (1..45).map { ChatMessage(if (it % 2 == 0) "assistant" else "user", "turn-$it") }

        val result = ChatContextBuilder.build(messages)

        assertEquals(31, result.size)
        assertEquals("private instruction", result.first().content)
        assertEquals("turn-16", result[1].content)
        assertEquals("turn-45", result.last().content)
    }

    @Test
    fun handlesNoSystemPromptAndEmptyHistory() {
        assertTrue(ChatContextBuilder.build(emptyList()).isEmpty())
        assertEquals(listOf(ChatMessage("user", "hello")), ChatContextBuilder.build(listOf(ChatMessage("user", "hello"))))
    }
}
