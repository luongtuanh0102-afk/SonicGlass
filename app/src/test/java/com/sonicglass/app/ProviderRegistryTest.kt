package com.sonicglass.app

import com.sonicglass.app.data.Song
import com.sonicglass.app.data.Source
import com.sonicglass.app.online.GENRES
import com.sonicglass.app.online.MusicProvider
import com.sonicglass.app.online.ProviderCapabilities
import com.sonicglass.app.online.ProviderRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ProviderRegistryTest {

    private fun song(key: String) = Song(
        key = key, title = key, artist = "a", album = "b", albumId = 0L, track = 0,
        durationMs = 1_000L, dateAddedSec = 0L, uriString = "https://x/$key", path = null,
        source = Source.YOUTUBE,
    )

    private class FakeProvider(
        override val id: String,
        private val configured: Boolean = true,
        private val songs: List<Song> = emptyList(),
        private val error: Exception? = null,
        override val capabilities: ProviderCapabilities =
            ProviderCapabilities(search = true, trending = true, needsCredential = false),
    ) : MusicProvider {
        override val label: String = id
        override val source: Source = Source.YOUTUBE
        override fun isConfigured(): Boolean = configured
        override fun trending(genre: com.sonicglass.app.online.Genre, limit: Int): List<Song> = respond()
        override fun search(query: String, limit: Int): List<Song> = respond()
        private fun respond(): List<Song> {
            error?.let { throw it }
            return songs
        }
    }

    private fun registry(vararg providers: MusicProvider) =
        ProviderRegistry(providers.toList(), Dispatchers.Unconfined)

    @Test
    fun interleavesProvidersAndDropsDuplicateKeys() = runBlocking {
        val a = FakeProvider("a", songs = listOf(song("a1"), song("a2"), song("dup")))
        val b = FakeProvider("b", songs = listOf(song("b1"), song("dup")))
        val result = registry(a, b).search("q")
        assertEquals(listOf("a1", "b1", "a2", "dup"), result.songs.map { it.key })
        assertTrue(result.attempted)
        assertTrue(result.failures.isEmpty())
    }

    @Test
    fun failingProviderDoesNotHideOthers() = runBlocking {
        val ok = FakeProvider("ok", songs = listOf(song("ok1")))
        val bad = FakeProvider("bad", error = IOException("HTTP 503"))
        val result = registry(bad, ok).trending(GENRES[0])
        assertEquals(listOf("ok1"), result.songs.map { it.key })
        assertEquals(1, result.failures.size)
        assertEquals("bad", result.failures[0].provider.id)
        assertEquals("HTTP 503", result.failures[0].error.message)
        assertTrue(result.attempted)
    }

    @Test
    fun unconfiguredProviderIsSkippedNotAsked() = runBlocking {
        val needsKey = FakeProvider("needs-key", configured = false, error = IllegalStateException("must not be called"))
        val result = registry(needsKey).search("q")
        assertTrue(result.songs.isEmpty())
        assertFalse(result.attempted)
        assertEquals(listOf("needs-key"), result.skipped.map { it.id })
        assertTrue(result.failures.isEmpty())
    }

    @Test
    fun providerIdRestrictsWhoIsAsked() = runBlocking {
        val a = FakeProvider("a", songs = listOf(song("a1")))
        val b = FakeProvider("b", songs = listOf(song("b1")))
        val result = registry(a, b).trending(GENRES[0], providerId = "b")
        assertEquals(listOf("b1"), result.songs.map { it.key })
        assertEquals(1, result.outcomes.size)
    }

    @Test
    fun providerWithoutTrendingIsNotAskedForTrending() = runBlocking {
        val searchOnly = FakeProvider(
            "search-only",
            songs = listOf(song("s1")),
            capabilities = ProviderCapabilities(search = true, trending = false, needsCredential = false),
        )
        val trendingResult = registry(searchOnly).trending(GENRES[0])
        assertTrue(trendingResult.outcomes.isEmpty())
        assertFalse(trendingResult.attempted)
        val searchResult = registry(searchOnly).search("q")
        assertEquals(listOf("s1"), searchResult.songs.map { it.key })
    }

    @Test
    fun allProvidersFailingGivesNoSongsButReportsEachFailure() = runBlocking {
        val result = registry(
            FakeProvider("a", error = IOException("a down")),
            FakeProvider("b", error = IOException("b down")),
        ).search("q")
        assertTrue(result.songs.isEmpty())
        assertEquals(2, result.failures.size)
        assertTrue(result.attempted)
    }

    @Test
    fun duplicateProviderIdsAreCollapsed() {
        val r = registry(FakeProvider("same"), FakeProvider("same"))
        assertEquals(1, r.providers.size)
        assertEquals("same", r.byId("same")?.id)
    }
}
