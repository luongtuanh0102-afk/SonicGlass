package com.sonicglass.app

import com.sonicglass.app.data.Source
import com.sonicglass.app.online.OnlineException
import com.sonicglass.app.online.OnlineParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class OnlineParsersTest {

    private val jamendoOk = """
    {"headers":{"status":"success","code":0,"error_message":""},
     "results":[
       {"id":"887209","name":"Bài A","duration":187,"artist_name":"Ca sĩ","album_name":"Album 1",
        "image":"https://img/a.jpg","audio":"https://stream/a","license_ccurl":"http://creativecommons.org/licenses/by/3.0/",
        "shareurl":"https://www.jamendo.com/track/887209"},
       {"id":"2","name":"Single","duration":60,"artist_name":"B","album_name":"","image":"","album_image":"https://img/b.jpg","audio":"https://stream/b"},
       {"id":"3","name":"Không có audio","duration":10,"artist_name":"C","audio":""}
     ]}"""

    @Test
    fun parsesJamendoTracksAndSkipsUnplayable() {
        val songs = OnlineParsers.parseJamendo(jamendoOk)
        assertEquals(2, songs.size)
        val a = songs[0]
        assertEquals("jamendo:887209", a.key)
        assertEquals(Source.JAMENDO, a.source)
        assertEquals(187_000L, a.durationMs)
        assertEquals("https://stream/a", a.uriString)
        assertEquals("https://img/a.jpg", a.artworkUrl)
        assertEquals("http://creativecommons.org/licenses/by/3.0/", a.licenseUrl)
        assertEquals("Single", songs[1].album)
        assertEquals("https://img/b.jpg", songs[1].artworkUrl)
        assertTrue(a.isRemote)
    }

    @Test
    fun jamendoErrorHeaderBecomesException() {
        try {
            OnlineParsers.parseJamendo("""{"headers":{"status":"failed","code":10,"error_message":"Invalid client_id"},"results":[]}""")
            fail("expected exception")
        } catch (e: OnlineException) {
            assertEquals("Invalid client_id", e.message)
        }
    }

    private val audiusOk = """
    {"data":[
      {"id":"D7KyD","title":"Track 1","duration":201,"genre":"Electronic","permalink":"/artist/track-1",
       "user":{"name":"DJ X"},"artwork":{"150x150":"https://a/150","480x480":"https://a/480"},"is_streamable":true},
      {"id":"gone","title":"Deleted","duration":10,"is_delete":true,"user":{"name":"Y"}},
      {"id":"locked","title":"Locked","duration":10,"user":{"name":"Z"},"access":{"stream":false}},
      {"id":"nostream","title":"No","duration":10,"user":{"name":"Z"},"is_streamable":false}
    ]}"""

    @Test
    fun parsesAudiusTracksAndSkipsDeletedOrLocked() {
        val songs = OnlineParsers.parseAudius(audiusOk, apiKey = "")
        assertEquals(1, songs.size)
        val s = songs[0]
        assertEquals("audius:D7KyD", s.key)
        assertEquals(Source.AUDIUS, s.source)
        assertEquals("DJ X", s.artist)
        assertEquals(201_000L, s.durationMs)
        assertEquals("https://a/480", s.artworkUrl)
        assertEquals("https://api.audius.co/v1/tracks/D7KyD/stream?app_name=SonicGlass", s.uriString)
        assertEquals("https://audius.co/artist/track-1", s.shareUrl)
        assertNull(s.licenseUrl)
    }

    @Test
    fun audiusApiKeyIsAddedToStreamUrlWhenProvided() {
        val s = OnlineParsers.parseAudius(audiusOk, apiKey = "k e y")[0]
        assertTrue(s.uriString.endsWith("&api_key=k+e+y"))
    }

    @Test
    fun emptyOrMissingArraysGiveEmptyLists() {
        assertTrue(OnlineParsers.parseAudius("""{"data":[]}""", "").isEmpty())
        assertTrue(OnlineParsers.parseAudius("{}", "").isEmpty())
        assertTrue(OnlineParsers.parseJamendo("""{"headers":{"status":"success"},"results":[]}""").isEmpty())
        assertFalse(OnlineParsers.parseJamendo(jamendoOk).isEmpty())
    }
}
