package com.sonicglass.app

import com.sonicglass.app.data.Source
import com.sonicglass.app.online.LinkMeta
import com.sonicglass.app.online.LinkResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkResolverTest {

    private fun parse(url: String) = LinkResolver.parse(url)

    @Test
    fun recognizesYouTubeAndYouTubeMusicLinks() {
        val id = "dQw4w9WgXcQ"
        val urls = listOf(
            "https://www.youtube.com/watch?v=$id",
            "https://music.youtube.com/watch?v=$id&list=RDAMVM$id",
            "https://youtu.be/$id?si=abc",
            "https://m.youtube.com/shorts/$id",
            "https://www.youtube.com/embed/$id",
            "youtube.com/watch?v=$id",
        )
        for (u in urls) {
            val link = parse(u)
            assertNotNull(u, link)
            assertEquals(u, Source.YOUTUBE, link!!.source)
            assertEquals(u, "youtube:$id", link.key)
            assertEquals("https://www.youtube.com/watch?v=$id", link.canonicalUrl)
        }
    }

    @Test
    fun rejectsBadYouTubeLinks() {
        assertNull(parse("https://www.youtube.com/watch?v=short"))
        assertNull(parse("https://www.youtube.com/playlist?list=PL123"))
        assertNull(parse("https://www.youtube.com/"))
    }

    @Test
    fun recognizesSpotifyLinksAndBuildsOfficialEmbed() {
        val id = "4cOdK2wGLETKBW3PvgPWqT"
        val link = parse("https://open.spotify.com/intl-vi/track/$id?si=xyz")!!
        assertEquals(Source.SPOTIFY, link.source)
        assertEquals("spotify:track:$id", link.key)
        assertEquals("https://open.spotify.com/track/$id", link.canonicalUrl)
        assertEquals("https://open.spotify.com/embed/track/$id", LinkResolver.embedUrl(link))
        assertEquals("album", parse("https://open.spotify.com/album/$id")!!.kind)
        assertEquals("playlist", parse("https://open.spotify.com/playlist/$id")!!.kind)
        assertNull(parse("https://open.spotify.com/track/tooshort"))
        assertNull(parse("https://open.spotify.com/user/someone"))
    }

    @Test
    fun recognizesAppleMusicLinksAndBuildsOfficialEmbed() {
        val album = parse("https://music.apple.com/vn/album/some-album/1440857781")!!
        assertEquals(Source.APPLE_MUSIC, album.source)
        assertEquals("album", album.kind)
        assertEquals("applemusic:album:1440857781", album.key)
        assertEquals("https://embed.music.apple.com/vn/album/some-album/1440857781", LinkResolver.embedUrl(album))

        val song = parse("https://music.apple.com/us/album/some-album/1440857781?i=1440857790&l=vi")!!
        assertEquals("song", song.kind)
        assertEquals("applemusic:song:1440857790", song.key)
        assertEquals("https://music.apple.com/us/album/some-album/1440857781?i=1440857790", song.canonicalUrl)
        assertEquals("https://embed.music.apple.com/us/album/some-album/1440857781?i=1440857790", LinkResolver.embedUrl(song))

        assertNull(parse("https://music.apple.com/vn/"))
        assertNull(parse("https://music.apple.com/vn/artist/someone/123"))
    }

    @Test
    fun recognizesSoundCloudLinksAndBuildsOfficialWidget() {
        val track = parse("https://soundcloud.com/some-artist/some-track?utm_source=x")!!
        assertEquals(Source.SOUNDCLOUD, track.source)
        assertEquals("soundcloud:some-artist/some-track", track.key)
        assertEquals("https://soundcloud.com/some-artist/some-track", track.canonicalUrl)
        val embed = LinkResolver.embedUrl(track)!!
        assertTrue(embed.startsWith("https://w.soundcloud.com/player/?url=https%3A%2F%2Fsoundcloud.com%2Fsome-artist%2Fsome-track"))
        assertEquals("playlist", parse("https://soundcloud.com/some-artist/sets/some-set")!!.kind)
        assertNull(parse("https://soundcloud.com/discover/sets/charts"))
        assertNull(parse("https://soundcloud.com/some-artist"))
    }

    @Test
    fun ignoresNonLinksAndOtherSites() {
        assertNull(parse(""))
        assertNull(parse("sơn tùng m-tp"))
        assertNull(parse("em của ngày hôm qua"))
        assertNull(parse("https://example.com/watch?v=dQw4w9WgXcQ"))
        assertNull(parse("ftp://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT"))
        assertNull(parse("hello.world"))
    }

    @Test
    fun songBuiltFromLinkUsesMetadataWhenAvailable() {
        val link = parse("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT")!!
        val song = LinkResolver.toSong(link, LinkMeta("Tên bài", "Nghệ sĩ", "https://img/x.jpg"))
        assertEquals("spotify:track:4cOdK2wGLETKBW3PvgPWqT", song.key)
        assertEquals("Tên bài", song.title)
        assertEquals("Nghệ sĩ", song.artist)
        assertEquals("https://img/x.jpg", song.artworkUrl)
        assertEquals(Source.SPOTIFY, song.source)
        assertTrue(song.isExternal)
        assertEquals("https://open.spotify.com/embed/track/4cOdK2wGLETKBW3PvgPWqT", LinkResolver.embedUrl(song))
    }

    @Test
    fun songBuiltWithoutMetadataStillPlays() {
        val link = parse("https://music.apple.com/vn/album/some-album/1440857781")!!
        val song = LinkResolver.toSong(link, null)
        assertEquals("Album Apple Music", song.title)
        assertEquals("Apple Music", song.artist)
        assertEquals("https://embed.music.apple.com/vn/album/some-album/1440857781", LinkResolver.embedUrl(song))
    }

    @Test
    fun embedUrlIsRebuiltForSavedSongsOfEveryService() {
        for (url in listOf(
            "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT",
            "https://music.apple.com/us/album/a/1?i=2",
            "https://soundcloud.com/a/b",
        )) {
            val link = parse(url)!!
            assertEquals(url, LinkResolver.embedUrl(link), LinkResolver.embedUrl(LinkResolver.toSong(link, null)))
        }
        // YouTube has no web embed here; it uses the YouTube player library instead.
        assertNull(LinkResolver.embedUrl(LinkResolver.toSong(parse("https://youtu.be/dQw4w9WgXcQ")!!, null)))
    }

    @Test
    fun oEmbedUrlsAndParsing() {
        val yt = parse("https://youtu.be/dQw4w9WgXcQ")!!
        assertEquals(
            "https://www.youtube.com/oembed?format=json&url=https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3DdQw4w9WgXcQ",
            LinkResolver.oEmbedUrl(yt),
        )
        assertNull(LinkResolver.oEmbedUrl(parse("https://music.apple.com/vn/album/a/1")!!))
        val meta = LinkResolver.parseOEmbed("""{"title":"T","author_name":"A","thumbnail_url":"https://i/x.jpg"}""")!!
        assertEquals("T", meta.title)
        assertEquals("A", meta.author)
        assertEquals("https://i/x.jpg", meta.thumbnailUrl)
        assertNull(LinkResolver.parseOEmbed("not json"))
        assertNull(LinkResolver.parseOEmbed("""{"title":""}""")!!.title)
    }
}
