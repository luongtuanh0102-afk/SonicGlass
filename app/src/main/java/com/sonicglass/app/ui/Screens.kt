package com.sonicglass.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicglass.app.LoadState
import com.sonicglass.app.NetState
import com.sonicglass.app.MainViewModel
import com.sonicglass.app.data.Song
import com.sonicglass.app.data.SortOrder
import com.sonicglass.app.data.filterSongs
import com.sonicglass.app.data.groupAlbums
import com.sonicglass.app.data.groupArtists
import com.sonicglass.app.data.sortSongs

private fun SortOrder.label(): String = when (this) {
    SortOrder.TITLE -> Txt.sortTitle
    SortOrder.ARTIST -> Txt.sortArtist
    SortOrder.NEWEST -> Txt.sortNewest
    SortOrder.DURATION -> Txt.sortDuration
}

// ---------------------------------------------------------------------------
// Permission
// ---------------------------------------------------------------------------

@Composable
fun PermissionScreen(onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = Emerald, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text(Txt.permissionTitle, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(Txt.permissionBody, color = Mint)
        Spacer(Modifier.height(22.dp))
        PrimaryButton(Txt.permissionGrant, onRequest, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text(Txt.permissionOpenSettings, color = Mint)
        }
        Spacer(Modifier.height(14.dp))
        Text(Txt.permissionHint, color = Muted, fontSize = 12.sp)
    }
}

// ---------------------------------------------------------------------------
// Library
// ---------------------------------------------------------------------------

@Composable
fun LibraryScreen(vm: MainViewModel, onOpenDetail: (String) -> Unit, onPickPlaylist: (Song) -> Unit) {
    var section by rememberSaveable { mutableIntStateOf(0) }
    var sortMenu by remember { mutableStateOf(false) }

    val sorted = remember(vm.songs, vm.sortOrder) { sortSongs(vm.songs, vm.sortOrder) }
    val artists = remember(vm.songs) { groupArtists(vm.songs) }
    val albums = remember(vm.songs) { groupAlbums(vm.songs) }
    val favorites = remember(vm.favorites, vm.songsByKey, vm.remoteCache) { vm.favorites.toList().reversed().mapNotNull { vm.songByKey(it) } }
    val recents = remember(vm.recents, vm.songsByKey, vm.remoteCache) { vm.recents.mapNotNull { vm.songByKey(it) } }
    val sections = listOf(
        Txt.sectionSongs, Txt.sectionArtists, Txt.sectionAlbums, Txt.sectionFavorites, Txt.sectionRecents
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(Emerald, DeepEmerald))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Ink) }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("SONIC GLASS", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text(Txt.tagline, color = Mint, fontSize = 9.sp, letterSpacing = 1.5.sp)
            }
            IconButton(onClick = { vm.refreshLibrary() }) {
                Icon(Icons.Default.Refresh, contentDescription = Txt.refresh, tint = Mint)
            }
            Box {
                IconButton(onClick = { sortMenu = true }) {
                    Icon(Icons.Default.Sort, contentDescription = Txt.sort, tint = Mint)
                }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    SortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = { Text(order.label()) },
                            trailingIcon = {
                                if (order == vm.sortOrder) Icon(Icons.Default.Check, null, tint = Emerald)
                            },
                            onClick = { sortMenu = false; vm.changeSortOrder(order) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(sections) { index, label ->
                FilterChip(
                    selected = section == index,
                    onClick = { section = index },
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
        Spacer(Modifier.height(8.dp))

        when (val state = vm.loadState) {
            LoadState.Loading, LoadState.NeedsPermission -> LoadingState(Txt.loadingLibrary)
            is LoadState.Error -> EmptyState(
                icon = Icons.Default.LibraryMusic,
                title = Txt.errorLibrary,
                body = state.message,
                actionLabel = Txt.retry,
                onAction = { vm.refreshLibrary() },
            )
            LoadState.Ready -> when (section) {
                0 -> SongsSection(
                    list = sorted, vm = vm, onPickPlaylist = onPickPlaylist, showPlayButtons = true,
                    emptyIcon = Icons.Default.LibraryMusic, emptyTitle = Txt.emptyLibraryTitle,
                    emptyBody = Txt.emptyLibraryBody,
                    emptyActionLabel = Txt.refresh, onEmptyAction = { vm.refreshLibrary() },
                )
                1 -> if (artists.isEmpty()) {
                    EmptyState(Icons.Default.Person, Txt.emptyArtists)
                } else LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
                    items(artists, key = { it.name }) { artist ->
                        GroupRow(
                            title = artist.name,
                            subtitle = Txt.songCount(artist.songs.size),
                            leading = {
                                Box(
                                    Modifier.size(48.dp).clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Color(0xFF1D8B61), Color(0xFF10251C)))),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Default.Person, null, tint = Mint) }
                            },
                            onClick = { onOpenDetail("artist:" + artist.name) },
                        )
                    }
                }
                2 -> if (albums.isEmpty()) {
                    EmptyState(Icons.Default.LibraryMusic, Txt.emptyAlbums)
                } else LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
                    items(albums, key = { it.id.toString() + "|" + it.title }) { album ->
                        GroupRow(
                            title = album.title,
                            subtitle = album.artist + "  •  " + Txt.songCount(album.songs.size),
                            leading = { Artwork(album.songs.first(), 48.dp) },
                            onClick = { onOpenDetail("album:" + album.id + ":" + album.title) },
                        )
                    }
                }
                3 -> SongsSection(
                    list = favorites, vm = vm, onPickPlaylist = onPickPlaylist, showPlayButtons = true,
                    emptyIcon = Icons.Default.Favorite, emptyTitle = Txt.sectionFavorites, emptyBody = Txt.emptyFavorites,
                )
                else -> SongsSection(
                    list = recents, vm = vm, onPickPlaylist = onPickPlaylist, showPlayButtons = false,
                    emptyIcon = Icons.Default.History, emptyTitle = Txt.sectionRecents, emptyBody = Txt.emptyRecents,
                    headerAction = if (recents.isEmpty()) null else Txt.clearRecents to { vm.clearRecents() },
                )
            }
        }
    }
}

