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
    fun boundsTotalContextAndKeepsLatestTurn() {
        val messages = listOf(ChatMessage("system", "S".repeat(8_000))) +
            (1..30).map { ChatMessage("user", "M".repeat(2_000) + "-$it") }

        val result = ChatContextBuilder.build(messages)

        assertTrue(result.sumOf { it.content.length } <= ChatContextBuilder.MAX_CONTEXT_CHARS + 80)
        assertTrue(result.last().content.contains("-30"))
        assertTrue(result.first().content.length <= ChatContextBuilder.MAX_SYSTEM_CHARS)
    }

    @Test
    fun truncatesOversizedLatestMessageInsteadOfDroppingIt() {
        val huge = "latest-question-" + "x".repeat(20_000)
        val result = ChatContextBuilder.build(listOf(ChatMessage("user", huge)))

        assertEquals(1, result.size)
        assertTrue(result.single().content.startsWith("latest-question-"))
        assertTrue(result.single().content.contains("Message shortened"))
        assertTrue(result.single().content.length <= ChatContextBuilder.MAX_LATEST_MESSAGE_CHARS + 80)
    }

    @Test
    fun handlesNoSystemPromptAndEmptyHistory() {
        assertTrue(ChatContextBuilder.build(emptyList()).isEmpty())
        assertEquals(listOf(ChatMessage("user", "hello")), ChatContextBuilder.build(listOf(ChatMessage("user", "hello"))))
    }
}
