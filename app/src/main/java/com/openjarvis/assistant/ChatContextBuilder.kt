package com.openjarvis.assistant

import com.openjarvis.assistant.ai.ChatMessage

/** Builds a privacy-conscious, bounded context for remote model requests. */
object ChatContextBuilder {
    const val MAX_RECENT_MESSAGES = 30
    const val MAX_CONTEXT_CHARS = 32000
    const val MAX_SYSTEM_CHARS = 6000
    const val MAX_LATEST_MESSAGE_CHARS = 12000

    fun build(messages: List<ChatMessage>): List<ChatMessage> {
        val system = messages.firstOrNull { it.role == "system" }
            ?.let { it.copy(content = it.content.take(MAX_SYSTEM_CHARS)) }
        val recent = messages.filter { it.role != "system" }.takeLast(MAX_RECENT_MESSAGES)
        if (recent.isEmpty()) return listOfNotNull(system)

        val selected = ArrayList<ChatMessage>()
        var used = system?.content?.length ?: 0
        for (position in recent.indices.reversed()) {
            val message = recent[position]
            val remaining = MAX_CONTEXT_CHARS - used
            if (remaining <= 0) break
            val contentLimit = minOf(
                if (position == recent.lastIndex) MAX_LATEST_MESSAGE_CHARS else MAX_CONTEXT_CHARS,
                remaining
            )
            if (message.content.length <= contentLimit) {
                selected.add(message)
                used += message.content.length
            } else if (position == recent.lastIndex && contentLimit > 0) {
                val suffix = "\n[Message shortened to fit Jarvis context limit]"
                selected.add(message.copy(content = message.content.take((contentLimit - suffix.length).coerceAtLeast(0)) + suffix))
                used += contentLimit
            }
        }
        return listOfNotNull(system) + selected.asReversed()
    }
}
