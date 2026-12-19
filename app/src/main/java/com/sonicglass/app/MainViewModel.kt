package com.sonicglass.app

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.sonicglass.app.data.LibraryStore
import com.sonicglass.app.data.MediaStoreScanner
import com.sonicglass.app.data.Playlist
import com.sonicglass.app.data.Song
import com.sonicglass.app.data.SortOrder
import com.sonicglass.app.data.Source
import com.sonicglass.app.lyrics.Lyrics
import com.sonicglass.app.lyrics.LyricsRepository
import com.sonicglass.app.online.AudiusApi
import com.sonicglass.app.online.GENRES
import com.sonicglass.app.online.JamendoApi
import com.sonicglass.app.ui.Txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.UnknownHostException

sealed interface LoadState {
    data object NeedsPermission : LoadState
    data object Loading : LoadState
    data object Ready : LoadState
    data class Error(val message: String) : LoadState
}

/** State of an online request (Discover, online search). */
sealed interface NetState {
    data object Idle : NetState
    data object Loading : NetState
    data object Ready : NetState
    data class Error(val message: String) : NetState
}

enum class DiscoverSource(val label: String) {
    ALL("Tất cả"),
    JAMENDO("Jamendo"),
    AUDIUS("Audius"),
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val store = LibraryStore(app)

    // ---------------- Local library state ----------------
    var loadState by mutableStateOf<LoadState>(LoadState.Loading); private set
    var permissionGranted by mutableStateOf(hasAudioPermission()); private set
    var notificationsEnabled by mutableStateOf(true); private set
    var songs by mutableStateOf<List<Song>>(emptyList()); private set
    var songsByKey by mutableStateOf<Map<String, Song>>(emptyMap()); private set
    var remoteCache by mutableStateOf(store.remoteSongs().associateBy { it.key }); private set
    var favorites by mutableStateOf(store.favorites()); private set
    var recents by mutableStateOf(store.recents()); private set
    var playlists by mutableStateOf(store.playlists()); private set
    var sortOrder by mutableStateOf(store.sortOrder()); private set
    var toast by mutableStateOf<String?>(null); private set

    // ---------------- Online state ----------------
    var jamendoClientId by mutableStateOf(store.jamendoClientId()); private set
    var audiusApiKey by mutableStateOf(store.audiusApiKey()); private set
    var discoverSource by mutableStateOf(DiscoverSource.ALL); private set
    var discoverGenre by mutableIntStateOf(0); private set
    var discoverTracks by mutableStateOf<List<Song>>(emptyList()); private set
    var discoverState by mutableStateOf<NetState>(NetState.Idle); private set
    var discoverNotes by mutableStateOf<List<String>>(emptyList()); private set
    var onlineResults by mutableStateOf<List<Song>>(emptyList()); private set
    var onlineSearchState by mutableStateOf<NetState>(NetState.Idle); private set

    // ---------------- Player state ----------------
    var connected by mutableStateOf(false); private set
    var nowPlaying by mutableStateOf<Song?>(null); private set
    var currentKey by mutableStateOf<String?>(null); private set
    var isPlaying by mutableStateOf(false); private set
    var isBuffering by mutableStateOf(false); private set
    var positionMs by mutableStateOf(0L)
    var durationMs by mutableStateOf(0L); private set
    var shuffle by mutableStateOf(store.shuffle()); private set
    var repeatMode by mutableStateOf(store.repeatMode()); private set
    var queue by mutableStateOf<List<Song>>(emptyList()); private set
    var currentIndex by mutableStateOf(-1); private set

