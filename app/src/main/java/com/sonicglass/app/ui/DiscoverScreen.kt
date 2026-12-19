package com.sonicglass.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicglass.app.DiscoverSource
import com.sonicglass.app.MainViewModel
import com.sonicglass.app.NetState
import com.sonicglass.app.data.Song
import com.sonicglass.app.online.GENRES

@Composable
fun DiscoverScreen(vm: MainViewModel, onPickPlaylist: (Song) -> Unit, onOpenSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(Txt.discoverTitle, Modifier.weight(1f))
            IconButton(onClick = { vm.loadDiscover() }) {
                Icon(Icons.Default.Refresh, contentDescription = Txt.refresh, tint = Mint)
            }
        }
        Text(Txt.discoverSubtitle, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(DiscoverSource.entries.toList()) { _, source ->
                SonicChip(source.label, vm.discoverSource == source) { vm.selectDiscoverSource(source) }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(GENRES) { index, genre ->
                SonicChip(genre.label, vm.discoverGenre == index) { vm.selectDiscoverGenre(index) }
            }
        }
        Spacer(Modifier.height(4.dp))

        val tracks = vm.discoverTracks
        when (val state = vm.discoverState) {
            NetState.Idle, NetState.Loading -> LoadingState(Txt.loadingOnline)
            is NetState.Error -> EmptyState(
                icon = Icons.Default.CloudOff,
                title = Txt.errorOnline,
                body = state.message,
                actionLabel = Txt.retryOnline,
                onAction = { vm.loadDiscover() },
            )
            NetState.Ready -> if (tracks.isEmpty()) {
                EmptyState(Icons.Default.Explore, Txt.discoverEmpty)
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
                    if (vm.discoverNotes.isNotEmpty()) {
                        item {
                            GlassCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                vm.discoverNotes.forEach { note -> Text(note, color = Muted, fontSize = 12.sp) }
                                if (!vm.jamendoConfigured) {
                                    OutlinedButton(onClick = onOpenSettings) { Text(Txt.navSettings, color = Mint) }
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PrimaryButton(Txt.playAll, { vm.playList(tracks, 0, shuffleOn = false) }, icon = Icons.Default.PlayArrow)
                            OutlinedButton(onClick = { vm.shuffleAll(tracks) }) {
                                Icon(Icons.Default.Shuffle, null, tint = Mint, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(Txt.shuffleAll, color = Mint)
                            }
                        }
                    }
                    itemsIndexed(tracks, key = { _, s -> s.key }) { index, song ->
                        SongRow(song, vm, onPickPlaylist, onClick = { vm.playList(tracks, index) })
                    }
                }
            }
        }
    }
}
