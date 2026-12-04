package com.openjarvis.assistant

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openjarvis.assistant.device.LocalCommandRouter

@Composable
fun CustomSkillsScreen(context: Context, onBack: () -> Unit) {
    val store = remember { CustomSkillStore(context) }
    var skills by remember { mutableStateOf(store.load()) }
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<JarvisSkill?>(null) }
    var status by remember { mutableStateOf("Create a personal shortcut. It runs only after you tap Run and confirm.") }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("CUSTOM SKILLS", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("Your commands, your control", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("A skill maps a phrase to an existing safe Jarvis command. It cannot run arbitrary shell scripts, send messages, make calls, or silently change protected settings.", color = Color(0xFFB8C7D9), fontSize = 12.sp)
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Skill name") }, singleLine = true)
            OutlinedTextField(trigger, { trigger = it }, Modifier.fillMaxWidth(), label = { Text("Trigger phrase") }, singleLine = true)
            OutlinedTextField(action, { action = it }, Modifier.fillMaxWidth(), label = { Text("Jarvis command to run (e.g. open youtube)") }, minLines = 2, maxLines = 3)
            Button(onClick = {
                val n = name.trim(); val t = trigger.trim().lowercase(); val a = action.trim()
                if (n.isBlank() || t.isBlank() || a.isBlank()) status = "Fill all three fields."
                else if (t == a.lowercase()) status = "Trigger and action must be different."
                else if (skills.any { it.trigger == t }) status = "That trigger phrase already exists."
                else {
                    val updated = skills + JarvisSkill(System.currentTimeMillis(), n, t, a)
                    runCatching { store.save(updated) }
                        .onSuccess { skills = updated; name = ""; trigger = ""; action = ""; status = "Skill saved on this device." }
                        .onFailure { status = "Could not save skill: ${it.message}" }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Save custom skill") }
            Text(status, color = Color(0xFF8EDDB5), fontSize = 12.sp)
            Text("SAVED SKILLS", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(skills, key = { it.id }) { skill ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2B))) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(skill.name, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("When you say/type: ${skill.trigger}", color = Color(0xFFB8C7D9), fontSize = 12.sp)
                            Text("Run: ${skill.action}", color = Color(0xFF91A3B9), fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { pending = skill }) { Text("Run") }
                                OutlinedButton(onClick = {
                                    val updated = skills.filterNot { it.id == skill.id }
                                    runCatching { store.save(updated) }
                                        .onSuccess { skills = updated; status = "Skill deleted." }
                                        .onFailure { status = "Delete failed: ${it.message}" }
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Jarvis") }
        }
    }
    pending?.let { skill ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Run ${skill.name}?") },
            text = { Text("Jarvis will execute this command: ${skill.action}") },
            confirmButton = {
                TextButton(onClick = {
                    val result = LocalCommandRouter(context).handle(skill.action)
                    status = result ?: "This command is not supported by the local command router."
                    pending = null
                }) { Text("Confirm and run") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } }
        )
    }
}