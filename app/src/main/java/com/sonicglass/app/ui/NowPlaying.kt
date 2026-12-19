package com.sonicglass.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.sonicglass.app.MainViewModel
import com.sonicglass.app.data.Song
import com.sonicglass.app.data.formatTime

// ---------------------------------------------------------------------------
// Mini player (above the bottom bar)
// ---------------------------------------------------------------------------

@Composable
fun MiniPlayer(vm: MainViewModel, onOpen: () -> Unit) {
    val song = vm.nowPlaying ?: return
    val fraction = if (vm.durationMs > 0) (vm.positionMs.toFloat() / vm.durationMs).coerceIn(0f, 1f) else 0f
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .glass(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(song, 44.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = Mint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { vm.previous() }) {
                Icon(Icons.Default.SkipPrevious, contentDescription = Txt.previous, tint = Mint)
            }
            IconButton(onClick = { vm.togglePlayPause() }) {
                Icon(
                    if (vm.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (vm.isPlaying) Txt.pause else Txt.play,
                    tint = Emerald,
                    modifier = Modifier.size(30.dp),
                )
            }
            IconButton(onClick = { vm.next() }) {
                Icon(Icons.Default.SkipNext, contentDescription = Txt.next, tint = Mint)
            }
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = Emerald,
            trackColor = Color.White.copy(alpha = 0.08f),
        )
    }
}

// ---------------------------------------------------------------------------
// Full-screen Now Playing
// ---------------------------------------------------------------------------

@Composable
fun NowPlayingScreen(vm: MainViewModel, onClose: () -> Unit, onPickPlaylist: (Song) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val song = vm.nowPlaying
    val pages = listOf(Txt.pageNowPlaying, Txt.pageQueue, Txt.pageLyrics)

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = Txt.close, tint = Mint, modifier = Modifier.size(32.dp))
            }
            Text(
                Txt.nowPlayingTitle.uppercase(),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = Mint,
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(48.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            pages.forEachIndexed { i, label ->
                FilterChip(
                    selected = page == i,
                    onClick = { page = i },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        labelColor = Color.LightGray,
                        selectedContainerColor = Emerald.copy(alpha = 0.22f),
                        selectedLabelColor = Mint,
                    ),
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (page) {
                0 -> PlayerPage(vm, song, onPickPlaylist)
                1 -> QueuePage(vm)
                else -> LyricsPage(vm)
            }
        }
    }
}

