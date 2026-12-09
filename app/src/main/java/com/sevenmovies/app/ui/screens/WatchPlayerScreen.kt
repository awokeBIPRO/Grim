package com.sevenmovies.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.sevenmovies.app.data.EpisodeInfo
import com.sevenmovies.app.data.MediaDetail
import com.sevenmovies.app.ui.components.SubPageTopBar
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import com.sevenmovies.app.ui.theme.pressableScale
import java.util.Locale

private class GrimPlayerBridge(
    private val onProgressCallback: (Float) -> Unit,
    private val onEpisodeCallback: (Int, Int) -> Unit,
    private val onEndedCallback: () -> Unit,
    private val onExitCallback: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onProgress(progress: Double, currentTime: Double, duration: Double) {
        val normalized = when {
            progress > 1.0 -> (progress / 100.0).toFloat()
            progress > 0.0 -> progress.toFloat()
            duration > 0.0 -> (currentTime / duration).toFloat()
            else -> 0f
        }.coerceIn(0f, 1f)
        if (normalized > 0f) {
            mainHandler.post { onProgressCallback(normalized) }
        }
    }

    @JavascriptInterface
    fun onEpisode(season: Int, episode: Int) {
        if (season > 0 && episode > 0) {
            mainHandler.post { onEpisodeCallback(season, episode) }
        }
    }

    @JavascriptInterface
    fun onEnded() {
        mainHandler.post { onEndedCallback() }
    }

    @JavascriptInterface
    fun onExit() {
        mainHandler.post { onExitCallback() }
    }
}

