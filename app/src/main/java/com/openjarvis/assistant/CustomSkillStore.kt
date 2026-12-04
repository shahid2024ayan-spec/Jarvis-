package com.openjarvis.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class JarvisSkill(val id: Long, val name: String, val trigger: String, val action: String)

class CustomSkillStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_custom_skills", Context.MODE_PRIVATE)

    fun load(): List<JarvisSkill> {
        val array = runCatching { JSONArray(prefs.getString("skills", "[]")) }.getOrElse { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            runCatching {
                val item = array.getJSONObject(index)
                JarvisSkill(item.getLong("id"), item.getString("name"), item.getString("trigger"), item.getString("action"))
            }.getOrNull()
        }
    }

    fun save(skills: List<JarvisSkill>) {
        val array = JSONArray()
        skills.take(100).forEach { skill ->
            array.put(JSONObject().put("id", skill.id).put("name", skill.name)
                .put("trigger", skill.trigger.trim().lowercase()).put("action", skill.action.trim()))
        }
        check(prefs.edit().putString("skills", array.toString()).commit()) { "Could not save custom skills" }
    }
}