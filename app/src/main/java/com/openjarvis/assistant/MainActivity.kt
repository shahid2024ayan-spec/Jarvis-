package com.openjarvis.assistant

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.openjarvis.assistant.voice.SpeechController

class MainActivity : FragmentActivity() {
    private lateinit var speechController: SpeechController
    private var unlocked by mutableStateOf(false)
    private val lockPrefs by lazy { getSharedPreferences("jarvis_security", MODE_PRIVATE) }
    private val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    private var hasEnteredForeground = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speechController = SpeechController(this)
        unlocked = !lockPrefs.getBoolean("biometric_lock_enabled", false)
        setContent {
            JarvisTheme {
                if (unlocked) JarvisApp(speechController, this)
                else BiometricLockScreen(onUnlock = { authenticate() }, onExit = { finish() })
            }
        }
        if (!unlocked) authenticate()
    }

    override fun onStart() {
        super.onStart()
        if (hasEnteredForeground && lockPrefs.getBoolean("biometric_lock_enabled", false)) {
            unlocked = false
            authenticate()
        }
        hasEnteredForeground = true
    }

    override fun onStop() {
        if (lockPrefs.getBoolean("biometric_lock_enabled", false)) unlocked = false
        super.onStop()
    }

    private fun authenticate() {
        if (BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) return
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlocked = true
                }
            })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Open Jarvis")
            .setSubtitle("Authenticate to access your private assistant")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    override fun onDestroy() {
        if (::speechController.isInitialized) speechController.release()
        super.onDestroy()
    }
}

@Composable
private fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF62D9FF), secondary = Color(0xFF8B9DFF),
        background = Color(0xFF080D18), surface = Color(0xFF111A2B)
    ), content = content)
}
