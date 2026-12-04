package com.openjarvis.assistant

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BiometricLockScreen(onUnlock: () -> Unit, onExit: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("OPEN JARVIS LOCKED", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("Authenticate to continue", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Use fingerprint, supported biometric, or your device screen lock.", color = Color(0xFFB8C7D9))
            Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth()) { Text("Unlock Jarvis") }
            OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text("Exit") }
        }
    }
}

@Composable
fun SecurityScreen(context: Context, onBack: () -> Unit) {
    val prefs = remember { context.getSharedPreferences("jarvis_security", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("biometric_lock_enabled", false)) }
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val availability = remember { BiometricManager.from(context).canAuthenticate(authenticators) }
    val ready = availability == BiometricManager.BIOMETRIC_SUCCESS
    var status by remember { mutableStateOf(if (ready) "Authentication is available." else "Set a screen lock or supported biometric in Android Settings. Code: $availability") }
    Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("SECURITY", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("Biometric app lock", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Android handles fingerprint/device credential. Jarvis never reads or stores biometric data.", color = Color(0xFFB8C7D9), fontSize = 13.sp)
            Text(if (enabled) "Status: Enabled" else "Status: Disabled", color = Color.White)
            Button(onClick = {
                if (!ready && !enabled) status = "Authentication is not configured. Set a PIN, pattern or password first."
                else {
                    enabled = !enabled
                    prefs.edit().putBoolean("biometric_lock_enabled", enabled).apply()
                    status = if (enabled) "Lock enabled. It will be required the next time Jarvis starts." else "Lock disabled."
                }
            }, enabled = ready || enabled, modifier = Modifier.fillMaxWidth()) { Text(if (enabled) "Disable app lock" else "Enable app lock") }
            Text(status, color = Color(0xFF8EDDB5), fontSize = 12.sp)
            Text("This first version enforces the lock at app launch, not every return from background.", color = Color(0xFF91A3B9), fontSize = 12.sp)
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Jarvis") }
        }
    }
}