package com.sonicglass.app.online

import com.sonicglass.app.data.Song
import com.sonicglass.app.data.Source
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class OnlineException(message: String) : IOException(message)

/** A browsing category mapped to each service's own vocabulary. null = "most popular". */
data class Genre(val label: String, val jamendoTag: String?, val audiusGenre: String?)

val GENRES = listOf(
    Genre("Thịnh hành", null, null),
    Genre("Pop", "pop", "Pop"),
    Genre("Rock", "rock", "Rock"),
    Genre("Electronic", "electronic", "Electronic"),
    Genre("Hip-Hop", "hiphop", "Hip-Hop/Rap"),
    Genre("Chill", "chillout", "Lo-Fi"),
    Genre("Acoustic", "acoustic", "Acoustic"),
    Genre("Jazz", "jazz", "Jazz"),
    Genre("Cổ điển", "classical", "Classical"),
)

private const val APP_NAME = "SonicGlass"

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
            if (code !in 200..299) throw OnlineException("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

/** Pure JSON-to-Song parsing (unit-tested). */
object OnlineParsers {

    fun parseJamendo(body: String): List<Song> {
        val root = JSONObject(body)
        val headers = root.optJSONObject("headers")
        if (headers != null && headers.optString("status") != "success") {
            throw OnlineException(headers.optString("error_message").ifBlank { "Jamendo trả về lỗi" })
        }
        val arr = root.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<Song>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            val audio = o.optString("audio")
            if (id.isBlank() || audio.isBlank()) continue
            out.add(
                Song(
                    key = "jamendo:$id",
                    title = o.optString("name").ifBlank { "Không có tiêu đề" },
                    artist = o.optString("artist_name").ifBlank { "Nghệ sĩ không rõ" },
                    album = o.optString("album_name").ifBlank { "Single" },
                    albumId = 0L,
                    track = 0,
                    durationMs = o.optLong("duration") * 1000L,
                    dateAddedSec = 0L,
                    uriString = audio,
                    path = null,
                    source = Source.JAMENDO,
                    artworkUrl = o.optString("image").ifBlank { o.optString("album_image") }.ifBlank { null },
                    licenseUrl = o.optString("license_ccurl").ifBlank { null },
                    shareUrl = o.optString("shareurl").ifBlank { null },
                )
            )
        }
        return out
    }

    fun parseAudius(body: String, apiKey: String, baseUrl: String = AudiusApi.BASE): List<Song> {
        val root = JSONObject(body)
        val arr = root.optJSONArray("data") ?: return emptyList()
        val out = ArrayList<Song>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank()) continue
            if (o.optBoolean("is_delete", false) || o.optBoolean("is_unlisted", false)) continue
            if (!o.optBoolean("is_streamable", true)) continue
            val access = o.optJSONObject("access")
            if (access != null && !access.optBoolean("stream", true)) continue
            val artwork = o.optJSONObject("artwork")
            val art = artwork?.let {
                it.optString("480x480").ifBlank { it.optString("1000x1000") }.ifBlank { it.optString("150x150") }
            }?.ifBlank { null }
            val permalink = o.optString("permalink")
            var stream = "$baseUrl/tracks/${enc(id)}/stream?app_name=$APP_NAME"
            if (apiKey.isNotBlank()) stream += "&api_key=${enc(apiKey)}"
            out.add(
                Song(
                    key = "audius:$id",
                    title = o.optString("title").ifBlank { "Không có tiêu đề" },
                    artist = o.optJSONObject("user")?.optString("name")?.ifBlank { null } ?: "Nghệ sĩ không rõ",
                    album = o.optString("genre").ifBlank { "Audius" },
                    albumId = 0L,
                    track = 0,
                    durationMs = o.optLong("duration") * 1000L,
                    dateAddedSec = 0L,
                    uriString = stream,
                    path = null,
                    source = Source.AUDIUS,
                    artworkUrl = art,
                    licenseUrl = null,
                    shareUrl = if (permalink.isNotBlank()) "https://audius.co$permalink" else null,
                )
            )
        }
        return out
    }
}

object JamendoApi {
    private const val BASE = "https://api.jamendo.com/v3.0/tracks/"

    private fun base(clientId: String, limit: Int): String =
        BASE + "?client_id=${enc(clientId)}&format=json&limit=$limit&imagesize=300&audioformat=mp32"

    fun trending(clientId: String, tag: String?, limit: Int = 30): List<Song> {
        var url = base(clientId, limit) + "&order=popularity_week"
        if (tag != null) url += "&tags=${enc(tag)}"
        return OnlineParsers.parseJamendo(Http.get(url))
    }

    fun search(clientId: String, query: String, limit: Int = 20): List<Song> =
        OnlineParsers.parseJamendo(Http.get(base(clientId, limit) + "&search=${enc(query)}"))
}

object AudiusApi {
    const val BASE = "https://api.audius.co/v1"

    private fun auth(apiKey: String) = if (apiKey.isBlank()) "" else "&api_key=${enc(apiKey)}"

    fun trending(apiKey: String, genre: String?, limit: Int = 30): List<Song> {
        var url = "$BASE/tracks/trending?time=week&limit=$limit&app_name=$APP_NAME" + auth(apiKey)
        if (genre != null) url += "&genre=${enc(genre)}"
        return OnlineParsers.parseAudius(Http.get(url), apiKey)
    }

    fun search(apiKey: String, query: String, limit: Int = 20): List<Song> =
        OnlineParsers.parseAudius(
            Http.get("$BASE/tracks/search?query=${enc(query)}&limit=$limit&app_name=$APP_NAME" + auth(apiKey)),
            apiKey,
        )
}
