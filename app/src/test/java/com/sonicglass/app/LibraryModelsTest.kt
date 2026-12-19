package com.sonicglass.app

import com.sonicglass.app.data.Song
import com.sonicglass.app.data.SortOrder
import com.sonicglass.app.data.filterSongs
import com.sonicglass.app.data.formatTime
import com.sonicglass.app.data.localKey
import com.sonicglass.app.data.groupAlbums
import com.sonicglass.app.data.groupArtists
import com.sonicglass.app.data.sortSongs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryModelsTest {

    private fun song(
        id: Long,
        title: String,
        artist: String = "A",
        album: String = "Al",
        albumId: Long = 1,
        track: Int = 0,
        duration: Long = 180_000,
        added: Long = 0,
    ) = Song(localKey(id), title, artist, album, albumId, track, duration, added, "content://x/$id", null)

    @Test
    fun sortByTitleIsCaseInsensitive() {
        val sorted = sortSongs(listOf(song(1, "banh"), song(2, "Anh"), song(3, "cam")), SortOrder.TITLE)
        assertEquals(listOf("Anh", "banh", "cam"), sorted.map { it.title })
    }

    @Test
    fun sortByNewestPutsLatestFirst() {
        val sorted = sortSongs(listOf(song(1, "a", added = 10), song(2, "b", added = 30), song(3, "c", added = 20)), SortOrder.NEWEST)
        assertEquals(listOf(localKey(2), localKey(3), localKey(1)), sorted.map { it.key })
    }

    @Test
    fun sortByDurationPutsLongestFirst() {
        val sorted = sortSongs(listOf(song(1, "a", duration = 100), song(2, "b", duration = 300)), SortOrder.DURATION)
        assertEquals(localKey(2), sorted.first().key)
    }

    @Test
    fun sortByArtistThenTitle() {
        val sorted = sortSongs(
            listOf(song(1, "z", artist = "B"), song(2, "y", artist = "A"), song(3, "x", artist = "A")),
            SortOrder.ARTIST,
        )
        assertEquals(listOf(localKey(3), localKey(2), localKey(1)), sorted.map { it.key })
    }

    @Test
    fun filterMatchesTitleArtistAlbumIgnoringCase() {
        val all = listOf(song(1, "Hello", artist = "Adele"), song(2, "Other", album = "HELLO World"), song(3, "No"))
        assertEquals(setOf(localKey(1), localKey(2)), filterSongs(all, "hello").map { it.key }.toSet())
        assertEquals(listOf(localKey(1)), filterSongs(all, "  adele ").map { it.key })
    }

    @Test
    fun blankQueryReturnsNothing() {
        assertTrue(filterSongs(listOf(song(1, "a")), "  ").isEmpty())
    }

    @Test
    fun groupsArtistsAndCountsSongs() {
        val groups = groupArtists(listOf(song(1, "a", artist = "X"), song(2, "b", artist = "X"), song(3, "c", artist = "Y")))
        assertEquals(listOf("X", "Y"), groups.map { it.name })
        assertEquals(2, groups.first().songs.size)
    }

    @Test
    fun albumTracksAreOrderedByTrackNumberIgnoringDisc() {
        val albums = groupAlbums(
            listOf(song(1, "c", track = 3), song(2, "a", track = 1), song(3, "b", track = 1002))
        )
        assertEquals(1, albums.size)
        assertEquals(listOf(localKey(2), localKey(3), localKey(1)), albums.first().songs.map { it.key })
    }

    @Test
    fun localKeyRoundTripsAndRemoteKeysAreRemote() {
        assertEquals(42L, song(42, "x").localId)
        val remote = song(1, "r").copy(key = "jamendo:9", source = com.sonicglass.app.data.Source.JAMENDO)
        assertTrue(remote.isRemote)
        assertEquals(-1L, remote.localId)
    }

    @Test
    fun formatsTime() {
        assertEquals("0:00", formatTime(0))
        assertEquals("3:05", formatTime(185_000))
        assertEquals("1:02:03", formatTime(3_723_000))
        assertEquals("0:00", formatTime(-5))
    }
}