@Composable
private fun GroupRow(
    title: String,
    subtitle: String,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SongsSection(
    list: List<Song>,
    vm: MainViewModel,
    onPickPlaylist: (Song) -> Unit,
    showPlayButtons: Boolean,
    emptyIcon: androidx.compose.ui.graphics.vector.ImageVector,
    emptyTitle: String,
    emptyBody: String?,
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    headerAction: Pair<String, () -> Unit>? = null,
) {
    LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
        if (list.isEmpty()) {
            item { EmptyState(emptyIcon, emptyTitle, emptyBody, actionLabel = emptyActionLabel, onAction = onEmptyAction) }
        } else {
            if (showPlayButtons) {
                item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton(Txt.playAll, { vm.playList(list, 0, shuffleOn = false) }, icon = Icons.Default.PlayArrow)
                        OutlinedButton(onClick = { vm.shuffleAll(list) }) {
                            Icon(Icons.Default.Shuffle, null, tint = Mint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(Txt.shuffleAll, color = Mint)
                        }
                    }
                }
            }
            if (headerAction != null) {
                item {
                    TextButton(onClick = headerAction.second) { Text(headerAction.first, color = Mint) }
                }
            }
            itemsIndexed(list, key = { _, s -> s.key }) { index, song ->
                SongRow(song, vm, onPickPlaylist, onClick = { vm.playList(list, index) })
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------

@Composable
fun SearchScreen(vm: MainViewModel, onPickPlaylist: (Song) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val local = remember(query, vm.songs, vm.sortOrder) { sortSongs(filterSongs(vm.songs, query), vm.sortOrder) }
    LaunchedEffect(query) {
        delay(500)
        vm.searchOnline(query)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        ScreenTitle(Txt.navSearch)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(Txt.searchHint) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        )
        Spacer(Modifier.height(8.dp))
        if (query.isBlank()) {
            EmptyState(Icons.Default.Search, Txt.searchPrompt, Txt.searchOnlineHint)
        } else {
            val online = vm.onlineResults
            LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
                if (local.isNotEmpty()) {
                    item { SectionHeader(Txt.localResultsTitle) }
                    itemsIndexed(local, key = { _, s -> s.key }) { index, song ->
                        SongRow(song, vm, onPickPlaylist, onClick = { vm.playList(local, index) })
                    }
                }
                item { SectionHeader(Txt.onlineResultsTitle) }
                when (val state = vm.onlineSearchState) {
                    NetState.Loading -> item { LoadingState(Txt.loadingOnline) }
                    is NetState.Error -> item {
                        EmptyState(
                            Icons.Default.Search, Txt.errorOnline, state.message,
                            actionLabel = Txt.retryOnline, onAction = { vm.searchOnline(query) },
                        )
                    }
                    else -> if (online.isEmpty()) {
                        if (query.trim().length >= 2) item { EmptyState(Icons.Default.Search, Txt.searchNoResults) }
                    } else {
                        itemsIndexed(online, key = { _, s -> "online:" + s.key }) { index, song ->
                            SongRow(song, vm, onPickPlaylist, onClick = { vm.playList(online, index) })
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Playlists
// ---------------------------------------------------------------------------

@Composable
fun PlaylistsScreen(vm: MainViewModel, onOpen: (Long) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        TextInputDialog(
            title = Txt.playlistNew,
            label = Txt.playlistName,
            initial = "",
            confirmLabel = Txt.create,
            onConfirm = { name -> vm.createPlaylist(name); creating = false },
            onDismiss = { creating = false },
        )
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(Txt.playlistsTitle, Modifier.weight(1f))
            IconButton(onClick = { creating = true }) {
                Icon(Icons.Default.Add, contentDescription = Txt.playlistNew, tint = Emerald)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (vm.playlists.isEmpty()) {
            EmptyState(
                Icons.Default.PlaylistPlay, Txt.playlistsTitle, Txt.playlistsEmpty,
                actionLabel = Txt.playlistNew, onAction = { creating = true },
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
                items(vm.playlists, key = { it.id }) { p ->
                    val count = remember(p, vm.songsByKey, vm.remoteCache) { vm.playlistSongs(p).size }
                    GroupRow(
                        title = p.name,
                        subtitle = Txt.songCount(count),
                        leading = {
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF1D8B61), Color(0xFF10251C)))),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Default.PlaylistPlay, null, tint = Mint) }
                        },
                        onClick = { onOpen(p.id) },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Detail (artist / album / playlist)
// ---------------------------------------------------------------------------

@Composable
fun CollectionDetailScreen(
    title: String,
    subtitle: String,
    songs: List<Song>,
    vm: MainViewModel,
    onBack: () -> Unit,
    onPickPlaylist: (Song) -> Unit,
    headerMenu: List<Pair<String, () -> Unit>> = emptyList(),
    rowExtraMenu: (Song) -> List<Pair<String, () -> Unit>> = { emptyList() },
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Txt.back, tint = Mint)
            }
            Column(Modifier.weight(1f)) {
                ScreenTitle(title)
                Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (headerMenu.isNotEmpty()) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = Txt.more, tint = Mint)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        headerMenu.forEach { (label, action) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { menuOpen = false; action() })
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (songs.isEmpty()) {
            EmptyState(Icons.Default.LibraryMusic, Txt.emptyCollection)
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton(Txt.playAll, { vm.playList(songs, 0, shuffleOn = false) }, icon = Icons.Default.PlayArrow)
                        OutlinedButton(onClick = { vm.shuffleAll(songs) }) {
                            Icon(Icons.Default.Shuffle, null, tint = Mint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(Txt.shuffleAll, color = Mint)
                        }
                    }
                }
                itemsIndexed(songs, key = { _, s -> s.key }) { index, song ->
                    SongRow(
                        song, vm, onPickPlaylist,
                        onClick = { vm.playList(songs, index) },
                        extraMenu = rowExtraMenu(song),
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    vm: MainViewModel,
    playlistId: Long,
    onBack: () -> Unit,
    onPickPlaylist: (Song) -> Unit,
) {
    val playlist = vm.playlists.firstOrNull { it.id == playlistId }
    if (playlist == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val songs = remember(playlist, vm.songsByKey, vm.remoteCache) { vm.playlistSongs(playlist) }

    if (renaming) {
        TextInputDialog(
            title = Txt.playlistRename,
            label = Txt.playlistName,
            initial = playlist.name,
            confirmLabel = Txt.save,
            onConfirm = { vm.renamePlaylist(playlist.id, it); renaming = false },
            onDismiss = { renaming = false },
        )
    }
    if (deleting) {
        ConfirmDialog(
            message = Txt.confirmDeletePlaylist(playlist.name),
            confirmLabel = Txt.delete,
            onConfirm = { deleting = false; vm.deletePlaylist(playlist.id) },
            onDismiss = { deleting = false },
        )
    }
    CollectionDetailScreen(
        title = playlist.name,
        subtitle = Txt.songCount(songs.size),
        songs = songs,
        vm = vm,
        onBack = onBack,
        onPickPlaylist = onPickPlaylist,
        headerMenu = listOf(
            Txt.playlistRename to { renaming = true },
            Txt.playlistDelete to { deleting = true },
        ),
        rowExtraMenu = { song -> listOf(Txt.removeFromPlaylist to { vm.removeFromPlaylist(playlist.id, song.key) }) },
    )
}

// ---------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(0.dp))
        ScreenTitle(Txt.settingsTitle, Modifier.padding(top = 14.dp))

        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel(Txt.settingsSortSection)
            SortOrder.entries.forEach { order ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.changeSortOrder(order) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = vm.sortOrder == order,
                        onClick = { vm.changeSortOrder(order) },
                        colors = RadioButtonDefaults.colors(selectedColor = Emerald, unselectedColor = Muted),
                    )
                    Text(order.label(), color = Color.White)
                }
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel(Txt.settingsLibrarySection)
            Text(Txt.scannedCount(vm.songs.size), color = Color.White)
            Spacer(Modifier.height(10.dp))
            PrimaryButton(Txt.refresh, { vm.refreshLibrary() }, icon = Icons.Default.Refresh)
        }

        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel(Txt.settingsNotifSection)
            Text(if (vm.notificationsEnabled) Txt.notifOn else Txt.notifOff, color = Color.White)
            if (!vm.notificationsEnabled) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                }) { Text(Txt.notifOpenSettings, color = Mint) }
            }
        }

        var jamendoId by rememberSaveable { mutableStateOf(vm.jamendoClientId) }
        var audiusKey by rememberSaveable { mutableStateOf(vm.audiusApiKey) }
        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel(Txt.settingsOnlineSection)
            Text(Txt.jamendoHelp, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = jamendoId,
                onValueChange = { jamendoId = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(Txt.jamendoLabel) },
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = audiusKey,
                onValueChange = { audiusKey = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(Txt.audiusLabel) },
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton(Txt.save, {
                vm.saveJamendoClientId(jamendoId)
                vm.saveAudiusApiKey(audiusKey)
            })
            Spacer(Modifier.height(8.dp))
            Text(Txt.attributionJamendo, color = Muted, fontSize = 11.sp)
            Text(Txt.attributionAudius, color = Muted, fontSize = 11.sp)
        }

        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel(Txt.settingsAboutSection)
            Text(Txt.aboutBody, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(Txt.version(version), color = Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
    Spacer(Modifier.height(8.dp))
}

fun openAppDetailsSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
