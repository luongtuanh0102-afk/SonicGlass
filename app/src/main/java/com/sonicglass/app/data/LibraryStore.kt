package com.sonicglass.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.media3.common.Player
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Pure JSON (de)serialisation, separated from Android storage so it can be unit-tested. */
object StoreCodec {

    private fun keyOf(value: Any?): String? = when (value) {
        is Number -> "local:${value.toLong()}"   // data saved by the first test build used plain numbers
        is String -> value.takeIf { it.isNotBlank() }
        else -> null
    }

    fun encodeStrings(values: Collection<String>): String = JSONArray(values).toString()

    fun decodeStrings(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { keyOf(arr.get(it)) }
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
                    .put("songs", JSONArray(p.songKeys))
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
                val keys = if (s == null) emptyList() else (0 until s.length()).mapNotNull { keyOf(s.get(it)) }
                Playlist(o.getLong("id"), o.getString("name"), keys)
            }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    /** Online tracks must be stored with their metadata, because they cannot be looked up in MediaStore. */
    fun encodeSongs(songs: Collection<Song>): String {
        val arr = JSONArray()
        songs.forEach { s ->
            arr.put(
                JSONObject()
                    .put("key", s.key)
                    .put("title", s.title)
                    .put("artist", s.artist)
                    .put("album", s.album)
                    .put("duration", s.durationMs)
                    .put("uri", s.uriString)
                    .put("source", s.source.name)
                    .put("art", s.artworkUrl ?: "")
                    .put("license", s.licenseUrl ?: "")
                    .put("share", s.shareUrl ?: "")
            )
        }
        return arr.toString()
    }

    fun decodeSongs(json: String?): List<Song> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val source = Source.entries.firstOrNull { it.name == o.optString("source") } ?: return@mapNotNull null
                val uri = o.optString("uri")
                if (source == Source.LOCAL || uri.isBlank()) return@mapNotNull null
                Song(
                    key = o.getString("key"),
                    title = o.optString("title"),
                    artist = o.optString("artist"),
                    album = o.optString("album"),
                    albumId = 0L,
                    track = 0,
                    durationMs = o.optLong("duration"),
                    dateAddedSec = 0L,
                    uriString = uri,
                    path = null,
                    source = source,
                    artworkUrl = o.optString("art").ifBlank { null },
                    licenseUrl = o.optString("license").ifBlank { null },
                    shareUrl = o.optString("share").ifBlank { null },
                )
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

    fun favorites(): Set<String> = StoreCodec.decodeStrings(prefs.getString(KEY_FAVORITES, null)).toSet()
    fun saveFavorites(v: Set<String>) = prefs.edit().putString(KEY_FAVORITES, StoreCodec.encodeStrings(v)).apply()

    fun recents(): List<String> = StoreCodec.decodeStrings(prefs.getString(KEY_RECENTS, null))
    fun saveRecents(v: List<String>) = prefs.edit().putString(KEY_RECENTS, StoreCodec.encodeStrings(v)).apply()

    fun playlists(): List<Playlist> = StoreCodec.decodePlaylists(prefs.getString(KEY_PLAYLISTS, null))
    fun savePlaylists(v: List<Playlist>) =
        prefs.edit().putString(KEY_PLAYLISTS, StoreCodec.encodePlaylists(v)).apply()

    fun remoteSongs(): List<Song> = StoreCodec.decodeSongs(prefs.getString(KEY_REMOTE, null))
    fun saveRemoteSongs(v: Collection<Song>) = prefs.edit().putString(KEY_REMOTE, StoreCodec.encodeSongs(v)).apply()

    fun sortOrder(): SortOrder = SortOrder.fromKey(prefs.getString(KEY_SORT, null))
    fun saveSortOrder(v: SortOrder) = prefs.edit().putString(KEY_SORT, v.key).apply()

    fun shuffle(): Boolean = prefs.getBoolean(KEY_SHUFFLE, false)
    fun saveShuffle(v: Boolean) = prefs.edit().putBoolean(KEY_SHUFFLE, v).apply()

    fun repeatMode(): Int = prefs.getInt(KEY_REPEAT, Player.REPEAT_MODE_OFF)
    fun saveRepeatMode(v: Int) = prefs.edit().putInt(KEY_REPEAT, v).apply()

    fun jamendoClientId(): String = prefs.getString(KEY_JAMENDO, "") ?: ""
    fun saveJamendoClientId(v: String) = prefs.edit().putString(KEY_JAMENDO, v.trim()).apply()

    fun audiusApiKey(): String = prefs.getString(KEY_AUDIUS, "") ?: ""
    fun saveAudiusApiKey(v: String) = prefs.edit().putString(KEY_AUDIUS, v.trim()).apply()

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
        const val KEY_REMOTE = "remote_songs"
        const val KEY_SORT = "sort"
        const val KEY_SHUFFLE = "shuffle"
        const val KEY_REPEAT = "repeat"
        const val KEY_JAMENDO = "jamendo_client_id"
        const val KEY_AUDIUS = "audius_api_key"
        const val KEY_ASKED_NOTIF = "asked_notifications"
    }
}
