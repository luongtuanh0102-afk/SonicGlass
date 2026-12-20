package com.sonicglass.app.ui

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicglass.app.DiscoverSource
import com.sonicglass.app.MainViewModel
import com.sonicglass.app.NetState
import com.sonicglass.app.data.Song
import com.sonicglass.app.online.GENRES

@Composable
fun DiscoverScreen(vm: MainViewModel, onPickPlaylist: (Song) -> Unit, onOpenSettings: () -> Unit) {
    val tracks = vm.discoverTracks
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SONICGLASS", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp)
                    ScreenTitle("Khám phá")
                    Text("Âm nhạc dành riêng cho khoảnh khắc này", color = Muted, fontSize = 12.sp)
                }
                IconButton(onClick = { vm.loadDiscover() }) {
                    Icon(Icons.Default.Refresh, contentDescription = Txt.refresh, tint = Mint)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(DiscoverSource.entries.toList()) { _, source ->
                    SonicChip(source.label, vm.discoverSource == source) { vm.selectDiscoverSource(source) }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(GENRES) { index, genre ->
                    SonicChip(genre.label, vm.discoverGenre == index) { vm.selectDiscoverGenre(index) }
                }
            }
        }

        when (val state = vm.discoverState) {
            NetState.Idle, NetState.Loading -> item {
                GlassCard(Modifier.fillMaxWidth()) {
                    LoadingState(Txt.loadingOnline)
                }
            }
            is NetState.Error -> item {
                GlassCard(Modifier.fillMaxWidth()) {
                    EmptyState(
                        icon = Icons.Default.CloudOff,
                        title = Txt.errorOnline,
                        body = state.message,
                        actionLabel = Txt.retryOnline,
                        onAction = { vm.loadDiscover() },
                    )
                }
            }
            NetState.Ready -> {
                if (tracks.isEmpty()) {
                    item { EmptyState(Icons.Default.Explore, Txt.discoverEmpty) }
                } else {
                    item {
                        val featured = tracks.first()
                        Column(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF174D3B), Color(0xFF10251F), Color(0xFF111923))
                                    )
                                )
                                .glass(RoundedCornerShape(26.dp))
                                .padding(16.dp),
                        ) {
                            Text("GỢI Ý HÔM NAY", color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Artwork(featured, 116.dp, corner = 20.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(featured.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(5.dp))
                                    Text(featured.artist, color = Mint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(10.dp))
                                    PrimaryButton(
                                        "Nghe ngay",
                                        { vm.playList(tracks, 0) },
                                        icon = Icons.Default.PlayArrow,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Đang thịnh hành", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text("Những giai điệu đang được khám phá", color = Muted, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { vm.shuffleAll(tracks) }) {
                                Icon(Icons.Default.Shuffle, null, tint = Mint, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Trộn", color = Mint)
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(tracks.take(10), key = { _, song -> "spotlight:" + song.key }) { index, song ->
                                Column(
                                    Modifier.width(142.dp).clickable { vm.playList(tracks, index) },
                                ) {
                                    Box {
                                        Artwork(song, 142.dp, corner = 20.dp)
                                        Box(
                                            Modifier.align(Alignment.BottomEnd).padding(7.dp)
                                                .size(34.dp).clip(RoundedCornerShape(50))
                                                .background(Emerald),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Default.PlayArrow, null, tint = Color(0xFF07130E))
                                        }
                                    }
                                    Spacer(Modifier.height(7.dp))
                                    Text(song.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(song.artist, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    if (vm.discoverNotes.isNotEmpty()) {
                        item {
                            GlassCard(Modifier.fillMaxWidth()) {
                                vm.discoverNotes.forEach { note ->
                                    Text(note, color = Muted, fontSize = 12.sp)
                                }
                                if (!vm.jamendoConfigured) {
                                    OutlinedButton(onClick = onOpenSettings) {
                                        Text(Txt.navSettings, color = Mint)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Dành cho bạn", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("${tracks.size} bài hát", color = Muted, fontSize = 11.sp)
                        }
                    }
                    itemsIndexed(tracks, key = { _, song -> song.key }) { index, song ->
                        SongRow(song, vm, onPickPlaylist, onClick = { vm.playList(tracks, index) })
                    }
                }
            }
        }
    }
}
