package com.openjarvis.assistant

import com.openjarvis.assistant.ai.ChatMessage

/** Builds a privacy-conscious, bounded context for remote model requests. */
object ChatContextBuilder {
    const val MAX_RECENT_MESSAGES = 30


    fun build(messages: List<ChatMessage>): List<ChatMessage> {
        val system = messages.firstOrNull { it.role == "system" }
        val recent = messages.filter { it.role != "system" }.takeLast(MAX_RECENT_MESSAGES)
        return listOfNotNull(system) + recent
    }
}
