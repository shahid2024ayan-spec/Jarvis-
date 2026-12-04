package com.openjarvis.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.openjarvis.assistant.ai.ChatMessage
import com.openjarvis.assistant.ai.OpenAiCompatibleClient
import com.openjarvis.assistant.device.LocalCommandRouter
import com.openjarvis.assistant.security.EncryptedSettings
import com.openjarvis.assistant.security.ProviderSettings
import com.openjarvis.assistant.security.NamedProviderSettings
import com.openjarvis.assistant.security.StoredChatMessage
import com.openjarvis.assistant.notifications.NotificationIntelligenceScreen
import com.openjarvis.assistant.voice.SpeechController
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.util.Locale

@Composable
fun JarvisApp(speechController: SpeechController, context: Context) {
    var page by remember { mutableStateOf("home") }
    val secureSettings = remember { EncryptedSettings(context) }
    val saved = remember { secureSettings.loadProvider() }
    var baseUrl by remember { mutableStateOf(saved?.baseUrl ?: "https://api.openai.com/v1") }
    var apiKey by remember { mutableStateOf(saved?.apiKey.orEmpty()) }
    var model by remember { mutableStateOf(saved?.model ?: "gpt-4o-mini") }
    var setupStatus by remember { mutableStateOf("API credentials are encrypted on this device.") }
    val providerTestClient = remember { OpenAiCompatibleClient() }
    val setupScope = rememberCoroutineScope()

    when (page) {
        "settings" -> ProviderSetup(
            baseUrl = baseUrl,
            onBaseUrl = { baseUrl = it },
            apiKey = apiKey,
            onApiKey = { apiKey = it },
            model = model,
            onModel = { model = it },
            status = setupStatus,
            profiles = secureSettings.loadProviderProfiles(),
            onSaveProfile = { profileName ->
                runCatching { secureSettings.saveNamedProvider(profileName, ProviderSettings(baseUrl, apiKey, model)) }
                    .onSuccess { setupStatus = "Encrypted profile saved: $profileName" }
                    .onFailure { setupStatus = "Profile save failed: ${it.message}" }
            },
            onSelectProfile = { profile ->
                baseUrl = profile.provider.baseUrl
                apiKey = profile.provider.apiKey
                model = profile.provider.model
                runCatching { secureSettings.saveProvider(baseUrl, apiKey, model) }
                    .onSuccess { setupStatus = "Profile activated: ${profile.name}" }
                    .onFailure { setupStatus = "Activation failed: ${it.message}" }
            },
            onDeleteProfile = { profile ->
                runCatching { secureSettings.deleteNamedProvider(profile.name) }
                    .onSuccess { setupStatus = "Saved profile deleted: ${profile.name}" }
                    .onFailure { setupStatus = "Profile delete failed: ${it.message}" }
            },
            onClearActiveProvider = {
                secureSettings.clearProvider()
                baseUrl = ""
                apiKey = ""
                model = ""
                setupStatus = "Active provider credentials removed from encrypted storage."
            },
            onTestProvider = {
                setupStatus = "Testing provider connection..."
                setupScope.launch {
                    runCatching { providerTestClient.complete(ProviderSettings(baseUrl, apiKey, model), listOf(ChatMessage("user", "Reply with exactly: Jarvis connection test successful"))) }
                        .onSuccess { setupStatus = "Connection successful. Model replied: " + it.take(120) }
                        .onFailure { setupStatus = "Connection test failed: " + (it.message ?: "Unknown error") }
                }
            },
            onSave = {
                if (baseUrl.isBlank() || apiKey.isBlank() || model.isBlank()) {
                    setupStatus = "Fill in the endpoint, API key and model name."
                } else {
                    runCatching { secureSettings.saveProvider(baseUrl, apiKey, model) }
                        .onSuccess { setupStatus = "Provider settings saved securely." }
                        .onFailure { setupStatus = "Could not save settings: ${it.message}" }
                }
            },
            onUseLocalEndpoint = {
                baseUrl = "http://127.0.0.1:8080/v1"
                apiKey = "local"
                model = "local-model"
                runCatching { secureSettings.saveProvider(baseUrl, apiKey, model) }
                    .onSuccess { setupStatus = "Local llama.cpp endpoint saved. Start llama-server in Termux before chatting." }
                    .onFailure { setupStatus = "Could not save local endpoint: ${it.message}" }
            },
            onBack = { page = "home" }
        )
        "chat" -> ChatScreen(
            provider = secureSettings.loadProvider(),
            onBack = { page = "home" },
            speechController = speechController,
            context = context
        )
        "memory" -> MemoryScreen(settings = secureSettings, onBack = { page = "home" })
        "tasks" -> TaskScreen(context = context, onBack = { page = "home" })
        "notifications" -> NotificationIntelligenceScreen(context = context, onBack = { page = "home" })
        "ocr" -> OcrScreen(context = context, onBack = { page = "home" })
        "pdf" -> PdfReaderScreen(context = context, onBack = { page = "home" })
        "termux" -> TermuxBridgeScreen(context = context, onBack = { page = "home" })
        "security" -> SecurityScreen(context = context, onBack = { page = "home" })
        "skills" -> CustomSkillsScreen(context = context, onBack = { page = "home" })
        else -> HomeScreen(
            onChat = { page = "chat" },
            onSettings = { page = "settings" },
            onVoice = { page = "chat" },
            onMemory = { page = "memory" },
            onTasks = { page = "tasks" },
            onNotifications = { page = "notifications" },
            onOcr = { page = "ocr" },
            onPdf = { page = "pdf" },
            onTermux = { page = "termux" },
            onSecurity = { page = "security" },
            onSkills = { page = "skills" },
            onFloating = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                } else {
                    ContextCompat.startForegroundService(context, Intent(context, FloatingAssistantService::class.java))
                }
            },
            onStopFloating = { context.stopService(Intent(context, FloatingAssistantService::class.java)) }
        )
    }
}

