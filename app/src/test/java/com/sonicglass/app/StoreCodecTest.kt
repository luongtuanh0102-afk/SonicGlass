package com.sonicglass.app

import com.sonicglass.app.data.Playlist
import com.sonicglass.app.data.Song
import com.sonicglass.app.data.Source
import com.sonicglass.app.data.StoreCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreCodecTest {

    @Test
    fun stringsRoundTrip() {
        val keys = listOf("local:5", "jamendo:9", "audius:Ab1")
        assertEquals(keys, StoreCodec.decodeStrings(StoreCodec.encodeStrings(keys)))
    }

    @Test
    fun legacyNumericIdsAreMigratedToLocalKeys() {
        assertEquals(listOf("local:5", "local:9000000000"), StoreCodec.decodeStrings("[5, 9000000000]"))
    }

    @Test
    fun playlistsRoundTripKeepingUnicodeNamesAndOrder() {
        val list = listOf(Playlist(1, "Nhạc \"chill\" 🎧", listOf("local:3", "jamendo:1", "audius:x")), Playlist(2, "Rỗng", emptyList()))
        assertEquals(list, StoreCodec.decodePlaylists(StoreCodec.encodePlaylists(list)))
    }

    @Test
    fun legacyPlaylistWithNumericSongsIsMigrated() {
        val json = """[{"id":7,"name":"Cũ","songs":[3,1]}]"""
        assertEquals(listOf(Playlist(7, "Cũ", listOf("local:3", "local:1"))), StoreCodec.decodePlaylists(json))
    }

    @Test
    fun onlineSongsKeepTheirMetadata() {
        val song = Song(
            key = "audius:abc", title = "Tên", artist = "Nghệ sĩ", album = "Pop", albumId = 0, track = 0,
            durationMs = 123_000, dateAddedSec = 0, uriString = "https://x/stream", path = null,
            source = Source.AUDIUS, artworkUrl = "https://x/a.jpg", licenseUrl = null, shareUrl = "https://audius.co/a",
        )
        assertEquals(listOf(song), StoreCodec.decodeSongs(StoreCodec.encodeSongs(listOf(song))))
    }

    @Test
    fun corruptOrMissingDataGivesEmptyLists() {
        assertTrue(StoreCodec.decodeStrings(null).isEmpty())
        assertTrue(StoreCodec.decodeStrings("not json").isEmpty())
        assertTrue(StoreCodec.decodePlaylists("{broken").isEmpty())
        assertTrue(StoreCodec.decodePlaylists("").isEmpty())
        assertTrue(StoreCodec.decodeSongs("oops").isEmpty())
    }
}
