package com.sonicglass.app.online

import com.sonicglass.app.data.Song
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlin.coroutines.cancellation.CancellationException

/** What one provider did for one request. */
sealed interface ProviderOutcome {
    val provider: MusicProvider

    /** Not asked, because a required credential is missing. */
    data class Skipped(override val provider: MusicProvider) : ProviderOutcome

    data class Ok(override val provider: MusicProvider, val songs: List<Song>) : ProviderOutcome

    data class Failed(override val provider: MusicProvider, val error: Throwable) : ProviderOutcome
}

/** Merged result of a request across providers, plus what each provider did. */
data class AggregateResult(val songs: List<Song>, val outcomes: List<ProviderOutcome>) {
    /** True if at least one provider was actually asked. */
    val attempted: Boolean get() = outcomes.any { it !is ProviderOutcome.Skipped }
    val skipped: List<MusicProvider> get() = outcomes.filterIsInstance<ProviderOutcome.Skipped>().map { it.provider }
    val failures: List<ProviderOutcome.Failed> get() = outcomes.filterIsInstance<ProviderOutcome.Failed>()
}

/**
 * Asks every provider in parallel and merges the answers. One provider being slow,
 * unconfigured or failing never hides the results of the others.
 */
class ProviderRegistry(
    providers: List<MusicProvider>,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val providers: List<MusicProvider> = providers.distinctBy { it.id }

    fun byId(id: String): MusicProvider? = providers.firstOrNull { it.id == id }

    /** [providerId] null means every provider that supports trending. */
    suspend fun trending(genre: Genre, providerId: String? = null, limit: Int = 30): AggregateResult =
        gather(select(providerId) { it.capabilities.trending }) { it.trending(genre, limit) }

    /** [providerId] null means every provider that supports search. */
    suspend fun search(query: String, providerId: String? = null, limit: Int = 20): AggregateResult =
        gather(select(providerId) { it.capabilities.search }) { it.search(query, limit) }

    private fun select(providerId: String?, supports: (MusicProvider) -> Boolean): List<MusicProvider> =
        providers.filter { (providerId == null || it.id == providerId) && supports(it) }

    private suspend fun gather(
        selected: List<MusicProvider>,
        call: (MusicProvider) -> List<Song>,
    ): AggregateResult = coroutineScope {
        val outcomes: List<ProviderOutcome> = selected.map { p ->
            async<ProviderOutcome>(dispatcher) {
                if (!p.isConfigured()) {
                    ProviderOutcome.Skipped(p)
                } else {
                    try {
                        ProviderOutcome.Ok(p, call(p))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ProviderOutcome.Failed(p, e)
                    }
                }
            }
        }.awaitAll()
        val lists = outcomes.filterIsInstance<ProviderOutcome.Ok>().map { it.songs }
        AggregateResult(interleave(lists), outcomes)
    }
}

/** Round-robin merge so every provider is visible near the top; duplicates by key are dropped. */
internal fun interleave(lists: List<List<Song>>): List<Song> {
    val merged = ArrayList<Song>()
    val longest = lists.maxOfOrNull { it.size } ?: 0
    for (i in 0 until longest) {
        for (list in lists) list.getOrNull(i)?.let { merged.add(it) }
    }
    return merged.distinctBy { it.key }
}