private fun buildVidRiftHtml(embedUrl: String): String = """
<!doctype html>
<html>
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
  <style>
    html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}
  </style>
</head>
<body>
  <iframe
    src="$embedUrl"
    allowfullscreen
    allow="autoplay; encrypted-media; fullscreen; picture-in-picture; remote-playback"
    style="position:fixed;inset:0;width:100%;height:100%;border:0;background:#000"
  ></iframe>
  <script>
    window.addEventListener("message", function(e) {
      if (e.origin !== "https://embed.vidrift.net") return;
      try {
        var d = typeof e.data === "string" ? JSON.parse(e.data) : e.data;
        if (!d || typeof d !== "object") return;
        var type = d.type || d.event || "";
        if (!window.GrimPlayerBridge) return;
        if (type === "vidrift:progress") {
          var cur = Number(d.currentTime || d.time || d.position || 0);
          var dur = Number(d.duration || 0);
          var pct = typeof d.progress === "number" ? d.progress : (dur > 0 ? cur / dur : 0);
          window.GrimPlayerBridge.onProgress(pct, cur, dur);
        } else if (type === "vidrift:episode") {
          var s = Number(d.season || 0);
          var ep = Number(d.episode || 0);
          if (s > 0 && ep > 0) window.GrimPlayerBridge.onEpisode(s, ep);
        } else if (type === "vidrift:ended") {
          window.GrimPlayerBridge.onEnded();
        } else if (type === "vidrift:exit") {
          window.GrimPlayerBridge.onExit();
        }
      } catch (err) {}
    });
  </script>
</body>
</html>
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WatchPlayerScreen(
    detail: MediaDetail,
    season: Int?,
    episode: Int?,
    initialProgress: Float,
    onBack: () -> Unit,
    onSelectEpisode: (Int, Int) -> Unit,
    onProgressChange: (Float) -> Unit
) {
    val isTv = detail.mediaType == "tv"
    val currentSeason = season ?: 1
    val currentEpisodeNum = episode ?: 1

    val seasonEpisodes = remember(detail, currentSeason) {
        detail.episodes.filter { it.seasonNumber == currentSeason }.ifEmpty {
            val count = detail.seasons.firstOrNull { it.seasonNumber == currentSeason }?.episodeCount?.coerceIn(1, 12) ?: 8
            (1..count).map { ep ->
                EpisodeInfo(
                    id = detail.id * 100 + ep,
                    seasonNumber = currentSeason,
                    episodeNumber = ep,
                    name = "Episode $ep",
                    overview = detail.overview,
                    runtime = if (detail.runtime > 0) detail.runtime else 44,
                    still = detail.backdrop
                )
            }
        }
    }
    val currentEp = seasonEpisodes.firstOrNull { it.episodeNumber == currentEpisodeNum } ?: seasonEpisodes.firstOrNull()
    val nextEp = seasonEpisodes.firstOrNull { it.episodeNumber == currentEpisodeNum + 1 }

    val embedUrl = remember(detail.id, isTv, currentSeason, currentEpisodeNum) {
        if (isTv) {
            "https://embed.vidrift.net/embed/tv/${detail.id}/$currentSeason/$currentEpisodeNum?brand=Grim&brandColor=f3f0ea&font=Space%20Grotesk&download=1&showTitle=0"
        } else {
            "https://embed.vidrift.net/embed/movie/${detail.id}?brand=Grim&brandColor=f3f0ea&font=Space%20Grotesk&download=1&showTitle=0"
        }
    }

    var reloadNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember(embedUrl, reloadNonce) { mutableStateOf(true) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val latestOnBack by rememberUpdatedState(onBack)
    val latestOnSelectEpisode by rememberUpdatedState(onSelectEpisode)
    val latestOnProgressChange by rememberUpdatedState(onProgressChange)
    val latestNextEp by rememberUpdatedState(nextEp)

    // Record initial playback entry when opening player
    LaunchedEffect(detail.id, currentSeason, currentEpisodeNum) {
        onProgressChange(initialProgress.coerceAtLeast(0.05f))
    }

    // Intercept back press to exit fullscreen video cleanly first
    BackHandler(enabled = customFullscreenView != null) {
        customViewCallback?.onCustomViewHidden()
        customFullscreenView = null
        customViewCallback = null
    }

    // Cleanly pause & destroy WebView when leaving WatchPlayerScreen
    DisposableEffect(Unit) {
        onDispose {
            customViewCallback?.onCustomViewHidden()
            webViewRef?.let { wv ->
                wv.onPause()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
            webViewRef = null
        }
    }

    val headerSubtitle = if (isTv && currentEp != null) {
        "S$currentSeason · E${currentEp.episodeNumber} — ${currentEp.name}"
    } else {
        detail.year
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF1A1215),
                    0.35f to SevenColors.Bg,
                    1.0f to Color(0xFF050506)
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SubPageTopBar(
                onBack = onBack,
                title = detail.title,
                subtitle = headerSubtitle,
                trailing = {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(SevenColors.Glass)
                            .border(1.dp, SevenColors.SecondaryBtnBorder, CircleShape)
                            .clickable {
                                isLoading = true
                                reloadNonce++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload player",
                            tint = SevenColors.Paper,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp)
            ) {
                // Real VidRift Embed Stage (16:9)
                item(key = "player_stage") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setBackgroundColor(AndroidColor.BLACK)
                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        mediaPlaybackRequiresUserGesture = false
                                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                        allowContentAccess = true
                                        loadWithOverviewMode = true
                                        useWideViewPort = true
                                        setSupportMultipleWindows(false)
                                    }
                                    addJavascriptInterface(
                                        GrimPlayerBridge(
                                            onProgressCallback = { p -> latestOnProgressChange(p) },
                                            onEpisodeCallback = { s, e -> latestOnSelectEpisode(s, e) },
                                            onEndedCallback = {
                                                latestOnProgressChange(1f)
                                                if (isTv) {
                                                    latestNextEp?.let { nxt ->
                                                        latestOnSelectEpisode(currentSeason, nxt.episodeNumber)
                                                    }
                                                }
                                            },
                                            onExitCallback = { latestOnBack() }
                                        ),
                                        "GrimPlayerBridge"
                                    )
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            isLoading = false
                                        }

                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val host = request?.url?.host ?: return false
                                            // Keep vidrift / grim inside WebView; ignore stray popups
                                            return !(host.endsWith("vidrift.net") || host.endsWith("grim.app"))
                                        }
                                    }
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                            if (customFullscreenView != null) {
                                                callback?.onCustomViewHidden()
                                                return
                                            }
                                            customFullscreenView = view
                                            customViewCallback = callback
                                        }

                                        override fun onHideCustomView() {
                                            customFullscreenView = null
                                            customViewCallback?.onCustomViewHidden()
                                            customViewCallback = null
                                        }
                                    }
                                    tag = "$embedUrl#$reloadNonce"
                                    loadDataWithBaseURL(
                                        "https://grim.app/",
                                        buildVidRiftHtml(embedUrl),
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                    webViewRef = this
                                }
                            },
                            update = { wv ->
                                val desiredKey = "$embedUrl#$reloadNonce"
                                if (wv.tag != desiredKey) {
                                    wv.tag = desiredKey
                                    isLoading = true
                                    wv.loadDataWithBaseURL(
                                        "https://grim.app/",
                                        buildVidRiftHtml(embedUrl),
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                            }
                        )

                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x99000000)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = SevenColors.Paper,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                }

                // Title + metadata strip below player
                item(key = "player_info") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isTv && currentEp != null) {
                                "S$currentSeason E${currentEp.episodeNumber} · ${currentEp.name}"
                            } else {
                                detail.title
                            },
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            letterSpacing = (-0.04).em,
                            color = SevenColors.Paper
                        )
                        val overviewText = if (isTv && !currentEp?.overview.isNullOrBlank()) {
                            currentEp!!.overview
                        } else {
                            detail.overview
                        }
                        if (overviewText.isNotBlank()) {
                            Text(
                                text = overviewText,
                                fontFamily = ManropeFont,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = SevenColors.Ink2,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Next Episode Card (.wp-next) for TV
                if (isTv && nextEp != null) {
                    item(key = "wp_next") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SevenColors.Surface1)
                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "UP NEXT · S$currentSeason E${nextEp.episodeNumber}",
                                fontFamily = DmMonoFont,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.16.em,
                                color = SevenColors.Muted
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = nextEp.still.ifBlank { detail.backdrop },
                                    contentDescription = nextEp.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(108.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nextEp.name,
                                        fontFamily = SpaceGroteskFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                        color = SevenColors.Paper,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = nextEp.overview,
                                        fontFamily = ManropeFont,
                                        fontSize = 12.sp,
                                        color = SevenColors.Muted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SevenColors.Paper)
                                    .pressableScale(0.96f) { onSelectEpisode(currentSeason, nextEp.episodeNumber) }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    tint = SevenColors.OnPaper,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Play next episode",
                                    fontFamily = ManropeFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = SevenColors.OnPaper
                                )
                            }
                        }
                    }
                }

                // Full Episode list below player for TV
                if (isTv) {
                    item(key = "wp_episodes_title") {
                        Text(
                            text = "Season $currentSeason Episodes",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp,
                            letterSpacing = (-0.03).em,
                            color = SevenColors.Paper,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
                        )
                    }
                    items(seasonEpisodes, key = { "wp_ep_${it.episodeNumber}" }) { ep ->
                        val playingThis = ep.episodeNumber == currentEpisodeNum
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (playingThis) Color(0x1FF3F0EA) else SevenColors.Surface1)
                                .border(
                                    1.dp,
                                    if (playingThis) SevenColors.HairlineStrong else SevenColors.Hairline,
                                    RoundedCornerShape(12.dp)
                                )
                                .pressableScale(0.985f) { onSelectEpisode(currentSeason, ep.episodeNumber) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", ep.episodeNumber),
                                fontFamily = DmMonoFont,
                                fontSize = 13.sp,
                                color = if (playingThis) SevenColors.Paper else SevenColors.Muted
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ep.name,
                                    fontFamily = SpaceGroteskFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = SevenColors.Paper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ep.runtime} min" + if (playingThis) " · Now playing" else "",
                                    fontFamily = DmMonoFont,
                                    fontSize = 11.sp,
                                    color = if (playingThis) SevenColors.GoodGreen else SevenColors.Muted
                                )
                            }
                            Icon(
                                imageVector = if (playingThis) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = SevenColors.Paper,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen custom video overlay when WebChromeClient.onShowCustomView fires
        customFullscreenView?.let { fsView ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = {
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        fsView
                    }
                )
            }
        }
    }
}
