package com.sonicglass.app.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicglass.app.MainViewModel
import com.sonicglass.app.data.Song
import com.sonicglass.app.data.groupAlbums

private const val TAB_DISCOVER = 0
private const val TAB_LIBRARY = 1
private const val TAB_SEARCH = 2
private const val TAB_PLAYLISTS = 3
private const val TAB_SETTINGS = 4

@Composable
fun SonicRoot(vm: MainViewModel) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(TAB_DISCOVER) }
    // Detail route: "artist:<name>", "album:<id>:<title>", "playlist:<id>" or null.
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var pickerSong by remember { mutableStateOf<Song?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.onPermissionResult()
    }

    LaunchedEffect(vm.toast) {
        val message = vm.toast
        if (message != null) {
            vm.consumeToast()
            snackbar.showSnackbar(message)
        }
    }
    // Ask once for notification permission (Android 13+), after the library permission is granted.
    LaunchedEffect(vm.permissionGranted) {
        if (vm.permissionGranted && vm.shouldAskNotificationPermission()) {
            permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
        }
    }

    BackHandler(enabled = nowPlayingOpen) { nowPlayingOpen = false }
    BackHandler(enabled = !nowPlayingOpen && detail != null) { detail = null }
    BackHandler(enabled = vm.externalSong != null) { vm.closeExternal() }

    GlassBackground {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).imePadding()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (!vm.permissionGranted) {
                        PermissionScreen(
                            onRequest = {
                                permissionLauncher.launch(arrayOf(vm.audioPermissionName()))
                            },
                            onOpenSettings = { openAppDetailsSettings(context) },
                        )
                    } else {
                        val d = detail
                        if (d != null) {
                            DetailRouter(vm, d, onBack = { detail = null }, onPickPlaylist = { pickerSong = it })
                        } else {
                            Crossfade(targetState = tab, label = "tabs") { current ->
                                when (current) {
                                    TAB_DISCOVER -> DiscoverScreen(vm, onPickPlaylist = { pickerSong = it }, onOpenSettings = { tab = TAB_SETTINGS })
                                    TAB_LIBRARY -> LibraryScreen(vm, onOpenDetail = { detail = it }, onPickPlaylist = { pickerSong = it })
                                    TAB_SEARCH -> SearchScreen(vm, onPickPlaylist = { pickerSong = it })
                                    TAB_PLAYLISTS -> PlaylistsScreen(vm, onOpen = { detail = "playlist:$it" })
                                    else -> SettingsScreen(vm)
                                }
                            }
                        }
                    }
                }
                if (vm.permissionGranted) {
                    MiniPlayer(vm, onOpen = { nowPlayingOpen = true })
                    BottomBar(selected = tab, onSelect = { tab = it; detail = null })
                }
            }

            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 150.dp))

            AnimatedVisibility(
                visible = nowPlayingOpen,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                GlassBackground {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
                        NowPlayingScreen(vm, onClose = { nowPlayingOpen = false }, onPickPlaylist = { pickerSong = it })
                    }
                }
            }

            vm.externalSong?.let { song -> ExternalPlayerOverlay(vm, song) }
        }
    }

    pickerSong?.let { song ->
        PlaylistPickerDialog(song, vm, onDismiss = { pickerSong = null })
    }
}

@Composable
private fun DetailRouter(vm: MainViewModel, route: String, onBack: () -> Unit, onPickPlaylist: (Song) -> Unit) {
    when {
        route.startsWith("artist:") -> {
            val name = route.removePrefix("artist:")
            val songs = remember(vm.songs, name) { vm.songs.filter { it.artist == name }.sortedBy { it.title.lowercase() } }
            CollectionDetailScreen(
                title = name,
                subtitle = Txt.songCount(songs.size),
                songs = songs,
                vm = vm,
                onBack = onBack,
                onPickPlaylist = onPickPlaylist,
            )
        }
        route.startsWith("album:") -> {
            val rest = route.removePrefix("album:")
            val id = rest.substringBefore(':').toLongOrNull() ?: 0L
            val title = rest.substringAfter(':')
            val album = remember(vm.songs, id, title) { groupAlbums(vm.songs).firstOrNull { it.id == id && it.title == title } }
            CollectionDetailScreen(
                title = title,
                subtitle = album?.artist ?: "",
                songs = album?.songs ?: emptyList(),
                vm = vm,
                onBack = onBack,
                onPickPlaylist = onPickPlaylist,
            )
        }
        route.startsWith("playlist:") -> {
            val id = route.removePrefix("playlist:").toLongOrNull()
            if (id == null) {
                LaunchedEffect(Unit) { onBack() }
            } else {
                PlaylistDetailScreen(vm, id, onBack, onPickPlaylist)
            }
        }
        else -> LaunchedEffect(Unit) { onBack() }
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val items: List<Triple<Int, ImageVector, String>> = listOf(
        Triple(TAB_DISCOVER, Icons.Default.Explore, Txt.navDiscover),
        Triple(TAB_LIBRARY, Icons.Default.LibraryMusic, Txt.navLibrary),
        Triple(TAB_SEARCH, Icons.Default.Search, Txt.navSearch),
        Triple(TAB_PLAYLISTS, Icons.Default.PlaylistPlay, Txt.navPlaylists),
        Triple(TAB_SETTINGS, Icons.Default.Settings, Txt.navSettings),
    )
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .glass(RoundedCornerShape(26.dp))
            .padding(horizontal = 3.dp, vertical = 5.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (index, icon, label) ->
            val isSelected = selected == index
            val tint by animateColorAsState(if (isSelected) Mint else Muted, label = "navtint")
            Column(
                Modifier.weight(1f)
                    .clip(RoundedCornerShape(19.dp))
                    .background(if (isSelected) Emerald.copy(alpha = 0.17f) else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 2.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
                Text(label, color = tint, fontSize = 9.sp, maxLines = 1)
            }
        }
    }
}
