package com.sonicglass.app

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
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
import com.sonicglass.app.lyrics.Lyrics
import com.sonicglass.app.lyrics.LyricsRepository
import com.sonicglass.app.ui.Txt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface LoadState {
    data object NeedsPermission : LoadState
    data object Loading : LoadState
    data object Ready : LoadState
    data class Error(val message: String) : LoadState
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val store = LibraryStore(app)

    // ---------------- Library state ----------------
    var loadState by mutableStateOf<LoadState>(LoadState.Loading); private set
    var permissionGranted by mutableStateOf(hasAudioPermission()); private set
    var notificationsEnabled by mutableStateOf(true); private set
    var songs by mutableStateOf<List<Song>>(emptyList()); private set
    var songsById by mutableStateOf<Map<Long, Song>>(emptyMap()); private set
    var favorites by mutableStateOf(store.favorites()); private set
    var recents by mutableStateOf(store.recents()); private set
    var playlists by mutableStateOf(store.playlists()); private set
    var sortOrder by mutableStateOf(store.sortOrder()); private set
    var toast by mutableStateOf<String?>(null); private set

    // ---------------- Player state ----------------
    var connected by mutableStateOf(false); private set
    var nowPlaying by mutableStateOf<Song?>(null); private set
    var currentSongId by mutableStateOf<Long?>(null); private set
    var isPlaying by mutableStateOf(false); private set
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
            mediaItem?.mediaId?.toLongOrNull()?.let { recordRecent(it) }
        }
    }

    init {
        refreshNotificationState()
        connectController()
        startPositionTicker()
        if (permissionGranted) refreshLibrary() else loadState = LoadState.NeedsPermission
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
    // Library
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
                songsById = found.associateBy { it.id }
                lastScanAt = System.currentTimeMillis()
                loadState = LoadState.Ready
                syncPlayerState(rebuildQueue = true)
            } catch (e: Exception) {
                loadState = LoadState.Error(e.message ?: Txt.unknownError)
            }
        }
    }

    fun songById(id: Long): Song? = songsById[id]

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

    fun toggleFavorite(songId: Long) {
        favorites = if (songId in favorites) favorites - songId else favorites + songId
        store.saveFavorites(favorites)
    }

    private fun recordRecent(songId: Long) {
        recents = (listOf(songId) + recents.filter { it != songId }).take(MAX_RECENTS)
        store.saveRecents(recents)
    }

    fun clearRecents() {
        recents = emptyList()
        store.saveRecents(recents)
    }

    fun createPlaylist(name: String, firstSongId: Long? = null): Long? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val id = System.currentTimeMillis()
        playlists = playlists + Playlist(id, clean, listOfNotNull(firstSongId))
        store.savePlaylists(playlists)
        if (firstSongId != null) toast = Txt.addedToPlaylist(clean)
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
    }

    fun addToPlaylist(playlistId: Long, songId: Long) {
        val target = playlists.firstOrNull { it.id == playlistId } ?: return
        if (songId in target.songIds) {
            toast = Txt.alreadyInPlaylist
            return
        }
        playlists = playlists.map { if (it.id == playlistId) it.copy(songIds = it.songIds + songId) else it }
        store.savePlaylists(playlists)
        toast = Txt.addedToPlaylist(target.name)
    }

    fun removeFromPlaylist(playlistId: Long, songId: Long) {
        playlists = playlists.map {
            if (it.id == playlistId) it.copy(songIds = it.songIds.filter { id -> id != songId }) else it
        }
        store.savePlaylists(playlists)
    }

    fun playlistSongs(playlist: Playlist): List<Song> = playlist.songIds.mapNotNull { songsById[it] }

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
        val art = if (song.albumId > 0) Uri.parse("content://media/external/audio/albumart/${song.albumId}") else null
        return MediaItem.Builder()
            .setMediaId(song.id.toString())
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
        val id = item.mediaId.toLongOrNull() ?: -1L
        return songsById[id] ?: Song(
            id = id,
            title = item.mediaMetadata.title?.toString() ?: Txt.unknownTitle,
            artist = item.mediaMetadata.artist?.toString() ?: MediaStoreScanner.UNKNOWN_ARTIST,
            album = item.mediaMetadata.albumTitle?.toString() ?: MediaStoreScanner.UNKNOWN_ALBUM,
            albumId = 0L,
            track = 0,
            durationMs = 0L,
            dateAddedSec = 0L,
            uriString = item.localConfiguration?.uri?.toString() ?: "",
            path = null,
        )
    }

    private fun syncPlayerState(rebuildQueue: Boolean) {
        val c = controller ?: return
        isPlaying = c.isPlaying
        shuffle = c.shuffleModeEnabled
        repeatMode = c.repeatMode
        positionMs = c.currentPosition.coerceAtLeast(0L)
        val d = c.duration
        durationMs = if (d == C.TIME_UNSET) 0L else d.coerceAtLeast(0L)

        val item = c.currentMediaItem
        val newId = item?.mediaId?.toLongOrNull()
        nowPlaying = item?.let { songFromItem(it) }
        currentIndex = if (item == null) -1 else c.currentMediaItemIndex
        if (newId != currentSongId) {
            currentSongId = newId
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
            if (currentSongId == song.id) {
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
