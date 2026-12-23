package com.sonicglass.app.online

import com.sonicglass.app.data.Song
import com.sonicglass.app.data.Source
import org.json.JSONException
import org.json.JSONObject
import java.net.URI

/** A music link the user pasted, recognized and normalized. No network involved. */
data class ResolvedLink(
    val source: Source,
    /** Part of the song key after the service prefix, e.g. "track:<id>" or a YouTube video id. */
    val id: String,
    /** Human-facing page of the item; also used for oEmbed and sharing. */
    val canonicalUrl: String,
    /** "track", "album", "playlist", "song", "episode", ... */
    val kind: String,
) {
    val key: String
        get() = when (source) {
            Source.YOUTUBE -> "youtube:$id"
            Source.SPOTIFY -> "spotify:$id"
            Source.APPLE_MUSIC -> "applemusic:$id"
            Source.SOUNDCLOUD -> "soundcloud:$id"
            Source.LOCAL -> "local:$id"
        }
}

/** Title, author and thumbnail from a service's public oEmbed endpoint. */
data class LinkMeta(val title: String?, val author: String?, val thumbnailUrl: String?)

/**
 * Recognizes links to YouTube / YouTube Music, Spotify, Apple Music and SoundCloud, and builds the
 * URL of each service's own official embedded player. Pure functions, unit-tested.
 */
object LinkResolver {

    private val youtubeId = Regex("^[A-Za-z0-9_-]{11}$")
    private val spotifyId = Regex("^[A-Za-z0-9]{22}$")
    private val spotifyKinds = setOf("track", "album", "playlist", "episode", "show", "artist")
    private val appleKinds = setOf("album", "playlist", "song")
    private val soundcloudReserved = setOf(
        "discover", "search", "stream", "you", "upload", "charts", "pages", "terms-of-use",
        "settings", "notifications", "messages", "feed", "people", "mobile", "jobs", "imprint",
    )

