package com.mathalarm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val level: Int = 0,   // 0 simple, 1 normal, 2 hard
    val count: Int = 3,   // problems to solve
    val tone: Int = 0,    // index into TONES
    val enabled: Boolean = true
)

val LEVELS = listOf("Simple", "Normal", "Hard")

object Store {
    private fun prefs(c: Context) = c.getSharedPreferences("alarms", Context.MODE_PRIVATE)

    fun load(c: Context): List<Alarm> {
        val arr = JSONArray(prefs(c).getString("list", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Alarm(
                id = o.getInt("id"), hour = o.getInt("h"), minute = o.getInt("m"),
                level = o.getInt("lv"), count = o.getInt("n"),
                tone = o.optInt("tn", 0), enabled = o.getBoolean("on")
            )
        }.sortedWith(compareBy({ it.hour }, { it.minute }))
    }

    fun save(c: Context, list: List<Alarm>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("h", it.hour).put("m", it.minute)
                    .put("lv", it.level).put("n", it.count).put("tn", it.tone).put("on", it.enabled)
            )
        }
        prefs(c).edit().putString("list", arr.toString()).apply()
    }

    fun get(c: Context, id: Int) = load(c).firstOrNull { it.id == id }
}
