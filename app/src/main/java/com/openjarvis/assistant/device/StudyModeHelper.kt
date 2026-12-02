package com.openjarvis.assistant.device

/**
 * Offline study-mode guidance. It deliberately does not pretend to teach a
 * subject without a model or uploaded material; it gives the user clear prompts.
 */
object StudyModeHelper {
    fun response(raw: String): String? {
        val command = raw.trim().lowercase()
        if (command !in setOf(
                "study mode", "study mode on", "parhai mode", "parhai mode on",
                "study help", "exam mode", "exam prep", "study commands",
                "study mode chalao", "parhai shuru", "parhai shuru karo",
                "mujhe parhao", "revision mode"
            )
        ) return null

        return """
            Jarvis Study Mode (offline) active 📚

            Aap ye prompts bol ya type kar sakte hain:
            • Explain: [topic] — simple Roman Urdu + English explanation
            • Teach step by step: [topic] — beginner se examples tak
            • Quiz me on: [topic] — practice questions
            • Make revision notes: [chapter] — short exam notes
            • Solve step by step: [question] — working ke sath
            • Make a study plan: [subject, days] — revision schedule

            Online AI provider connected ho to topic ka actual lesson generate ho sakta hai.
            Offline mode mein Jarvis phone commands aur saved tasks locally handle karta hai.
        """.trimIndent()
    }
}
