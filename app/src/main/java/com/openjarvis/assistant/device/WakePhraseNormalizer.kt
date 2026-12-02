package com.openjarvis.assistant.device

/**
 * Removes a spoken wake phrase from a one-shot speech/chat command.
 * This does NOT implement background or always-on wake-word listening.
 */
object WakePhraseNormalizer {
    private val phrases = listOf(
        "hey jarvis", "okay jarvis", "ok jarvis", "jarvis",
        "hey jervis", "hello jarvis", "oye jarvis", "suno jarvis",
        "jarvis suno"
    ).sortedByDescending { it.length }

    fun normalize(input: String): String {
        var command = input.trim().lowercase()
            .replace(Regex("[,!?;]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Speech engines may place the wake phrase before or after the command.
        for (phrase in phrases) {
            if (command == phrase) return ""
            if (command.startsWith("$phrase ")) {
                command = command.removePrefix(phrase).trim()
                break
            }
        }
        for (phrase in phrases) {
            if (command.endsWith(" $phrase")) {
                command = command.removeSuffix(" $phrase").trim()
                break
            }
        }

        // Common polite fillers can otherwise prevent an offline command match.
        command = command
            .replace(Regex("^(please|plz|zara)\\s+"), "")
            .replace(Regex("\\s+(please|plz|zara)$"), "")
            .trim()
        return command
    }
}
