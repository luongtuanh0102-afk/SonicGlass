package com.sonicglass.app.online

import com.sonicglass.app.data.Song
import com.sonicglass.app.data.Source
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class OnlineException(message: String) : IOException(message)

/**
 * A browsing category. [query] is the search seed; null means "what is popular right now".
 * Providers map it to their own vocabulary.
 */
data class Genre(val label: String, val query: String?)

val GENRES = listOf(
    Genre("Thịnh hành", null),
    Genre("V-Pop", "nhạc việt nam V-Pop hay nhất"),
    Genre("Rap Việt", "rap việt"),
    Genre("Indie", "indie việt"),
    Genre("Ballad", "ballad việt nam"),
    Genre("Lofi", "lofi chill việt"),
    Genre("US-UK", "US UK pop hits"),
    Genre("K-Pop", "kpop"),
    Genre("EDM", "EDM"),
)

internal fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

internal object Http {
    fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 12_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("User-Agent", "SonicGlass/1.0 (Android)")
            conn.setRequestProperty("Accept", "application/json")
            val code = conn.responseCode
            if (code !in 200..299) {
                val detail = runCatching {
                    conn.errorStream?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                throw OnlineException(OnlineParsers.errorMessage(detail) ?: "HTTP $code")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

/** Pure JSON-to-Song parsing (unit-tested). */
object OnlineParsers {

    /** Message of a Google API error body ({"error":{"message":...}}), or null if there is none. */
    fun errorMessage(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return try {
            JSONObject(body).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (e: JSONException) {
            null
        }
    }

    private fun throwIfError(root: JSONObject) {
        root.optJSONObject("error")?.let {
            throw OnlineException(it.optString("message").ifBlank { "YouTube trả về lỗi" })
        }
    }

    /** Video ids from a YouTube `search.list` response, in the order returned. */
    fun parseYouTubeSearchIds(body: String): List<String> {
        val root = JSONObject(body)
        throwIfError(root)
        val arr = root.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val id = arr.optJSONObject(i)?.optJSONObject("id")?.optString("videoId").orEmpty()
            if (id.isNotBlank()) out.add(id)
        }
        return out
    }

    /**
     * Songs from a YouTube `videos.list` response (parts snippet, contentDetails, status).
     * Videos that cannot be embedded and live streams are dropped, because the app plays
     * YouTube only through YouTube's own embedded player.
     */
    fun parseYouTubeVideos(body: String): List<Song> {
        val root = JSONObject(body)
        throwIfError(root)
        val arr = root.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<Song>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank()) continue
            val snippet = o.optJSONObject("snippet") ?: continue
            val status = o.optJSONObject("status")
            if (status != null && !status.optBoolean("embeddable", true)) continue
            if (snippet.optString("liveBroadcastContent", "none") != "none") continue
            val thumbs = snippet.optJSONObject("thumbnails")
            val art = listOf("high", "medium", "default")
                .firstNotNullOfOrNull { size -> thumbs?.optJSONObject(size)?.optString("url")?.takeIf { it.isNotBlank() } }
            val watch = "https://www.youtube.com/watch?v=$id"
            out.add(
                Song(
                    key = "youtube:$id",
                    title = snippet.optString("title").ifBlank { "Không có tiêu đề" },
                    artist = snippet.optString("channelTitle").removeSuffix(" - Topic").ifBlank { "Nghệ sĩ không rõ" },
                    album = "YouTube",
                    albumId = 0L,
                    track = 0,
                    durationMs = parseIsoDuration(o.optJSONObject("contentDetails")?.optString("duration")),
                    dateAddedSec = 0L,
                    uriString = watch,
                    path = null,
                    source = Source.YOUTUBE,
                    artworkUrl = art,
                    licenseUrl = null,
                    shareUrl = watch,
                )
            )
        }
        return out
    }

    private val isoDuration = Regex("^P(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?)?$")

    /** ISO 8601 duration such as PT3M45S or PT1H2M3S, in milliseconds; 0 if it cannot be read. */
    fun parseIsoDuration(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        val m = isoDuration.matchEntire(iso) ?: return 0L
        fun part(i: Int): Long = m.groupValues[i].toLongOrNull() ?: 0L
        return (((part(1) * 24 + part(2)) * 60 + part(3)) * 60 + part(4)) * 1000L
    }
}

/** YouTube Data API v3. The key is supplied by the user at run time and is never part of the app. */
object YouTubeApi {
    private const val BASE = "https://www.googleapis.com/youtube/v3"
    private const val PARTS = "snippet,contentDetails,status"

    /** Most popular music videos in Vietnam. */
    fun trending(apiKey: String, limit: Int): List<Song> =
        OnlineParsers.parseYouTubeVideos(
            Http.get(
                "$BASE/videos?part=$PARTS&chart=mostPopular&videoCategoryId=10&regionCode=VN" +
                    "&maxResults=$limit&key=${enc(apiKey)}"
            )
        )

    fun search(apiKey: String, query: String, limit: Int): List<Song> {
        val ids = OnlineParsers.parseYouTubeSearchIds(
            Http.get(
                "$BASE/search?part=snippet&type=video&videoCategoryId=10&videoEmbeddable=true" +
                    "&regionCode=VN&relevanceLanguage=vi&maxResults=$limit" +
                    "&q=${enc(query)}&key=${enc(apiKey)}"
            )
        )
        if (ids.isEmpty()) return emptyList()
        val songs = OnlineParsers.parseYouTubeVideos(
            Http.get("$BASE/videos?part=$PARTS&id=${enc(ids.joinToString(","))}&key=${enc(apiKey)}")
        )
        // videos.list does not keep the order of the ids, so restore the search ranking.
        val rank = ids.withIndex().associate { it.value to it.index }
        return songs.sortedBy { rank[it.key.substringAfter(':')] ?: Int.MAX_VALUE }
    }
}
