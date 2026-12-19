package com.sonicglass.app

import com.sonicglass.app.data.Playlist
import com.sonicglass.app.data.StoreCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreCodecTest {

    @Test
    fun longsRoundTrip() {
        val ids = listOf(5L, 9_000_000_000L, 1L)
        assertEquals(ids, StoreCodec.decodeLongs(StoreCodec.encodeLongs(ids)))
    }

    @Test
    fun playlistsRoundTripKeepingUnicodeNamesAndOrder() {
        val list = listOf(Playlist(1, "Nhạc \"chill\" 🎧", listOf(3, 1, 2)), Playlist(2, "Rỗng", emptyList()))
        assertEquals(list, StoreCodec.decodePlaylists(StoreCodec.encodePlaylists(list)))
    }

    @Test
    fun corruptOrMissingDataGivesEmptyLists() {
        assertTrue(StoreCodec.decodeLongs(null).isEmpty())
        assertTrue(StoreCodec.decodeLongs("not json").isEmpty())
        assertTrue(StoreCodec.decodePlaylists("{broken").isEmpty())
        assertTrue(StoreCodec.decodePlaylists("").isEmpty())
    }
}