@Composable
private fun MemoryScreen(settings: EncryptedSettings, onBack: () -> Unit) {
    var draft by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(settings.loadMemories()) }
    var status by remember { mutableStateOf("Notes are encrypted on this device. Save only details you want Jarvis to remember.") }
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("PRIVATE MEMORY", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("Your notes, your control", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(status, color = Color(0xFF9EACC0), fontSize = 12.sp)
            OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.fillMaxWidth(), label = { Text("A preference, goal, or useful note") }, maxLines = 4)
            Button(onClick = {
                val note = draft.trim()
                if (note.isNotEmpty()) {
                    notes = (notes + note).distinct().takeLast(100)
                    runCatching { settings.saveMemories(notes) }
                        .onSuccess { draft = ""; status = "Saved securely. You can remove it below." }
                        .onFailure { status = "Save failed: ${it.message}" }
                }
            }, enabled = draft.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Save memory") }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(notes) { index, note ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2B))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(note, color = Color.White, modifier = Modifier.weight(1f))
                            Button(onClick = {
                                notes = notes.filterIndexed { i, _ -> i != index }
                                runCatching { settings.saveMemories(notes) }
                                    .onSuccess { status = "Memory removed." }
                                    .onFailure { status = "Update failed: ${it.message}" }
                            }) { Text("Remove") }
                        }
                    }
                }
            }
            Button(onClick = {
                notes = emptyList()
                runCatching { settings.clearMemories() }
                    .onSuccess { status = "All saved memory notes cleared." }
                    .onFailure { status = "Clear failed: ${it.message}" }
            }, enabled = notes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Clear all memory") }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Jarvis") }
        }
    }
}

