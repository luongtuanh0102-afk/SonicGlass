package com.sonicglass.app.data

import android.net.Uri
import java.text.Collator
import java.util.Locale

/** A song discovered in MediaStore. Pure data (no Android framework objects) so it is unit-testable. */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val track: Int,
    val durationMs: Long,
    val dateAddedSec: Long,
    val uriString: String,
    val path: String?,
) {
    val uri: Uri get() = Uri.parse(uriString)
}

data class Playlist(val id: Long, val name: String, val songIds: List<Long>)

data class ArtistGroup(val name: String, val songs: List<Song>)

data class AlbumGroup(val id: Long, val title: String, val artist: String, val songs: List<Song>)

enum class SortOrder(val key: String) {
    TITLE("title"),
    ARTIST("artist"),
    NEWEST("newest"),
    DURATION("duration");

    companion object {
        fun fromKey(key: String?): SortOrder = entries.firstOrNull { it.key == key } ?: TITLE
    }
}

private val collator: Collator by lazy {
    Collator.getInstance(Locale.forLanguageTag("vi")).apply { strength = Collator.SECONDARY }
}

private fun compareText(a: String, b: String): Int = collator.compare(a, b)

fun sortSongs(songs: List<Song>, order: SortOrder): List<Song> = when (order) {
    SortOrder.TITLE -> songs.sortedWith(Comparator { a, b -> compareText(a.title, b.title) })
    SortOrder.ARTIST -> songs.sortedWith(Comparator { a, b ->
        val c = compareText(a.artist, b.artist)
        if (c != 0) c else compareText(a.title, b.title)
    })
    SortOrder.NEWEST -> songs.sortedByDescending { it.dateAddedSec }
    SortOrder.DURATION -> songs.sortedByDescending { it.durationMs }
}

fun filterSongs(songs: List<Song>, query: String): List<Song> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return songs.filter {
        it.title.contains(q, ignoreCase = true) ||
            it.artist.contains(q, ignoreCase = true) ||
            it.album.contains(q, ignoreCase = true)
    }
}

fun groupArtists(songs: List<Song>): List<ArtistGroup> =
    songs.groupBy { it.artist }
        .map { (name, list) -> ArtistGroup(name, sortSongs(list, SortOrder.TITLE)) }
        .sortedWith(Comparator { a, b -> compareText(a.name, b.name) })

fun groupAlbums(songs: List<Song>): List<AlbumGroup> =
    songs.groupBy { it.albumId to it.album }
        .map { (key, list) ->
            val ordered = list.sortedWith(
                Comparator { a, b ->
                    val t = (a.track % 1000).compareTo(b.track % 1000)
                    if (t != 0) t else compareText(a.title, b.title)
                }
            )
            AlbumGroup(key.first, key.second, ordered.first().artist, ordered)
        }
        .sortedWith(Comparator { a, b -> compareText(a.title, b.title) })

/** "3:05" or "1:02:03". */
fun formatTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
