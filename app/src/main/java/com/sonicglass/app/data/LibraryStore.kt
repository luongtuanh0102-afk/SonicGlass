package com.sonicglass.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.media3.common.Player
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Pure JSON (de)serialisation, separated from Android storage so it can be unit-tested. */
object StoreCodec {
    fun encodeLongs(values: Collection<Long>): String = JSONArray(values).toString()

    fun decodeLongs(json: String?): List<Long> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getLong(it) }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    fun encodePlaylists(playlists: List<Playlist>): String {
        val arr = JSONArray()
        playlists.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("songs", JSONArray(p.songIds))
            )
        }
        return arr.toString()
    }

    fun decodePlaylists(json: String?): List<Playlist> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val s = o.optJSONArray("songs")
                val ids = if (s == null) emptyList() else (0 until s.length()).map { s.getLong(it) }
                Playlist(o.getLong("id"), o.getString("name"), ids)
            }
        } catch (e: JSONException) {
            emptyList()
        }
    }
}

/** Persistent settings, favorites, recents and playlists (SharedPreferences, app-private). */
class LibraryStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("sonicglass", Context.MODE_PRIVATE)

    fun favorites(): Set<Long> = StoreCodec.decodeLongs(prefs.getString(KEY_FAVORITES, null)).toSet()
    fun saveFavorites(v: Set<Long>) = prefs.edit().putString(KEY_FAVORITES, StoreCodec.encodeLongs(v)).apply()

    fun recents(): List<Long> = StoreCodec.decodeLongs(prefs.getString(KEY_RECENTS, null))
    fun saveRecents(v: List<Long>) = prefs.edit().putString(KEY_RECENTS, StoreCodec.encodeLongs(v)).apply()

    fun playlists(): List<Playlist> = StoreCodec.decodePlaylists(prefs.getString(KEY_PLAYLISTS, null))
    fun savePlaylists(v: List<Playlist>) =
        prefs.edit().putString(KEY_PLAYLISTS, StoreCodec.encodePlaylists(v)).apply()

    fun sortOrder(): SortOrder = SortOrder.fromKey(prefs.getString(KEY_SORT, null))
    fun saveSortOrder(v: SortOrder) = prefs.edit().putString(KEY_SORT, v.key).apply()

    fun shuffle(): Boolean = prefs.getBoolean(KEY_SHUFFLE, false)
    fun saveShuffle(v: Boolean) = prefs.edit().putBoolean(KEY_SHUFFLE, v).apply()

    fun repeatMode(): Int = prefs.getInt(KEY_REPEAT, Player.REPEAT_MODE_OFF)
    fun saveRepeatMode(v: Int) = prefs.edit().putInt(KEY_REPEAT, v).apply()

    /** True only the first time it is called after install (used to ask for notification permission once). */
    fun consumeNotificationAsk(): Boolean {
        if (prefs.getBoolean(KEY_ASKED_NOTIF, false)) return false
        prefs.edit().putBoolean(KEY_ASKED_NOTIF, true).apply()
        return true
    }

    private companion object {
        const val KEY_FAVORITES = "favorites"
        const val KEY_RECENTS = "recents"
        const val KEY_PLAYLISTS = "playlists"
        const val KEY_SORT = "sort"
        const val KEY_SHUFFLE = "shuffle"
        const val KEY_REPEAT = "repeat"
        const val KEY_ASKED_NOTIF = "asked_notifications"
    }
}