    // ---------------- Lyrics state ----------------
    var lyrics by mutableStateOf<Lyrics?>(null); private set
    var lyricsUserImported by mutableStateOf(false); private set

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var scanJob: Job? = null
    private var discoverJob: Job? = null
    private var searchJob: Job? = null
    private var lastScanAt = 0L

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncPlayerState(
                rebuildQueue = events.containsAny(
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                )
            )
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (mediaItem != null && mediaItem.mediaId.isNotEmpty()) recordRecent(songFromItem(mediaItem))
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            toast = Txt.playbackError
        }
    }

    init {
        refreshNotificationState()
        connectController()
        startPositionTicker()
        if (permissionGranted) refreshLibrary() else loadState = LoadState.NeedsPermission
        loadDiscover()
    }

    // =====================================================================
    // Permissions / lifecycle
    // =====================================================================

    private fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(getApplication(), audioPermission()) == PackageManager.PERMISSION_GRANTED

    fun audioPermissionName(): String = audioPermission()

    private fun refreshNotificationState() {
        notificationsEnabled = NotificationManagerCompat.from(getApplication<Application>()).areNotificationsEnabled()
    }

    /** True once after install when Android 13+ notification permission should be requested. */
    fun shouldAskNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val granted = ContextCompat.checkSelfPermission(
            getApplication(), Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        return !granted && store.consumeNotificationAsk()
    }

    fun onPermissionResult() {
        refreshNotificationState()
        permissionGranted = hasAudioPermission()
        if (permissionGranted) refreshLibrary() else loadState = LoadState.NeedsPermission
    }

    fun onResume() {
        refreshNotificationState()
        val granted = hasAudioPermission()
        permissionGranted = granted
        if (!granted) {
            loadState = LoadState.NeedsPermission
        } else if (songs.isEmpty() || System.currentTimeMillis() - lastScanAt > RESCAN_INTERVAL_MS) {
            refreshLibrary()
        }
    }

    // =====================================================================
    // Local library
    // =====================================================================

    fun refreshLibrary() {
        if (!hasAudioPermission()) {
            loadState = LoadState.NeedsPermission
            return
        }
        if (scanJob?.isActive == true) return
        if (songs.isEmpty()) loadState = LoadState.Loading
        scanJob = viewModelScope.launch {
            try {
                val found = withContext(Dispatchers.IO) { MediaStoreScanner.scan(getApplication()) }
                songs = found
                songsByKey = found.associateBy { it.key }
                lastScanAt = System.currentTimeMillis()
                loadState = LoadState.Ready
                syncPlayerState(rebuildQueue = true)
            } catch (e: Exception) {
                loadState = LoadState.Error(e.message ?: Txt.unknownError)
            }
        }
    }

    /** Looks a song up among local files and cached online tracks (favorites, recents, playlists). */
    fun songByKey(key: String): Song? = songsByKey[key] ?: remoteCache[key]

    fun changeSortOrder(order: SortOrder) {
        sortOrder = order
        store.saveSortOrder(order)
    }

    fun consumeToast() {
        toast = null
    }

    // =====================================================================
    // Favorites / recents / playlists
    // =====================================================================

    /** Online tracks are remembered with their metadata so they can be shown again later. */
    private fun rememberRemote(song: Song) {
        if (!song.isRemote || remoteCache.containsKey(song.key)) return
        remoteCache = remoteCache + (song.key to song)
        persistRemoteCache()
    }

    private fun persistRemoteCache() {
        val referenced = HashSet<String>().apply {
            addAll(favorites); addAll(recents); playlists.forEach { addAll(it.songKeys) }
        }
        val kept = remoteCache.filterKeys { it in referenced }
        remoteCache = kept
        store.saveRemoteSongs(kept.values)
    }

    fun toggleFavorite(song: Song) {
        favorites = if (song.key in favorites) favorites - song.key else favorites + song.key
        store.saveFavorites(favorites)
        rememberRemote(song)
        persistRemoteCache()
    }

    private fun recordRecent(song: Song) {
        recents = (listOf(song.key) + recents.filter { it != song.key }).take(MAX_RECENTS)
        store.saveRecents(recents)
        rememberRemote(song)
        persistRemoteCache()
    }

    fun clearRecents() {
        recents = emptyList()
        store.saveRecents(recents)
        persistRemoteCache()
    }

    fun createPlaylist(name: String, first: Song? = null): Long? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val id = System.currentTimeMillis()
        playlists = playlists + Playlist(id, clean, listOfNotNull(first?.key))
        store.savePlaylists(playlists)
        if (first != null) {
            rememberRemote(first)
            persistRemoteCache()
            toast = Txt.addedToPlaylist(clean)
        }
        return id
    }

    fun renamePlaylist(id: Long, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        playlists = playlists.map { if (it.id == id) it.copy(name = clean) else it }
        store.savePlaylists(playlists)
    }

    fun deletePlaylist(id: Long) {
        playlists = playlists.filter { it.id != id }
        store.savePlaylists(playlists)
        persistRemoteCache()
    }

    fun addToPlaylist(playlistId: Long, song: Song) {
        val target = playlists.firstOrNull { it.id == playlistId } ?: return
        if (song.key in target.songKeys) {
            toast = Txt.alreadyInPlaylist
            return
        }
        playlists = playlists.map { if (it.id == playlistId) it.copy(songKeys = it.songKeys + song.key) else it }
        store.savePlaylists(playlists)
        rememberRemote(song)
        persistRemoteCache()
        toast = Txt.addedToPlaylist(target.name)
    }

    fun removeFromPlaylist(playlistId: Long, songKey: String) {
        playlists = playlists.map {
            if (it.id == playlistId) it.copy(songKeys = it.songKeys.filter { k -> k != songKey }) else it
        }
        store.savePlaylists(playlists)
        persistRemoteCache()
    }

    fun playlistSongs(playlist: Playlist): List<Song> = playlist.songKeys.mapNotNull { songByKey(it) }

    // =====================================================================
    // Online: settings, Discover, search
    // =====================================================================

    private fun effectiveJamendoId(): String = jamendoClientId.ifBlank { BuildConfig.JAMENDO_CLIENT_ID }

    val jamendoConfigured: Boolean get() = effectiveJamendoId().isNotBlank()

    fun saveJamendoClientId(value: String) {
        store.saveJamendoClientId(value)
        jamendoClientId = value.trim()
        toast = Txt.saved
        loadDiscover()
    }

    fun saveAudiusApiKey(value: String) {
        store.saveAudiusApiKey(value)
        audiusApiKey = value.trim()
        loadDiscover()
    }

    fun selectDiscoverSource(source: DiscoverSource) {
        if (source == discoverSource) return
        discoverSource = source
        loadDiscover()
    }

    fun selectDiscoverGenre(index: Int) {
        if (index == discoverGenre) return
        discoverGenre = index
        loadDiscover()
    }

    private fun netMessage(e: Throwable): String = when (e) {
        is UnknownHostException -> Txt.noNetwork
        is IOException -> e.message?.let { Txt.netFailed(it) } ?: Txt.noNetwork
        else -> e.message ?: Txt.unknownError
    }

    private suspend fun fetchBoth(
        wantJamendo: Boolean,
        wantAudius: Boolean,
        jamendo: () -> List<Song>,
        audius: () -> List<Song>,
    ): Triple<List<Song>, List<String>, Boolean> = coroutineScope {
        val notes: MutableList<String> = java.util.Collections.synchronizedList(ArrayList<String>())
        var anyAttempt = false
        var jamendoResult: List<Song> = emptyList()
        var audiusResult: List<Song> = emptyList()
        val jobs = ArrayList<kotlinx.coroutines.Deferred<Unit>>()
        if (wantJamendo) {
            if (!jamendoConfigured) {
                notes.add(Txt.jamendoNeedsId)
            } else {
                anyAttempt = true
                jobs.add(async(Dispatchers.IO) {
                    try {
                        jamendoResult = jamendo()
                    } catch (e: Exception) {
                        notes.add("Jamendo: " + netMessage(e))
                    }
                    Unit
                })
            }
        }
        if (wantAudius) {
            anyAttempt = true
            jobs.add(async(Dispatchers.IO) {
                try {
                    audiusResult = audius()
                } catch (e: Exception) {
                    notes.add("Audius: " + netMessage(e))
                }
                Unit
            })
        }
        jobs.forEach { it.await() }
        // Interleave so both sources are visible at the top.
        val merged = ArrayList<Song>()
        val max = maxOf(jamendoResult.size, audiusResult.size)
        for (i in 0 until max) {
            jamendoResult.getOrNull(i)?.let { merged.add(it) }
            audiusResult.getOrNull(i)?.let { merged.add(it) }
        }
        Triple(merged.distinctBy { it.key }, notes.toList(), anyAttempt)
    }

    fun loadDiscover() {
        discoverJob?.cancel()
        discoverState = NetState.Loading
        val genre = GENRES[discoverGenre]
        val source = discoverSource
        val clientId = effectiveJamendoId()
        val apiKey = audiusApiKey
        discoverJob = viewModelScope.launch {
            val (tracks, notes, attempted) = fetchBoth(
                wantJamendo = source != DiscoverSource.AUDIUS,
                wantAudius = source != DiscoverSource.JAMENDO,
                jamendo = { JamendoApi.trending(clientId, genre.jamendoTag) },
                audius = { AudiusApi.trending(apiKey, genre.audiusGenre) },
            )
            discoverTracks = tracks
            discoverNotes = notes
            discoverState = when {
                tracks.isNotEmpty() -> NetState.Ready
                !attempted -> NetState.Error(Txt.jamendoNeedsId)
                notes.isNotEmpty() -> NetState.Error(notes.joinToString("\n"))
                else -> NetState.Ready
            }
        }
    }

    fun searchOnline(query: String) {
        searchJob?.cancel()
        val q = query.trim()
        if (q.length < 2) {
            onlineResults = emptyList()
            onlineSearchState = NetState.Idle
            return
        }
        onlineSearchState = NetState.Loading
        val clientId = effectiveJamendoId()
        val apiKey = audiusApiKey
        searchJob = viewModelScope.launch {
            val (tracks, notes, attempted) = fetchBoth(
                wantJamendo = true,
                wantAudius = true,
                jamendo = { JamendoApi.search(clientId, q) },
                audius = { AudiusApi.search(apiKey, q) },
            )
            onlineResults = tracks
            onlineSearchState = when {
                tracks.isNotEmpty() -> NetState.Ready
                !attempted -> NetState.Error(Txt.jamendoNeedsId)
                notes.isNotEmpty() -> NetState.Error(notes.joinToString("\n"))
                else -> NetState.Ready
            }
        }
    }

    // =====================================================================
    // Playback
    // =====================================================================

    private fun connectController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, com.sonicglass.app.playback.PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(playerListener)
                if (c.mediaItemCount == 0) {
                    c.shuffleModeEnabled = store.shuffle()
                    c.repeatMode = store.repeatMode()
                }
                connected = true
                syncPlayerState(rebuildQueue = true)
            } catch (e: Exception) {
                toast = Txt.playerConnectFailed
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    private fun startPositionTicker() {
        viewModelScope.launch {
            while (true) {
                val c = controller
                if (c != null && c.isPlaying) {
                    positionMs = c.currentPosition.coerceAtLeast(0L)
                    val d = c.duration
                    if (d != C.TIME_UNSET) durationMs = d.coerceAtLeast(0L)
                }
                delay(300)
            }
        }
    }

    private fun toMediaItem(song: Song): MediaItem {
        val art: Uri? = when {
            song.artworkUrl != null -> Uri.parse(song.artworkUrl)
            song.albumId > 0 -> Uri.parse("content://media/external/audio/albumart/${song.albumId}")
            else -> null
        }
        return MediaItem.Builder()
            .setMediaId(song.key)
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(art)
                    .build()
            )
            .build()
    }

    private fun songFromItem(item: MediaItem): Song {
        songByKey(item.mediaId)?.let { return it }
        val key = item.mediaId
        val source = when {
            key.startsWith("jamendo:") -> Source.JAMENDO
            key.startsWith("audius:") -> Source.AUDIUS
            else -> Source.LOCAL
        }
        val artwork = item.mediaMetadata.artworkUri?.toString()
        return Song(
            key = key,
            title = item.mediaMetadata.title?.toString() ?: Txt.unknownTitle,
            artist = item.mediaMetadata.artist?.toString() ?: MediaStoreScanner.UNKNOWN_ARTIST,
            album = item.mediaMetadata.albumTitle?.toString() ?: MediaStoreScanner.UNKNOWN_ALBUM,
            albumId = 0L,
            track = 0,
            durationMs = 0L,
            dateAddedSec = 0L,
            uriString = item.localConfiguration?.uri?.toString() ?: "",
            path = null,
            source = source,
            artworkUrl = if (source != Source.LOCAL && artwork != null && artwork.startsWith("http")) artwork else null,
        )
    }

    private fun syncPlayerState(rebuildQueue: Boolean) {
        val c = controller ?: return
        isPlaying = c.isPlaying
        isBuffering = c.playbackState == Player.STATE_BUFFERING
        shuffle = c.shuffleModeEnabled
        repeatMode = c.repeatMode
        positionMs = c.currentPosition.coerceAtLeast(0L)
        val d = c.duration
        durationMs = if (d == C.TIME_UNSET) 0L else d.coerceAtLeast(0L)

        val item = c.currentMediaItem
        val newKey = item?.mediaId?.takeIf { it.isNotEmpty() }
        nowPlaying = item?.let { songFromItem(it) }
        currentIndex = if (item == null) -1 else c.currentMediaItemIndex
        if (newKey != currentKey) {
            currentKey = newKey
            loadLyricsFor(nowPlaying)
        }
        if (rebuildQueue) {
            queue = (0 until c.mediaItemCount).map { songFromItem(c.getMediaItemAt(it)) }
        }
    }

    /** Replace the queue with [list] and start playing at [index]. */
    fun playList(list: List<Song>, index: Int, shuffleOn: Boolean? = null) {
        val c = controller
        if (c == null) {
            toast = Txt.playerNotReady
            return
        }
        if (list.isEmpty()) return
        if (shuffleOn != null) {
            c.shuffleModeEnabled = shuffleOn
            store.saveShuffle(shuffleOn)
        }
        c.setMediaItems(list.map { toMediaItem(it) }, index.coerceIn(0, list.lastIndex), 0L)
        c.prepare()
        c.play()
    }

    fun shuffleAll(list: List<Song>) {
        if (list.isEmpty()) return
        playList(list, list.indices.random(), shuffleOn = true)
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(ms: Long) {
        positionMs = ms
        controller?.seekTo(ms)
    }

    fun toggleShuffle() {
        val c = controller ?: return
        val on = !c.shuffleModeEnabled
        c.shuffleModeEnabled = on
        store.saveShuffle(on)
    }

    fun cycleRepeat() {
        val c = controller ?: return
        val nextMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        c.repeatMode = nextMode
        store.saveRepeatMode(nextMode)
    }

    // ---- Queue management ----

    fun playNext(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            playList(listOf(song), 0)
        } else {
            c.addMediaItem(c.currentMediaItemIndex + 1, toMediaItem(song))
            toast = Txt.willPlayNext
        }
    }

    fun addToQueue(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            playList(listOf(song), 0)
        } else {
            c.addMediaItem(toMediaItem(song))
            toast = Txt.addedToQueue
        }
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount && from != to) {
            c.moveMediaItem(from, to)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekToDefaultPosition(index)
            c.play()
        }
    }

    // =====================================================================
    // Lyrics
    // =====================================================================

    private fun loadLyricsFor(song: Song?) {
        lyrics = null
        lyricsUserImported = false
        if (song == null) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { LyricsRepository.load(getApplication(), song) }
            if (currentKey == song.key) {
                lyrics = result?.lyrics
                lyricsUserImported = result?.userImported ?: false
            }
        }
    }

    fun importLyrics(source: Uri) {
        val song = nowPlaying ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { LyricsRepository.import(getApplication(), song, source) }
            if (ok) {
                toast = Txt.lyricsAdded
                loadLyricsFor(song)
            } else {
                toast = Txt.lyricsInvalid
            }
        }
    }

    fun removeImportedLyrics() {
        val song = nowPlaying ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LyricsRepository.removeImported(getApplication(), song) }
            loadLyricsFor(song)
        }
    }

    // =====================================================================

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }

    private companion object {
        const val MAX_RECENTS = 50
        const val RESCAN_INTERVAL_MS = 60_000L
    }
}
