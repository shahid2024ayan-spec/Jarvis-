package com.openjarvis.assistant.device

import com.openjarvis.assistant.JarvisTask
import java.text.DateFormat
import java.util.Date

/** Formats a useful, fully local daily summary without sending device data anywhere. */
object DailyBriefingFormatter {
    fun format(
        date: String,
        time: String,
        batteryPercent: Int,
        charging: Boolean,
        tasks: List<JarvisTask>,
        nowMillis: Long
    ): String {
        val pending = tasks.filterNot { it.done }
        val overdue = pending.filter { it.reminderAt != null && it.reminderAt < nowMillis }
        val upcoming = pending.filter { it.reminderAt != null && it.reminderAt >= nowMillis }
            .sortedBy { it.reminderAt }
        return buildString {
            append("Good day! Aaj $date hai aur waqt $time hai.\n")
            append("Battery: ${if (batteryPercent in 0..100) "$batteryPercent%" else "unavailable"}")
            append(if (charging) " (charging)." else ".")
            append("\nTasks: ${pending.size} pending, ${tasks.count { it.done }} completed.")
            if (pending.isNotEmpty()) {
                append("\nPending tasks:")
                pending.take(5).forEach { append("\n• ${it.title}") }
            }
            if (overdue.isNotEmpty()) {
                append("\nOverdue reminders:")
                overdue.take(5).forEach { append("\n• ${it.title}") }
            }
            if (upcoming.isNotEmpty()) {
                append("\nNext reminders:")
                upcoming.take(5).forEach {
                    val whenText = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(Date(it.reminderAt!!))
                    append("\n• ${it.title} — $whenText")
                }
            }
            if (pending.isEmpty()) append("\nAapke tamam tasks complete hain. Great work!")
            append("\nYeh briefing locally phone par banayi gayi hai.")
        }
    }
}