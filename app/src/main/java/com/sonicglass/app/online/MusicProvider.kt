package com.sonicglass.app.online

import com.sonicglass.app.data.Song
import com.sonicglass.app.data.Source

/** What a provider can do, so the UI and the registry never have to guess. */
data class ProviderCapabilities(
    val search: Boolean,
    val trending: Boolean,
    /** True when the provider cannot work without a credential the user or build must supply. */
    val needsCredential: Boolean,
)

/**
 * One music source (Jamendo, Audius, ...). Implementations do blocking network IO,
 * so callers must run them off the main thread; [ProviderRegistry] does that.
 *
 * Only add a provider whose official API and license terms allow in-app playback.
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

class JamendoProvider(private val clientId: String) : MusicProvider {
    override val id = ID
    override val label = "Jamendo"
    override val source = Source.JAMENDO
    override val capabilities = ProviderCapabilities(search = true, trending = true, needsCredential = true)

    override fun isConfigured(): Boolean = clientId.isNotBlank()

    override fun trending(genre: Genre, limit: Int): List<Song> =
        JamendoApi.trending(clientId, genre.jamendoTag, limit)

    override fun search(query: String, limit: Int): List<Song> =
        JamendoApi.search(clientId, query, limit)

    companion object {
        const val ID = "jamendo"
    }
}

class AudiusProvider(private val apiKey: String) : MusicProvider {
    override val id = ID
    override val label = "Audius"
    override val source = Source.AUDIUS
    override val capabilities = ProviderCapabilities(search = true, trending = true, needsCredential = false)

    // The API key is optional for Audius, so the provider is always usable.
    override fun isConfigured(): Boolean = true

    override fun trending(genre: Genre, limit: Int): List<Song> =
        AudiusApi.trending(apiKey, genre.audiusGenre, limit)

    override fun search(query: String, limit: Int): List<Song> =
        AudiusApi.search(apiKey, query, limit)

    companion object {
        const val ID = "audius"
    }
}