@Composable
private fun PlayerPage(vm: MainViewModel, song: Song?, onPickPlaylist: (Song) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val duration = vm.durationMs
    val maxValue = if (duration > 0) duration.toFloat() else 1f
    val shown = if (dragging) dragValue else vm.positionMs.toFloat().coerceIn(0f, maxValue)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artSize = minOf(maxWidth, maxHeight * 0.48f)
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Artwork(song, artSize, corner = 28.dp)

            Column(Modifier.fillMaxWidth()) {
                Text(
                    song?.title ?: "",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    (song?.artist ?: "") + (if (vm.isBuffering) "  •  " + Txt.buffering else ""),
                    color = Mint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (song != null && song.isRemote) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(song.source.label, color = Muted, fontSize = 12.sp)
                        val license = song.licenseUrl
                        val share = song.shareUrl
                        if (license != null) {
                            TextButton(onClick = { openUrl(context, license) }) { Text(Txt.openLicense, color = Emerald, fontSize = 12.sp) }
                        }
                        if (share != null) {
                            TextButton(onClick = { openUrl(context, share) }) { Text(Txt.openSource, color = Emerald, fontSize = 12.sp) }
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth()) {
                Slider(
                    value = shown,
                    onValueChange = { dragging = true; dragValue = it },
                    onValueChangeFinished = { vm.seekTo(dragValue.toLong()); dragging = false },
                    valueRange = 0f..maxValue,
                    enabled = duration > 0,
                    colors = SliderDefaults.colors(
                        thumbColor = Emerald,
                        activeTrackColor = Emerald,
                        inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                    ),
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(shown.toLong()), color = Muted, fontSize = 12.sp)
                    Text(formatTime(duration), color = Muted, fontSize = 12.sp)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                val shuffleTint by animateColorAsState(if (vm.shuffle) Emerald else Muted, label = "shuffle")
                val repeatTint by animateColorAsState(
                    if (vm.repeatMode == Player.REPEAT_MODE_OFF) Muted else Emerald, label = "repeat"
                )
                IconButton(onClick = { vm.toggleShuffle() }) {
                    Icon(Icons.Default.Shuffle, contentDescription = Txt.shuffle, tint = shuffleTint)
                }
                IconButton(onClick = { vm.previous() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = Txt.previous, tint = Color.White, modifier = Modifier.size(36.dp))
                }
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(Emerald).clickable { vm.togglePlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (vm.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (vm.isPlaying) Txt.pause else Txt.play,
                        tint = Ink,
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(onClick = { vm.next() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = Txt.next, tint = Color.White, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { vm.cycleRepeat() }) {
                    Icon(
                        if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = Txt.repeat,
                        tint = repeatTint,
                    )
                }
            }

            if (song != null) {
                val isFavorite = song.key in vm.favorites
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    IconButton(onClick = { vm.toggleFavorite(song) }) {
                        Icon(
                            if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) Txt.removeFromFavorites else Txt.addToFavorites,
                            tint = if (isFavorite) Emerald else Mint,
                        )
                    }
                    IconButton(onClick = { onPickPlaylist(song) }) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = Txt.addToPlaylist, tint = Mint)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePage(vm: MainViewModel) {
    val queue = vm.queue
    if (queue.isEmpty()) {
        EmptyState(Icons.Default.QueueMusic, Txt.pageQueue, Txt.queueEmpty)
        return
    }
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        if (vm.currentIndex in queue.indices) listState.scrollToItem((vm.currentIndex - 2).coerceAtLeast(0))
    }
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 12.dp)) {
        itemsIndexed(queue) { index, song ->
            val isCurrent = index == vm.currentIndex
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isCurrent) Emerald.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { vm.jumpToQueueIndex(index) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(song, 40.dp, corner = 10.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        song.title,
                        color = if (isCurrent) Emerald else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(song.artist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { vm.moveInQueue(index, index - 1) }, enabled = index > 0) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = Txt.moveUp, tint = if (index > 0) Mint else Muted.copy(alpha = 0.3f))
                }
                IconButton(onClick = { vm.moveInQueue(index, index + 1) }, enabled = index < queue.lastIndex) {
                    Icon(
                        Icons.Default.ArrowDownward,
                        contentDescription = Txt.moveDown,
                        tint = if (index < queue.lastIndex) Mint else Muted.copy(alpha = 0.3f),
                    )
                }
                IconButton(onClick = { vm.removeFromQueue(index) }) {
                    Icon(Icons.Default.Close, contentDescription = Txt.removeFromQueue, tint = Mint)
                }
            }
        }
    }
}

@Composable
private fun LyricsPage(vm: MainViewModel) {
    val lyrics = vm.lyrics
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importLyrics(uri)
    }
    if (vm.nowPlaying == null) {
        EmptyState(Icons.Default.Notes, Txt.lyricsNoneTitle)
        return
    }
    if (lyrics == null) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            EmptyState(
                Icons.Default.Notes, Txt.lyricsNoneTitle, Txt.lyricsNoneBody,
                actionLabel = Txt.lyricsAdd,
                onAction = { picker.launch(arrayOf("*/*")) },
            )
        }
        return
    }

    val activeIndex by remember(lyrics) {
        derivedStateOf { if (lyrics.synced) lyrics.lines.indexOfLast { it.timeMs <= vm.positionMs } else -1 }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
    }

    Column(Modifier.fillMaxSize()) {
        if (!lyrics.synced) {
            Text(Txt.lyricsPlainNote, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(lyrics.lines) { index, line ->
                val active = index == activeIndex
                val color by animateColorAsState(
                    when {
                        !lyrics.synced -> Color.White
                        active -> Emerald
                        else -> Color.White.copy(alpha = 0.45f)
                    },
                    label = "lyric",
                )
                Text(
                    line.text.ifEmpty { "♪" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { m -> if (lyrics.synced) m.clickable { vm.seekTo(line.timeMs) } else m },
                    color = color,
                    fontSize = if (active) 22.sp else 18.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (vm.lyricsUserImported) {
            TextButton(onClick = { vm.removeImportedLyrics() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(Txt.lyricsRemove, color = Mint)
            }
        }
    }
}
