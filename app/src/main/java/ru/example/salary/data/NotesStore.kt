package ru.example.salary.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Личная заметка: текст и время сохранения (мс). */
data class Note(val id: Long, val text: String, val time: Long)

/** Хранилище заметок в SharedPreferences, JSON-массив. */
class NotesStore(context: Context) {
    private val prefs = context.getSharedPreferences("notes", Context.MODE_PRIVATE)

    fun load(): List<Note> = try {
        val arr = JSONArray(prefs.getString(KEY, "[]") ?: "[]")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Note(o.getLong("id"), o.getString("text"), o.getLong("time"))
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun save(notes: List<Note>) {
        val arr = JSONArray()
        notes.forEach { arr.put(JSONObject().put("id", it.id).put("text", it.text).put("time", it.time)) }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private companion object {
        const val KEY = "items"
    }
}
