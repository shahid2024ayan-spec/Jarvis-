package com.openjarvis.assistant

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.DateFormat
import java.util.Calendar

@Composable
fun TaskScreen(context: Context, onBack: () -> Unit) {
    val store = remember { TaskStore(context) }
    var tasks by remember { mutableStateOf(store.load()) }
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Tasks are stored locally. Reminders appear as Android notifications.") }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "Reminder notifications enabled." else "Notification permission denied; reminders may not be visible."
    }
    val needsNotificationPermission = Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    fun save(next: List<JarvisTask>) {
        runCatching { store.save(next); tasks = next; status = "Saved" }
            .onFailure { status = "Could not save: " + it.message }
    }

    fun chooseReminder(task: JarvisTask) {
        val selected = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                selected.set(Calendar.YEAR, year)
                selected.set(Calendar.MONTH, month)
                selected.set(Calendar.DAY_OF_MONTH, day)
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        selected.set(Calendar.HOUR_OF_DAY, hour)
                        selected.set(Calendar.MINUTE, minute)
                        selected.set(Calendar.SECOND, 0)
                        selected.set(Calendar.MILLISECOND, 0)
                        val at = selected.timeInMillis
                        val updated = tasks.map { if (it.id == task.id) it.copy(reminderAt = at) else it }
                        runCatching {
                            // Persist first; only publish the alarm after the task update succeeds.
                            store.save(updated)
                            TaskReminderScheduler.schedule(context, task.id, task.title, at)
                            tasks = updated
                            status = "Reminder set for " + DateFormat.getDateTimeInstance().format(selected.time)
                        }.onFailure {
                            TaskReminderScheduler.cancel(context, task.id)
                            runCatching { store.save(tasks) }
                            status = it.message ?: "Could not schedule reminder."
                        }
                    },
                    selected.get(Calendar.HOUR_OF_DAY),
                    selected.get(Calendar.MINUTE),
                    false
                ).show()
            },
            selected.get(Calendar.YEAR),
            selected.get(Calendar.MONTH),
            selected.get(Calendar.DAY_OF_MONTH)
        ).apply { datePicker.minDate = System.currentTimeMillis() }.show()
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("JARVIS TASKS", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("Personal task manager", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(status, color = Color(0xFF9EACC0), fontSize = 12.sp)
            if (needsNotificationPermission) {
                Button(onClick = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Enable reminder notifications")
                }
            }
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Task title") }, singleLine = true)
            OutlinedTextField(detail, { detail = it }, Modifier.fillMaxWidth(), label = { Text("Details (optional)") }, maxLines = 2)
            Button(onClick = {
                val clean = title.trim()
                if (clean.isNotEmpty()) {
                    save((tasks + JarvisTask(System.currentTimeMillis(), clean, detail.trim(), false)).takeLast(300))
                    title = ""; detail = ""
                }
            }, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Add task") }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tasks, key = { it.id }) { task ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2B))) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text((if (task.done) "✓ " else "") + task.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                            if (task.detail.isNotBlank()) Text(task.detail, color = Color(0xFF9EACC0), fontSize = 12.sp)
                            task.reminderAt?.let {
                                Text("Reminder: " + DateFormat.getDateTimeInstance().format(it), color = Color(0xFF62D9FF), fontSize = 12.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = {
                                    if (!task.done) TaskReminderScheduler.cancel(context, task.id)
                                    save(tasks.map { if (it.id == task.id) it.copy(done = !it.done, reminderAt = null) else it })
                                }) { Text(if (task.done) "Reopen" else "Complete") }
                                Button(onClick = { chooseReminder(task) }, enabled = !task.done) { Text("Reminder") }
                                Button(onClick = {
                                    TaskReminderScheduler.cancel(context, task.id)
                                    save(tasks.filterNot { it.id == task.id })
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
            Button(onClick = {
                tasks.filter { it.done }.forEach { TaskReminderScheduler.cancel(context, it.id) }
                save(tasks.filterNot { it.done })
            }, enabled = tasks.any { it.done }, modifier = Modifier.fillMaxWidth()) { Text("Remove completed") }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Jarvis") }
        }
    }
}
