package com.sonicglass.app.ui

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.sonicglass.app.MainViewModel
import com.sonicglass.app.data.Song
import com.sonicglass.app.data.Source
import com.sonicglass.app.online.LinkResolver

/**
 * Plays a song with its service's own official embedded player: YouTube's IFrame player, or the
 * official embed of Spotify, Apple Music or SoundCloud. The player stays visible and pauses when the
 * app goes to the background, as these services' terms expect. Audio is never extracted.
 */
@Composable
fun ExternalPlayerOverlay(vm: MainViewModel, song: Song) {
    GlassBackground {
        Column(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Txt.externalPlayerTitle(song.source.label),
                    color = Mint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { vm.closeExternal() }) {
                    Icon(Icons.Default.Close, contentDescription = Txt.close, tint = Color.White)
                }
            }

            // A new view per item keeps the players simple and avoids stale state.
            key(song.key) {
                if (song.source == Source.YOUTUBE) {
                    val videoId = song.youtubeId
                    if (videoId != null) YouTubeEmbed(vm, videoId)
                } else {
                    val url = LinkResolver.embedUrl(song)
                    if (url != null) WebEmbed(url)
                }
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
                IconButton(onClick = { vm.externalPrevious() }, enabled = vm.externalHasPrevious) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = Txt.previous, tint = if (vm.externalHasPrevious) Color.White else Muted)
                }
                IconButton(onClick = { vm.externalNext() }, enabled = vm.externalHasNext) {
                    Icon(Icons.Default.SkipNext, contentDescription = Txt.next, tint = if (vm.externalHasNext) Color.White else Muted)
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(Txt.externalNote, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun YouTubeEmbed(vm: MainViewModel, videoId: String) {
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
                            if (state == PlayerConstants.PlayerState.ENDED) vm.externalNext()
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

/** The official embed page of Spotify, Apple Music or SoundCloud, shown in a WebView. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebEmbed(url: String) {
    AndroidView(
        factory = { ctx ->
            val web = WebView(ctx)
            web.apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                webViewClient = WebViewClient()
                // Stop playing when the app is no longer visible.
                (ctx as? LifecycleOwner)?.lifecycle?.addObserver(object : DefaultLifecycleObserver {
                    override fun onStop(owner: LifecycleOwner) {
                        web.onPause()
                    }

                    override fun onStart(owner: LifecycleOwner) {
                        web.onResume()
                    }
                })
                loadUrl(url)
            }
            web
        },
        modifier = Modifier.fillMaxWidth().height(360.dp).clip(RoundedCornerShape(18.dp)),
        onRelease = {
            it.stopLoading()
            it.destroy()
        },
    )
}
