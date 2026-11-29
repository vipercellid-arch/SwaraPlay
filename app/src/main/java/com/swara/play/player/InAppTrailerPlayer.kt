package com.swara.play.player

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.swara.play.data.network.HttpClientProvider
import com.swara.play.data.provider.WyzieSubtitleResolver
import com.swara.play.ui.theme.LocalSwaraPalette
import com.swara.play.ui.theme.TextPrimary
import com.swara.play.ui.theme.TextSecondary

/**
 * 1:1 Web Cinejoy Glassmorphic Trailer Player Dialog (adapts dynamically to active color theme).
 */
@Composable
fun TrailerPopupDialog(
    title: String,
    year: String,
    initialYoutubeId: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val pal = LocalSwaraPalette.current
    var resolvedYtId by remember(initialYoutubeId, title) { mutableStateOf(initialYoutubeId) }
    var directStreamUrl by remember(initialYoutubeId, title) { mutableStateOf("") }
    var exoFailed by remember(initialYoutubeId, title) { mutableStateOf(false) }
    var isResolving by remember(initialYoutubeId, title) { mutableStateOf(true) }

    LaunchedEffect(initialYoutubeId, title) {
        isResolving = true
        val ytId = if (resolvedYtId.isNotBlank()) resolvedYtId
        else WyzieSubtitleResolver.resolveYoutubeTrailerId(title, year)
        resolvedYtId = ytId
        if (ytId.isNotBlank()) {
            directStreamUrl = WyzieSubtitleResolver.resolveDirectTrailerStreamUrl(ytId)
        }
        isResolving = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 720.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(pal.glass)
                .border(1.dp, Color(0x30FFFFFF), RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("TRAILER RESMI", color = pal.brandAccent, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (resolvedYtId.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(pal.surfaceElevated)
                            .border(1.dp, pal.border, RoundedCornerShape(99.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$resolvedYtId")))
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("YouTube", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(pal.surfaceElevated).border(1.dp, pal.border, CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
                    .border(1.dp, pal.border, RoundedCornerShape(16.dp))
            ) {
                if (isResolving) {
                    CircularProgressIndicator(color = pal.brandAccent, modifier = Modifier.size(34.dp))
                } else if (directStreamUrl.isNotBlank() && !exoFailed) {
                    NativeExoTrailerPlayer(streamUrl = directStreamUrl, onError = { exoFailed = true })
                } else if (resolvedYtId.isNotBlank()) {
                    CleanYoutubeEmbedPlayer(youtubeVideoId = resolvedYtId)
                } else {
                    Text("Trailer tidak tersedia untuk judul ini.", color = TextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun NativeExoTrailerPlayer(streamUrl: String, onError: () -> Unit) {
    val context = LocalContext.current
    val player = remember(streamUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(streamUrl)))
            addListener(object : Player.Listener {
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    onError()
                }
            })
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(player) {
        onDispose { runCatching { player.release() } }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = true
                setBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        modifier = Modifier.fillMaxSize().background(Color.Black)
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun CleanYoutubeEmbedPlayer(youtubeVideoId: String) {
    val context = LocalContext.current
    val embedHtml = """
        <!DOCTYPE html>
        <html><head><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <style>html,body,iframe{margin:0;padding:0;width:100%;height:100%;background:#000;border:0;overflow:hidden;}</style></head>
        <body><iframe src="https://www.youtube-nocookie.com/embed/$youtubeVideoId?autoplay=1&rel=0&modestbranding=1&playsinline=1"
        allow="autoplay; encrypted-media; fullscreen" allowfullscreen></iframe></body></html>
    """.trimIndent()

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                userAgentString = HttpClientProvider.USER_AGENT
            }
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
        }
    }

    DisposableEffect(webView) {
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.destroy()
            }
        }
    }

    AndroidView(
        factory = { webView },
        update = { wv ->
            if (wv.tag != youtubeVideoId) {
                wv.tag = youtubeVideoId
                wv.loadDataWithBaseURL("https://www.youtube-nocookie.com", embedHtml, "text/html", "UTF-8", null)
            }
        },
        modifier = Modifier.fillMaxSize().background(Color.Black)
    )
}
