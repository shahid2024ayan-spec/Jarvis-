package com.openjarvis.assistant.device

/**
 * Removes a spoken wake phrase from a one-shot speech/chat command.
 * This does NOT implement background or always-on wake-word listening.
 */
object WakePhraseNormalizer {
    private val prefixes = listOf("hey jarvis", "okay jarvis", "ok jarvis", "jarvis", "hey jervis", "hello jarvis", "oye jarvis")

    fun normalize(input: String): String {
        var command = input.trim().lowercase()
            .replace(Regex("[,!?;]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        for (prefix in prefixes) {
            if (command == prefix) return ""
            if (command.startsWith("$prefix ")) {
                command = command.removePrefix(prefix).trim()
                break
            }
        }
        return command
    }
}
