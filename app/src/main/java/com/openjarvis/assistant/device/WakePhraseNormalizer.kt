package com.openjarvis.assistant.device

/**
 * Removes a spoken wake phrase from a one-shot speech/chat command.
 * This does NOT implement background or always-on wake-word listening.
 */
object WakePhraseNormalizer {
    private val phrases = listOf(
        "hey jarvis", "okay jarvis", "ok jarvis", "jarvis",
        "hey jervis", "hello jarvis", "oye jarvis"
    )

    fun normalize(input: String): String {
        var command = input.trim().lowercase()
            .replace(Regex("[,!?;]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Recognition engines sometimes place the wake phrase at the end.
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
        return command
    }
}
