package com.openjarvis.assistant

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Android clears scheduled alarms on reboot. Re-create only future reminders
 * from the user's locally stored, unfinished tasks.
 */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        val now = System.currentTimeMillis()
        TaskStore(context).load()
            .asSequence()
            .filter { !it.done && (it.reminderAt ?: 0L) > now }
            .forEach { task ->
                runCatching {
                    TaskReminderScheduler.schedule(
                        context = context,
                        taskId = task.id,
                        title = task.title,
                        atMillis = task.reminderAt!!
                    )
                }
            }
    }
}
