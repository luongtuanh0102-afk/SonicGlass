package com.sonicglass.app.ui

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicglass.app.MainViewModel
import com.sonicglass.app.data.Song
import com.sonicglass.app.data.formatTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// Artwork
// ---------------------------------------------------------------------------

object ArtworkLoader {
    private val cache = LruCache<String, Bitmap>(64)

    suspend fun load(context: Context, song: Song, px: Int): Bitmap? = withContext(Dispatchers.IO) {
        val remoteUrl = song.artworkUrl
        val key = if (remoteUrl != null) remoteUrl else "${song.key}:$px"
        val hit = cache.get(key)
        if (hit != null) return@withContext hit
        val bitmap = runCatching {
            if (remoteUrl != null) {
                downloadBitmap(remoteUrl)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(song.uri, Size(px, px), null)
            } else {
                legacyAlbumArt(context, song)
            }
        }.getOrNull()
        if (bitmap != null) cache.put(key, bitmap)
        bitmap
    }

    private fun downloadBitmap(url: String): Bitmap? {
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("User-Agent", "SonicGlass/1.0 (Android)")
            if (conn.responseCode !in 200..299) return null
            return conn.inputStream.use { BitmapFactory.decodeStream(it) }
        } finally {
            conn.disconnect()
        }
    }

    private fun legacyAlbumArt(context: Context, song: Song): Bitmap? {
        if (song.albumId <= 0) return null
        val art = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), song.albumId)
        return context.contentResolver.openInputStream(art)?.use { BitmapFactory.decodeStream(it) }
    }
}

/** Album art if the file has any, otherwise a glass tile with a note icon. */
@Composable
fun Artwork(song: Song?, size: Dp, modifier: Modifier = Modifier, corner: Dp = 12.dp) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(32)
    val bitmap by produceState<ImageBitmap?>(initialValue = null, song?.key, px) {
        value = if (song == null) null else ArtworkLoader.load(context, song, px)?.asImageBitmap()
    }
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Color(0xFF1D8B61), Color(0xFF10251C)))),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            Image(bitmap = b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else {
            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Mint, modifier = Modifier.size(size / 2))
        }
    }
}

// ---------------------------------------------------------------------------
// Song row
// ---------------------------------------------------------------------------

@Composable
fun SongRow(
    song: Song,
    vm: MainViewModel,
    onPickPlaylist: (Song) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    extraMenu: List<Pair<String, () -> Unit>> = emptyList(),
) {
    val isCurrent = vm.currentKey == song.key
    val isFavorite = song.key in vm.favorites
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(song, 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = if (isCurrent) Emerald else Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist + (if (song.durationMs > 0) "  •  " + formatTime(song.durationMs) else "") +
                    (if (song.isRemote) "  •  " + song.source.label else ""),
                color = Muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isFavorite) {
            Icon(Icons.Default.Favorite, contentDescription = null, tint = Emerald, modifier = Modifier.size(16.dp))
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = Txt.more, tint = Mint)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(Txt.playNext) },
                    onClick = { menuOpen = false; vm.playNext(song) },
                )
                DropdownMenuItem(
                    text = { Text(Txt.addToQueue) },
                    onClick = { menuOpen = false; vm.addToQueue(song) },
                )
                DropdownMenuItem(
                    text = { Text(if (isFavorite) Txt.removeFromFavorites else Txt.addToFavorites) },
                    onClick = { menuOpen = false; vm.toggleFavorite(song) },
                )
                DropdownMenuItem(
                    text = { Text(Txt.addToPlaylist) },
                    onClick = { menuOpen = false; onPickPlaylist(song) },
                )
                extraMenu.forEach { (label, action) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = { menuOpen = false; action() },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// States
// ---------------------------------------------------------------------------

@Composable
fun LoadingState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator(color = Emerald)
        Text(message, color = Mint, textAlign = TextAlign.Center)
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String? = null,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Emerald, modifier = Modifier.size(44.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        if (body != null) {
            Text(body, color = Muted, textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(6.dp))
            PrimaryButton(actionLabel, onAction)
        }
    }
}

@Composable
fun PrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initial: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelSolid,
        title = { Text(title, color = Color.White) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(60) },
                singleLine = true,
                label = { Text(label) },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text(confirmLabel, color = if (text.isNotBlank()) Emerald else Muted)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(Txt.cancel, color = Mint) } },
    )
}

@Composable
fun ConfirmDialog(message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelSolid,
        text = { Text(message, color = Color.White) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(Txt.cancel, color = Mint) } },
    )
}

@Composable
fun PlaylistPickerDialog(song: Song, vm: MainViewModel, onDismiss: () -> Unit) {
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        TextInputDialog(
            title = Txt.playlistNew,
            label = Txt.playlistName,
            initial = "",
            confirmLabel = Txt.create,
            onConfirm = { name ->
                vm.createPlaylist(name, song)
                onDismiss()
            },
            onDismiss = { creating = false },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelSolid,
        title = { Text(Txt.choosePlaylist, color = Color.White) },
        text = {
            LazyColumn {
                items(vm.playlists, key = { it.id }) { p ->
                    Text(
                        p.name,
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.addToPlaylist(p.id, song); onDismiss() }
                            .padding(vertical = 14.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { creating = true }) { Text(Txt.playlistNew, color = Emerald) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(Txt.cancel, color = Mint) } },
    )
}


// ---------------------------------------------------------------------------
// Shared small pieces
// ---------------------------------------------------------------------------

@Composable
fun SonicChip(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            labelColor = Color.LightGray,
            selectedContainerColor = Emerald.copy(alpha = 0.22f),
            selectedLabelColor = Mint,
        ),
    )
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text.uppercase(),
        color = Mint,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp),
    )
}

fun openUrl(context: Context, url: String) {
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
