package com.sonicglass.app

import com.sonicglass.app.data.Source
import com.sonicglass.app.online.OnlineException
import com.sonicglass.app.online.OnlineParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class OnlineParsersTest {

    private val videosOk = """
    {"items":[
      {"id":"abc123XYZ_-","snippet":{"title":"Em Của Ngày Hôm Qua","channelTitle":"Sơn Tùng M-TP Official",
        "liveBroadcastContent":"none",
        "thumbnails":{"default":{"url":"https://i.ytimg.com/vi/abc123XYZ_-/default.jpg"},
                      "high":{"url":"https://i.ytimg.com/vi/abc123XYZ_-/hqdefault.jpg"}}},
       "contentDetails":{"duration":"PT4M5S"},"status":{"embeddable":true}},
      {"id":"noembed01","snippet":{"title":"Blocked","channelTitle":"X","liveBroadcastContent":"none"},
       "contentDetails":{"duration":"PT3M"},"status":{"embeddable":false}},
      {"id":"live00001","snippet":{"title":"Live","channelTitle":"X","liveBroadcastContent":"live"},
       "contentDetails":{"duration":"P0D"},"status":{"embeddable":true}},
      {"id":"","snippet":{"title":"No id"}},
      {"id":"topic0001","snippet":{"title":"Bài hát","channelTitle":"Hà Anh Tuấn - Topic","liveBroadcastContent":"none"},
       "contentDetails":{"duration":"PT1H2M3S"},"status":{"embeddable":true}}
    ]}
    """.trimIndent()

    @Test
    fun parsesPlayableVideosAndSkipsBlockedLiveAndBroken() {
        val songs = OnlineParsers.parseYouTubeVideos(videosOk)
        assertEquals(listOf("youtube:abc123XYZ_-", "youtube:topic0001"), songs.map { it.key })
        val a = songs[0]
        assertEquals(Source.YOUTUBE, a.source)
        assertEquals("Em Của Ngày Hôm Qua", a.title)
        assertEquals("Sơn Tùng M-TP Official", a.artist)
        assertEquals(245_000L, a.durationMs)
        assertEquals("https://i.ytimg.com/vi/abc123XYZ_-/hqdefault.jpg", a.artworkUrl)
        assertEquals("https://www.youtube.com/watch?v=abc123XYZ_-", a.shareUrl)
        assertEquals("abc123XYZ_-", a.youtubeId)
        assertTrue(a.isRemote)
        assertTrue(a.isExternal)
    }

    @Test
    fun topicSuffixIsRemovedFromArtistAndLongDurationsParse() {
        val b = OnlineParsers.parseYouTubeVideos(videosOk)[1]
        assertEquals("Hà Anh Tuấn", b.artist)
        assertEquals(3_723_000L, b.durationMs)
    }

    @Test
    fun parsesSearchIdsInOrder() {
        val body = """{"items":[{"id":{"kind":"youtube#video","videoId":"a1"}},
            {"id":{"kind":"youtube#channel","channelId":"c1"}},{"id":{"videoId":"b2"}}]}"""
        assertEquals(listOf("a1", "b2"), OnlineParsers.parseYouTubeSearchIds(body))
    }

    @Test
    fun apiErrorBodyBecomesException() {
        val body = """{"error":{"code":403,"message":"quota exceeded"}}"""
        try {
            OnlineParsers.parseYouTubeVideos(body)
            fail("expected OnlineException")
        } catch (e: OnlineException) {
            assertEquals("quota exceeded", e.message)
        }
        try {
            OnlineParsers.parseYouTubeSearchIds(body)
            fail("expected OnlineException")
        } catch (e: OnlineException) {
            assertEquals("quota exceeded", e.message)
        }
    }

    @Test
    fun errorMessageReadsGoogleErrorBodies() {
        assertEquals("API key not valid", OnlineParsers.errorMessage("""{"error":{"message":"API key not valid"}}"""))
        assertNull(OnlineParsers.errorMessage(null))
        assertNull(OnlineParsers.errorMessage(""))
        assertNull(OnlineParsers.errorMessage("<html>nope</html>"))
        assertNull(OnlineParsers.errorMessage("""{"items":[]}"""))
    }

    @Test
    fun emptyResponsesGiveEmptyLists() {
        assertTrue(OnlineParsers.parseYouTubeVideos("""{"items":[]}""").isEmpty())
        assertTrue(OnlineParsers.parseYouTubeVideos("{}").isEmpty())
        assertTrue(OnlineParsers.parseYouTubeSearchIds("{}").isEmpty())
    }

    @Test
    fun parsesIsoDurations() {
        assertEquals(0L, OnlineParsers.parseIsoDuration(null))
        assertEquals(0L, OnlineParsers.parseIsoDuration("garbage"))
        assertEquals(45_000L, OnlineParsers.parseIsoDuration("PT45S"))
        assertEquals(180_000L, OnlineParsers.parseIsoDuration("PT3M"))
        assertEquals(3_723_000L, OnlineParsers.parseIsoDuration("PT1H2M3S"))
        assertEquals(90_000_000L, OnlineParsers.parseIsoDuration("P1DT1H"))
    }
}
