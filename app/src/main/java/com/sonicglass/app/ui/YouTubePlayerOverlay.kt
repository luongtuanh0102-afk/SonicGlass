package com.sonicglass.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.sonicglass.app.MainViewModel
import com.sonicglass.app.data.Song

/**
 * Plays a YouTube song with YouTube's official embedded player. The player stays visible
 * and pauses when the app goes to the background, as YouTube's terms require.
 */
@Composable
fun YouTubePlayerOverlay(vm: MainViewModel, song: Song) {
    val videoId = song.youtubeId ?: return
    GlassBackground {
        Column(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Txt.youtubePlayerTitle,
                    color = Mint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { vm.closeYouTube() }) {
                    Icon(Icons.Default.Close, contentDescription = Txt.close, tint = Color.White)
                }
            }

            // A new view per video keeps the player simple and avoids stale state.
            key(videoId) {
                AndroidView(
                    factory = { ctx ->
                        YouTubePlayerView(ctx).apply {
                            enableAutomaticInitialization = false
                            (ctx as? LifecycleOwner)?.lifecycle?.addObserver(this)
                            initialize(
                                object : AbstractYouTubePlayerListener() {
                                    override fun onReady(youTubePlayer: YouTubePlayer) {
                                        youTubePlayer.loadVideo(videoId, 0f)
                                    }

                                    override fun onStateChange(
                                        youTubePlayer: YouTubePlayer,
                                        state: PlayerConstants.PlayerState,
                                    ) {
                                        if (state == PlayerConstants.PlayerState.ENDED) vm.youtubeNext()
                                    }
                                },
                                IFramePlayerOptions.Builder().controls(1).build(),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(18.dp)),
                    onRelease = { it.release() },
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                song.title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(song.artist, color = Mint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.youtubePrevious() }, enabled = vm.youtubeHasPrevious) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = Txt.previous, tint = if (vm.youtubeHasPrevious) Color.White else Muted)
                }
                IconButton(onClick = { vm.youtubeNext() }, enabled = vm.youtubeHasNext) {
                    Icon(Icons.Default.SkipNext, contentDescription = Txt.next, tint = if (vm.youtubeHasNext) Color.White else Muted)
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(Txt.youtubeBackgroundNote, color = Muted, fontSize = 11.sp)
        }
    }
}
