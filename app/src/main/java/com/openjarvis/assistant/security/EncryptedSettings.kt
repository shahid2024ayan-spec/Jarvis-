package com.openjarvis.assistant.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps provider credentials encrypted at rest using an Android Keystore AES key.
 * API keys are never embedded in source or BuildConfig.
 */
class EncryptedSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("jarvis_secure_settings", Context.MODE_PRIVATE)
    private val alias = "open_jarvis_settings_aes_v1"

    fun saveProvider(baseUrl: String, apiKey: String, model: String) {
        val payload = JSONObject()
            .put("baseUrl", baseUrl.trim().trimEnd('/'))
            .put("apiKey", apiKey.trim())
            .put("model", model.trim())
            .toString()
        val encrypted = encrypt(payload.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString("provider_blob", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    fun loadProvider(): ProviderSettings? {
        val blob = prefs.getString("provider_blob", null) ?: return null
        return runCatching {
            val raw = Base64.decode(blob, Base64.NO_WRAP)
            val json = JSONObject(String(decrypt(raw), Charsets.UTF_8))
            ProviderSettings(
                baseUrl = json.optString("baseUrl"),
                apiKey = json.optString("apiKey"),
                model = json.optString("model")
            )
        }.getOrNull()
    }

    /** Remove the active encrypted provider credential without touching saved named profiles. */
    fun clearProvider() {
        prefs.edit().remove("provider_blob").apply()
    }

    /** Store named provider configurations inside the same encrypted Keystore envelope. */
    fun saveNamedProvider(name: String, provider: ProviderSettings) {
        val safeName = name.trim().take(48)
        require(safeName.isNotBlank()) { "Profile name cannot be empty." }
        val profiles = loadProviderProfiles().filterNot { it.name.equals(safeName, ignoreCase = true) }.toMutableList()
        profiles.add(NamedProviderSettings(safeName, provider))
        val array = org.json.JSONArray()
        profiles.takeLast(20).forEach { profile ->
            array.put(JSONObject().put("name", profile.name)
                .put("baseUrl", profile.provider.baseUrl)
                .put("apiKey", profile.provider.apiKey)
                .put("model", profile.provider.model))
        }
        val encrypted = encrypt(array.toString().toByteArray(Charsets.UTF_8))
        prefs.edit().putString("provider_profiles_blob", Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    fun loadProviderProfiles(): List<NamedProviderSettings> {
        val blob = prefs.getString("provider_profiles_blob", null) ?: return emptyList()
        return runCatching {
            val array = org.json.JSONArray(String(decrypt(Base64.decode(blob, Base64.NO_WRAP)), Charsets.UTF_8))
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val name = item.optString("name").trim()
                val base = item.optString("baseUrl").trim()
                val key = item.optString("apiKey")
                val model = item.optString("model").trim()
                if (name.isBlank() || base.isBlank() || model.isBlank()) null
                else NamedProviderSettings(name, ProviderSettings(base, key, model))
            }
        }.getOrDefault(emptyList())
    }

    fun deleteNamedProvider(name: String): Boolean {
        val existing = loadProviderProfiles()
        val remaining = existing.filterNot { it.name.equals(name, ignoreCase = true) }
        if (remaining.size == existing.size) return false
        if (remaining.isEmpty()) {
            prefs.edit().remove("provider_profiles_blob").apply()
        } else {
            val array = org.json.JSONArray()
            remaining.forEach { profile ->
                array.put(JSONObject().put("name", profile.name)
                    .put("baseUrl", profile.provider.baseUrl)
                    .put("apiKey", profile.provider.apiKey)
                    .put("model", profile.provider.model))
            }
            val encrypted = encrypt(array.toString().toByteArray(Charsets.UTF_8))
            prefs.edit().putString("provider_profiles_blob", Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
        }
        return true
    }

    fun activateProviderProfile(name: String): Boolean {
        val profile = loadProviderProfiles().firstOrNull { it.name.equals(name, ignoreCase = true) } ?: return false
        saveProvider(profile.provider.baseUrl, profile.provider.apiKey, profile.provider.model)
        return true
    }

    /** Persist recent user/assistant turns encrypted with the same Keystore-backed key. */
    fun saveConversation(messages: List<StoredChatMessage>) {
        val array = org.json.JSONArray()
        messages.filter { it.role == "user" || it.role == "assistant" }
            .takeLast(120)
            .forEach { array.put(JSONObject().put("role", it.role).put("content", it.content)) }
        val encrypted = encrypt(array.toString().toByteArray(Charsets.UTF_8))
        prefs.edit().putString("conversation_blob", Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    fun loadConversation(): List<StoredChatMessage> {
        val blob = prefs.getString("conversation_blob", null) ?: return emptyList()
        return runCatching {
            val array = org.json.JSONArray(String(decrypt(Base64.decode(blob, Base64.NO_WRAP)), Charsets.UTF_8))
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val role = item.optString("role")
                val text = item.optString("content")
                if ((role == "user" || role == "assistant") && text.isNotBlank()) {
                    StoredChatMessage(role, text)
                } else null
            }
        }.getOrDefault(emptyList())
    }

    fun clearConversation() {
        prefs.edit().remove("conversation_blob").apply()
    }

    /** Private, user-managed memory notes encrypted with the device Keystore key. */
    fun saveMemories(items: List<String>) {
        val array = org.json.JSONArray()
        items.map { it.trim() }.filter { it.isNotEmpty() }.distinct().takeLast(100)
            .forEach { array.put(it) }
        val encrypted = encrypt(array.toString().toByteArray(Charsets.UTF_8))
        prefs.edit().putString("memory_blob", Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    fun loadMemories(): List<String> {
        val blob = prefs.getString("memory_blob", null) ?: return emptyList()
        return runCatching {
            val array = org.json.JSONArray(String(decrypt(Base64.decode(blob, Base64.NO_WRAP)), Charsets.UTF_8))
            (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
    }

    fun clearMemories() {
        prefs.edit().remove("memory_blob").apply()
    }

    private fun encrypt(data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(data)
        return iv + ciphertext
    }

    private fun decrypt(data: ByteArray): ByteArray {
        require(data.size > 12) { "Encrypted provider settings are invalid." }
        val iv = data.copyOfRange(0, 12)
        val ciphertext = data.copyOfRange(12, data.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}

data class ProviderSettings(
    val baseUrl: String,
    val apiKey: String,
    val model: String
)

data class StoredChatMessage(
    val role: String,
    val content: String
)

data class NamedProviderSettings(val name: String, val provider: ProviderSettings)
