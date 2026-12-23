package com.sonicglass.app.online

import com.sonicglass.app.data.Song
import com.sonicglass.app.data.Source

/** What a provider can do, so the UI and the registry never have to guess. */
data class ProviderCapabilities(
    val search: Boolean,
    val trending: Boolean,
    /** True when the provider cannot work without a credential the user must supply. */
    val needsCredential: Boolean,
)

/**
 * One music source. Implementations do blocking network IO, so callers must run them
 * off the main thread; [ProviderRegistry] does that.
 *
 * Only add a provider whose official API and license terms allow the way the app plays it.
 */
interface MusicProvider {
    /** Stable identifier, also used as the prefix of [Song.key]. */
    val id: String
    val label: String
    val source: Source
    val capabilities: ProviderCapabilities

    /** False when a required credential is missing; the registry then skips this provider. */
    fun isConfigured(): Boolean

    fun trending(genre: Genre, limit: Int): List<Song>

    fun search(query: String, limit: Int): List<Song>
}

/**
 * YouTube through the official Data API. Songs from here are played with YouTube's own
 * embedded player, never by extracting an audio stream.
 */
class YouTubeProvider(private val apiKey: String) : MusicProvider {
    override val id = ID
    override val label = "YouTube"
    override val source = Source.YOUTUBE
    override val capabilities = ProviderCapabilities(search = true, trending = true, needsCredential = true)

    override fun isConfigured(): Boolean = apiKey.isNotBlank()

    override fun trending(genre: Genre, limit: Int): List<Song> {
        val query = genre.query
        return if (query == null) YouTubeApi.trending(apiKey, limit) else YouTubeApi.search(apiKey, query, limit)
    }

    override fun search(query: String, limit: Int): List<Song> = YouTubeApi.search(apiKey, query, limit)

    companion object {
        const val ID = "youtube"
    }
}