@Composable
private fun HomeScreen(onChat: () -> Unit, onSettings: () -> Unit, onVoice: () -> Unit, onMemory: () -> Unit, onTasks: () -> Unit, onNotifications: () -> Unit, onOcr: () -> Unit, onPdf: () -> Unit, onTermux: () -> Unit, onSecurity: () -> Unit, onSkills: () -> Unit, onFloating: () -> Unit, onStopFloating: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("OPEN JARVIS", color = Color(0xFF62D9FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Your personal AI", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF13243A))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("◉", color = Color(0xFF62D9FF), fontSize = 64.sp)
                    Text("Jarvis is ready", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Configure an AI provider, then start a conversation.", color = Color(0xFFB8C7D9))
                    Button(onClick = onChat) { Text("Open AI Chat") }
                    Button(onClick = onVoice) { Text("Voice Conversation") }
                }
            }
            Text("YOUR MODULES", color = Color(0xFF8EA6C2), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            HomeFeature("AI Chat", "Connect an OpenAI-compatible model")
            HomeFeature("Secure settings", "Provider key encrypted with Android Keystore")
            HomeFeature("Voice foundation", "Manual Urdu speech recognition and speech output; always-on wake engine is still pending")
            HomeFeature("Privacy & security", "Encrypted memory, Android biometric launch lock and permission-controlled modules")
            Spacer(modifier = Modifier.weight(1f))
            Button(onClick = onMemory, modifier = Modifier.fillMaxWidth()) { Text("Private Memory & Notes") }
            Button(onClick = onTasks, modifier = Modifier.fillMaxWidth()) { Text("Personal Task Manager") }
            Button(onClick = onNotifications, modifier = Modifier.fillMaxWidth()) { Text("Notification Intelligence") }
            Button(onClick = onOcr, modifier = Modifier.fillMaxWidth()) { Text("Image Text Scanner (OCR)") }
            Button(onClick = onPdf, modifier = Modifier.fillMaxWidth()) { Text("PDF Document Reader") }
            Button(onClick = onTermux, modifier = Modifier.fillMaxWidth()) { Text("Termux / Python / Node.js Bridge") }
            Button(onClick = onSecurity, modifier = Modifier.fillMaxWidth()) { Text("Biometric Security") }
            Button(onClick = onSkills, modifier = Modifier.fillMaxWidth()) { Text("Custom Skills (confirm before run)") }
            Button(onClick = onFloating, modifier = Modifier.fillMaxWidth()) { Text("Enable Floating Jarvis (overlay permission)") }
            OutlinedButton(onClick = onStopFloating, modifier = Modifier.fillMaxWidth()) { Text("Stop Floating Jarvis") }
            Button(onClick = onSettings, modifier = Modifier.fillMaxWidth()) { Text("AI Provider Settings") }
            Text("Open Jarvis • Foundation", modifier = Modifier.align(Alignment.CenterHorizontally), color = Color(0xFF61738B), fontSize = 11.sp)
        }
    }
}

@Composable
private fun HomeFeature(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2B))
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color(0xFF91A3B9), fontSize = 12.sp)
        }
    }
}

