package com.sonicglass.app.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalContext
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

            if (song.source == Source.YOUTUBE && song.youtubeId != null) {
                val context = LocalContext.current
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=" + song.youtubeId))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }) { Text(Txt.openInYouTube, color = Mint) }
            }

            Spacer(Modifier.height(10.dp))
            Text(Txt.externalNote, color = Muted, fontSize = 11.sp)
        }
    }
}

/**
 * YouTube's official IFrame player inside our own WebView. YouTube requires embedded players to
 * identify the app through the HTTP Referer, which for an Android app is https://<application id>.
 * A WebView that loads bare HTML sends none, and the player then refuses with errors 152/153, so the
 * page is loaded with that base URL and the iframe is told to send it.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbed(vm: MainViewModel, videoId: String) {
    AndroidView(
        factory = { ctx ->
            val web = WebView(ctx)
            val origin = "https://" + ctx.packageName
            web.apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                setBackgroundColor(android.graphics.Color.BLACK)
                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                webViewClient = WebViewClient()
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun ended() {
                            web.post { vm.externalNext() }
                        }
                    },
                    "SonicBridge",
                )
                // Stop playing when the app is no longer visible.
                (ctx as? LifecycleOwner)?.lifecycle?.addObserver(object : DefaultLifecycleObserver {
                    override fun onStop(owner: LifecycleOwner) {
                        web.onPause()
                    }

                    override fun onStart(owner: LifecycleOwner) {
                        web.onResume()
                    }
                })
                loadDataWithBaseURL(origin, youTubeHtml(videoId, origin), "text/html", "utf-8", null)
            }
            web
        },
        // No clip() here: clipping a WebView that renders video leaves the picture black while the audio plays.
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        onRelease = {
            it.stopLoading()
            it.destroy()
        },
    )
}

internal fun youTubeHtml(videoId: String, origin: String): String = """
<!DOCTYPE html><html><head>
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="strict-origin-when-cross-origin">
<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}#p{width:100%;height:100%}</style>
</head><body><div id="p"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
function onYouTubeIframeAPIReady(){
  new YT.Player('p',{
    width:'100%',height:'100%',videoId:'$videoId',
    host:'https://www.youtube.com',
    playerVars:{autoplay:1,controls:1,playsinline:1,rel:0,origin:'$origin',enablejsapi:1},
    events:{onStateChange:function(e){ if(e.data===0){ SonicBridge.ended(); } }}
  });
}
</script></body></html>
"""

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