    fun parse(text: String): ResolvedLink? {
        val raw = text.trim()
        if (raw.isEmpty() || raw.any { it.isWhitespace() }) return null
        val withScheme = if ("://" in raw) raw else if ('.' in raw) "https://$raw" else return null
        val uri = try {
            URI(withScheme)
        } catch (e: Exception) {
            return null
        }
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
        val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
        val segments = (uri.path ?: "").split('/').filter { it.isNotEmpty() }
        val query = parseQuery(uri.rawQuery)
        return when (host) {
            "youtube.com", "music.youtube.com", "youtube-nocookie.com" -> youtube(segments, query)
            "youtu.be" -> segments.firstOrNull()?.let { youtubeLink(it) }
            "open.spotify.com" -> spotify(segments)
            "music.apple.com", "embed.music.apple.com", "geo.music.apple.com" -> apple(segments, query)
            "soundcloud.com" -> soundcloud(segments)
            else -> null
        }
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrEmpty()) return emptyMap()
        return rawQuery.split('&').mapNotNull {
            val i = it.indexOf('=')
            if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
        }.toMap()
    }

    private fun youtubeLink(id: String): ResolvedLink? =
        if (youtubeId.matches(id)) {
            ResolvedLink(Source.YOUTUBE, id, "https://www.youtube.com/watch?v=$id", "video")
        } else {
            null
        }

    private fun youtube(segments: List<String>, query: Map<String, String>): ResolvedLink? {
        query["v"]?.let { return youtubeLink(it) }
        if (segments.size >= 2 && segments[0] in setOf("shorts", "embed", "live", "v")) return youtubeLink(segments[1])
        return null
    }

    private fun spotify(allSegments: List<String>): ResolvedLink? {
        // Optional locale prefix such as /intl-vi/ and the /embed/ prefix.
        var segments = allSegments
        if (segments.firstOrNull()?.startsWith("intl-") == true) segments = segments.drop(1)
        if (segments.firstOrNull() == "embed") segments = segments.drop(1)
        if (segments.size < 2) return null
        val kind = segments[0]
        val id = segments[1]
        if (kind !in spotifyKinds || !spotifyId.matches(id)) return null
        return ResolvedLink(Source.SPOTIFY, "$kind:$id", "https://open.spotify.com/$kind/$id", kind)
    }

    private fun apple(allSegments: List<String>, query: Map<String, String>): ResolvedLink? {
        var segments = allSegments
        if (segments.firstOrNull() == "embed") segments = segments.drop(1)
        // /{storefront}/{kind}/[{slug}/]{id}
        if (segments.size < 3) return null
        val kind = segments[1]
        if (kind !in appleKinds) return null
        val path = "/" + segments.joinToString("/")
        val song = query["i"]
        val url = "https://music.apple.com$path" + if (song != null) "?i=$song" else ""
        val id = song ?: segments.last()
        return ResolvedLink(Source.APPLE_MUSIC, "${if (song != null) "song" else kind}:$id", url, if (song != null) "song" else kind)
    }

    private fun soundcloud(segments: List<String>): ResolvedLink? {
        if (segments.size < 2 || segments[0] in soundcloudReserved) return null
        val path = segments.joinToString("/")
        val kind = if (segments.getOrNull(1) == "sets") "playlist" else "track"
        return ResolvedLink(Source.SOUNDCLOUD, path, "https://soundcloud.com/$path", kind)
    }

    /** URL of the service's official embedded player for a recognized link, or null. */
    fun embedUrl(link: ResolvedLink): String? = when (link.source) {
        Source.SPOTIFY -> "https://open.spotify.com/embed/" + link.id.replace(':', '/')
        Source.APPLE_MUSIC -> link.canonicalUrl.replaceFirst("https://music.apple.com", "https://embed.music.apple.com")
        Source.SOUNDCLOUD ->
            "https://w.soundcloud.com/player/?url=${enc(link.canonicalUrl)}&auto_play=true&hide_related=true&show_comments=false"
        else -> null
    }

    /** Embed URL for a saved song (rebuilt from its key and page URL), or null if it has none. */
    fun embedUrl(song: Song): String? {
        val page = song.shareUrl ?: return null
        val rest = song.key.substringAfter(':', "")
        val link = when (song.source) {
            Source.SPOTIFY -> ResolvedLink(Source.SPOTIFY, rest, page, rest.substringBefore(':'))
            Source.APPLE_MUSIC -> ResolvedLink(Source.APPLE_MUSIC, rest, page, rest.substringBefore(':'))
            Source.SOUNDCLOUD -> ResolvedLink(Source.SOUNDCLOUD, rest, page, "track")
            else -> return null
        }
        return embedUrl(link)
    }

    /** oEmbed endpoint of the service for [link], or null when the service has none. */
    fun oEmbedUrl(link: ResolvedLink): String? = when (link.source) {
        Source.YOUTUBE -> "https://www.youtube.com/oembed?format=json&url=${enc(link.canonicalUrl)}"
        Source.SPOTIFY -> "https://open.spotify.com/oembed?url=${enc(link.canonicalUrl)}"
        Source.SOUNDCLOUD -> "https://soundcloud.com/oembed?format=json&url=${enc(link.canonicalUrl)}"
        else -> null
    }

    fun parseOEmbed(body: String): LinkMeta? = try {
        val o = JSONObject(body)
        LinkMeta(
            title = o.optString("title").takeIf { it.isNotBlank() },
            author = o.optString("author_name").takeIf { it.isNotBlank() },
            thumbnailUrl = o.optString("thumbnail_url").takeIf { it.isNotBlank() },
        )
    } catch (e: JSONException) {
        null
    }

    /** The song for [link]; [meta] (from oEmbed) improves the title but is optional. */
    fun toSong(link: ResolvedLink, meta: LinkMeta?): Song {
        val service = link.source.label
        val kindLabel = when (link.kind) {
            "album" -> "Album"
            "playlist" -> "Danh sách phát"
            "episode" -> "Tập"
            "show" -> "Chương trình"
            "artist" -> "Nghệ sĩ"
            else -> ""
        }
        val fallbackTitle = if (kindLabel.isEmpty()) "Bài hát $service" else "$kindLabel $service"
        return Song(
            key = link.key,
            title = meta?.title ?: fallbackTitle,
            artist = meta?.author ?: service,
            album = service,
            albumId = 0L,
            track = 0,
            durationMs = 0L,
            dateAddedSec = 0L,
            uriString = link.canonicalUrl,
            path = null,
            source = link.source,
            artworkUrl = meta?.thumbnailUrl,
            licenseUrl = null,
            shareUrl = link.canonicalUrl,
        )
    }
}

/** Network side of link import: fetches oEmbed metadata. Blocking; call off the main thread. */
object LinkApi {
    fun resolve(link: ResolvedLink): Song {
        val meta = LinkResolver.oEmbedUrl(link)?.let { url ->
            try {
                LinkResolver.parseOEmbed(Http.get(url))
            } catch (e: java.io.IOException) {
                null // Metadata is a nicety; the link still plays without it.
            }
        }
        return LinkResolver.toSong(link, meta)
    }
}