@Composable
private fun ProviderSetup(
    baseUrl: String,
    onBaseUrl: (String) -> Unit,
    apiKey: String,
    onApiKey: (String) -> Unit,
    model: String,
    onModel: (String) -> Unit,
    status: String,
    profiles: List<NamedProviderSettings>,
    onSaveProfile: (String) -> Unit,
    onSelectProfile: (NamedProviderSettings) -> Unit,
    onDeleteProfile: (NamedProviderSettings) -> Unit,
    onClearActiveProvider: () -> Unit,
    onTestProvider: () -> Unit,
    onSave: () -> Unit,
    onUseLocalEndpoint: () -> Unit,
    onBack: () -> Unit
) {
    var profileName by remember { mutableStateOf("") }
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("AI PROVIDER", color = Color(0xFF62D9FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Connect your model", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Works with providers exposing the OpenAI Chat Completions API. API key stays encrypted locally.", color = Color(0xFFB8C7D9), fontSize = 13.sp)
            OutlinedButton(onClick = onUseLocalEndpoint, modifier = Modifier.fillMaxWidth()) { Text("Configure local llama.cpp endpoint") }
            Text("Offline setup: install llama.cpp in Termux, place a small GGUF model in your home folder, then run: llama-server -m ~/model.gguf --host 127.0.0.1 --port 8080 -c 2048. This phone needs a small quantized model; model download and first setup are manual. Keep the server running while chatting.", color = Color(0xFF91A3B9), fontSize = 12.sp)
            OutlinedTextField(baseUrl, onBaseUrl, modifier = Modifier.fillMaxWidth(), label = { Text("API Base URL") }, singleLine = true)
            OutlinedTextField(
                apiKey, onApiKey, modifier = Modifier.fillMaxWidth(),
                label = { Text("API Key (private)") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            OutlinedTextField(model, onModel, modifier = Modifier.fillMaxWidth(), label = { Text("Model ID") }, singleLine = true)
            Text(status, color = Color(0xFF8EDDB5), fontSize = 12.sp)
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Save active provider") }
            OutlinedButton(onClick = onClearActiveProvider, enabled = apiKey.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Remove active API key") }
            Button(onClick = onTestProvider, enabled = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Test provider connection") }
            OutlinedTextField(profileName, { profileName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Profile name (e.g. OpenAI / Gemini)") }, singleLine = true)
            Button(onClick = { onSaveProfile(profileName.trim()); profileName = "" }, enabled = profileName.isNotBlank() && apiKey.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Save encrypted profile") }
            if (profiles.isNotEmpty()) {
                Text("SAVED PROVIDERS", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
                profiles.forEach { profile ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onSelectProfile(profile) }, modifier = Modifier.weight(1f)) {
                            Text("${profile.name} • ${profile.provider.model}")
                        }
                        Button(onClick = { onDeleteProfile(profile) }) { Text("Delete") }
                    }
                }
            }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
            Text("Never paste your API key into chat or commit it to GitHub.", color = Color(0xFF8EA6C2), fontSize = 12.sp)
        }
    }
}

@Composable
private fun ChatScreen(
    provider: ProviderSettings?,
    onBack: () -> Unit,
    speechController: SpeechController,
    context: Context
) {
    val secureSettings = remember { EncryptedSettings(context) }
    val savedMemories = remember { secureSettings.loadMemories() }
    val memoryContext = savedMemories.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: "No user memories saved."
    val systemPrompt = "You are Open Jarvis, a helpful personal assistant. Reply naturally in Roman Urdu or English. Never claim to control the phone unless an implemented, permission-granted tool actually did it. User-approved private memory notes (context only):\n$memoryContext"
    val messages = remember {
        mutableStateListOf(ChatMessage("system", systemPrompt)).apply {
            secureSettings.loadConversation().forEach { add(ChatMessage(it.role, it.content)) }
        }
    }
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(if (provider == null) "Set up an AI provider first." else "Connected configuration loaded. Send a message.") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val client = remember { OpenAiCompatibleClient() }
    val localRouter = remember { LocalCommandRouter(context) }
    fun persistHistory() {
        runCatching {
            secureSettings.saveConversation(
                messages.filter { it.role == "user" || it.role == "assistant" }
                    .map { StoredChatMessage(it.role, it.content) }
            )
        }
    }

    fun sendMessage(text: String) {
        val prompt = text.trim()
        if (prompt.isEmpty() || busy) return
        val normalized = prompt.lowercase(Locale.ROOT)
        val rememberPrefixes = listOf("remember:", "remember that ", "yaad rakhna:", "yaad rakhna ")
        val forgetPrefixes = listOf("forget:", "forget that ", "bhool jao:", "bhool jao ")
        val rememberPrefix = rememberPrefixes.firstOrNull { normalized.startsWith(it) }
        val forgetPrefix = forgetPrefixes.firstOrNull { normalized.startsWith(it) }

        if (rememberPrefix != null) {
            val note = prompt.substring(rememberPrefix.length).trim().trimEnd('.', ' ')
            if (note.isBlank()) {
                status = "Memory text missing. Try: remember: I prefer Roman Urdu."
                return
            }
            val updated = (secureSettings.loadMemories() + note).distinct().takeLast(100)
            runCatching { secureSettings.saveMemories(updated) }
                .onSuccess {
                    val freshContext = updated.joinToString("\\n").ifBlank { "No user memories saved." }
                    messages[0] = ChatMessage("system", "You are Open Jarvis, a helpful personal assistant. Reply naturally in Roman Urdu or English. Never claim to control the phone unless an implemented, permission-granted tool actually did it. User-approved private memory notes (context only):\\n$freshContext")
                    messages.add(ChatMessage("user", prompt))
                    messages.add(ChatMessage("assistant", "Theek hai — maine ye baat encrypted memory mein save kar di. Aap Memory screen se ise dekh ya delete kar sakte hain."))
                    persistHistory()
                    input = ""
                    status = "Memory saved securely."
                }
                .onFailure { status = "Memory save failed: ${it.message}" }
            return
        }

        if (forgetPrefix != null) {
            val requested = prompt.substring(forgetPrefix.length).trim().trimEnd('.', ' ')
            if (requested.isBlank()) {
                status = "Memory text missing. Try: forget: my old preference."
                return
            }
            val old = secureSettings.loadMemories()
            val updated = old.filterNot { it.equals(requested, ignoreCase = true) }
            runCatching { secureSettings.saveMemories(updated) }
                .onSuccess {
                    val freshContext = updated.joinToString("\\n").ifBlank { "No user memories saved." }
                    messages[0] = ChatMessage("system", "You are Open Jarvis, a helpful personal assistant. Reply naturally in Roman Urdu or English. Never claim to control the phone unless an implemented, permission-granted tool actually did it. User-approved private memory notes (context only):\\n$freshContext")
                    messages.add(ChatMessage("user", prompt))
                    messages.add(ChatMessage("assistant", if (updated.size < old.size) "Theek hai — woh saved memory remove kar di." else "Exact matching memory nahi mili. Memory screen se notes check kar sakte hain."))
                    persistHistory()
                    input = ""
                    status = "Memory updated."
                }
                .onFailure { status = "Memory update failed: ${it.message}" }
            return
        }

        val offlineAnswer = localRouter.handle(prompt)
        if (offlineAnswer != null) {
            messages.add(ChatMessage("user", prompt))
            messages.add(ChatMessage("assistant", offlineAnswer))
            persistHistory()
            input = ""
            status = "Offline command completed."
            speechController.speak(offlineAnswer, Locale.US)
            return
        }
        if (provider == null) {
            status = "No AI provider configured. Offline commands still work; configure AI in settings."
            return
        }
        messages.add(ChatMessage("user", prompt))
        persistHistory()
        input = ""
        busy = true
        status = "Jarvis is thinking…"
        scope.launch {
            try {
                val requestContext = ChatContextBuilder.build(messages.toList())
                val answer = client.complete(provider, requestContext)
                messages.add(ChatMessage("assistant", answer))
                persistHistory()
                status = "Reply received."
                speechController.speak(answer, Locale.US)
            } catch (error: Exception) {
                status = error.message ?: "AI request failed. Check internet and provider settings."
                messages.add(ChatMessage("assistant", "I couldn't complete that request: $status"))
                persistHistory()
            } finally {
                busy = false
            }
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            speechController.startListening(
                locale = Locale("ur", "PK"),
                onText = { phrase -> sendMessage(phrase) },
                onStatus = { status = it }
            )
        } else status = "Microphone permission is needed for voice input."
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onBack) { Text("←") }
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    Text("JARVIS CHAT", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
                    Text(status, color = Color(0xFF9EACC0), fontSize = 11.sp)
                }
                Button(onClick = {
                    secureSettings.clearConversation()
                    messages.clear()
                    messages.add(ChatMessage("system", systemPrompt))
                    status = "Encrypted chat history cleared."
                }) { Text("Clear") }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(messages.filter { it.role != "system" }) { _, message ->
                    val isUser = message.role == "user"
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) Color(0xFF16334A) else Color(0xFF111A2B)
                        )
                    ) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Text(if (isUser) "YOU" else "JARVIS", color = Color(0xFF62D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(message.content, color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message Jarvis…") },
                    maxLines = 4
                )
                Button(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) speechController.startListening(
                            locale = Locale("ur", "PK"),
                            onText = { sendMessage(it) },
                            onStatus = { status = it }
                        ) else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    enabled = !busy,
                    modifier = Modifier.padding(start = 5.dp)
                ) { Text("🎙") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { speechController.stopListening(); status = "Voice input stopped." },
                    modifier = Modifier.weight(1f)
                ) { Text("Stop listening") }
                OutlinedButton(
                    onClick = { speechController.stopSpeaking(); status = "Voice output stopped." },
                    modifier = Modifier.weight(1f)
                ) { Text("Stop speaking") }
            }
            Button(
                onClick = { sendMessage(input) },
                enabled = !busy && input.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) { Text(if (busy) "Thinking…" else "Send message") }
        }
    }
}
