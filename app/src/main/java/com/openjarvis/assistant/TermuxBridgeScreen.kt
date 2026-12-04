package com.openjarvis.assistant

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

/** Explicit, user-triggered bridge to Termux RUN_COMMAND. */
@Composable
fun TermuxBridgeScreen(context: Context, onBack: () -> Unit) {
    var command by remember { mutableStateOf("python --version") }
    var status by remember { mutableStateOf("Requires Termux, RUN_COMMAND permission, and allow-external-apps=true.") }

    fun runInTermux() {
        try {
            if (context.packageManager.getLaunchIntentForPackage("com.termux") == null) {
                status = "Termux not found. Install it from its official GitHub/F-Droid source."
                return
            }
            val intent = Intent("com.termux.RUN_COMMAND").apply {
                setClassName("com.termux", "com.termux.app.RunCommandService")
                putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-lc", command.trim()))
                putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
                putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
                putExtra("com.termux.RUN_COMMAND_COMMAND_LABEL", "Jarvis user command")
                putExtra("com.termux.RUN_COMMAND_COMMAND_DESCRIPTION", "User-entered command started from Open Jarvis.")
            }
            context.startService(intent)
            status = "Command sent. Check the Termux terminal/notification for output."
        } catch (e: SecurityException) {
            status = "Permission denied. Allow 'Run commands in Termux environment' for Open Jarvis, and enable allow-external-apps in Termux."
        } catch (e: Exception) {
            status = "Termux error: ${e.localizedMessage ?: "unknown error"}"
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) runInTermux() else status = "RUN_COMMAND permission was not granted."
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("TERMUX BRIDGE", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("Run a command you choose", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Jarvis sends only the command you type after you press Run. It opens a visible Termux session and does not run hidden scripts or read Termux files.", color = Color(0xFFB8C7D9), fontSize = 13.sp)
            OutlinedTextField(command, { command = it }, Modifier.fillMaxWidth(), label = { Text("Termux command") }, minLines = 3, maxLines = 6)
            Button(onClick = {
                if (command.isBlank()) status = "Enter a command first."
                else if (ContextCompat.checkSelfPermission(context, "com.termux.permission.RUN_COMMAND") == PackageManager.PERMISSION_GRANTED) runInTermux()
                else permission.launch("com.termux.permission.RUN_COMMAND")
            }, enabled = command.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Run in Termux") }
            OutlinedButton(onClick = {
                val launch = context.packageManager.getLaunchIntentForPackage("com.termux")
                if (launch != null) context.startActivity(launch) else status = "Termux is not installed."
            }, modifier = Modifier.fillMaxWidth()) { Text("Open Termux") }
            Text(status, color = Color(0xFF8EDDB5), fontSize = 12.sp)
            Text("One-time setup", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("1. In Termux edit ~/.termux/termux.properties\n2. Add: allow-external-apps = true\n3. Restart Termux.\n4. Android Settings → Apps → Open Jarvis → Permissions: allow 'Run commands in Termux environment'.\n5. Return here. Run trusted commands only.", color = Color(0xFFB8C7D9), fontSize = 12.sp)
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Jarvis") }
        }
    }
}