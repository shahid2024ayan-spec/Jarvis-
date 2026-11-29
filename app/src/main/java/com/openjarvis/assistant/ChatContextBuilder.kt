package com.openjarvis.assistant

import com.openjarvis.assistant.ai.ChatMessage

/** Builds a privacy-conscious, bounded context for remote model requests. */
object ChatContextBuilder {
    const val MAX_RECENT_MESSAGES = 30
    const val MAX_CONTEXT_CHARS = 32_000
    const val MAX_SYSTEM_CHARS = 6_000
    const MAX_LATEST_MESSAGE_CHARS = 12_000

    fun build(messages: List<ChatMessage>): List<ChatMessage> {
        val system = messages.firstOrNull { it.role == "system" }
            ?.let { it.copy(content = it.content.take(MAX_SYSTEM_CHARS)) }
        val recent = messages.filter { it.role != "system" }.takeLast(MAX_RECENT_MESSAGES)
        if (recent.isEmpty()) return listOfNotNull(system)

        // Preserve the newest user turn first; older history is dropped when the
        // character budget is reached, rather than sending an unbounded payload.
        val selected = ArrayList<ChatMessage>()
        var used = system?.content?.length ?: 0
        for ((index, message) in recent.withIndex().reversed()) {
            val limit = if (index == recent.lastIndex) MAX_LATEST_MESSAGE_CHARS else MAX_CONTEXT_CHARS
            val remaining = MAX_CONTEXT_CHARS - used
            if (remaining <= 0) break
            val contentLimit = minOf(limit, remaining)
            if (message.content.length <= contentLimit) {
                selected.add(message)
                used += message.content.length
            } else if (index == recent.lastIndex && contentLimit > 0) {
                selected.add(message.copy(content = message.content.take(contentLimit) + "\n[Message shortened to fit Jarvis context limit]"))
                used += contentLimit
            }
        }
        return listOfNotNull(system) + selected.asReversed()
    }
}
