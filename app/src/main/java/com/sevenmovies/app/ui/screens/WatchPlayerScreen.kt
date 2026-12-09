package com.sevenmovies.app.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.sevenmovies.app.data.*
import com.sevenmovies.app.ui.components.SubPageTopBar
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import com.sevenmovies.app.ui.theme.pressableScale
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.Locale

private class GrimPlayerBridge(
    private val onProgressCallback: (Float, Double, Double) -> Unit,
    private val onEpisodeCallback: (Int, Int) -> Unit,
    private val onNextUpPlayCallback: () -> Unit,
    private val onEndedCallback: () -> Unit,
    private val onExitCallback: () -> Unit,
    private val onFullscreenCallback: (Boolean) -> Unit,
    private val onProvidersCallback: (List<String>, String?) -> Unit,
    private val onProviderPickedCallback: (String) -> Unit,
    private val onWontPlayCallback: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onProgress(progress: Double, currentTime: Double, duration: Double) {
        val normalized = when {
            duration > 0.0 && currentTime > 0.0 -> (currentTime / duration).toFloat()
            progress > 1.0 -> (progress / 100.0).toFloat()
            progress > 0.0 -> progress.toFloat()
            else -> 0f
        }.coerceIn(0f, 1f)
        if (normalized > 0f) {
            mainHandler.post { onProgressCallback(normalized, currentTime, duration) }
        }
    }

    @JavascriptInterface
    fun onEpisode(season: Int, episode: Int) {
        if (season > 0 && episode > 0) {
            mainHandler.post { onEpisodeCallback(season, episode) }
        }
    }

    @JavascriptInterface
    fun onNextUpPlay() {
        mainHandler.post { onNextUpPlayCallback() }
    }

    @JavascriptInterface
    fun onEnded() {
        mainHandler.post { onEndedCallback() }
    }

    @JavascriptInterface
    fun onExit() {
        mainHandler.post { onExitCallback() }
    }

    @JavascriptInterface
    fun onFullscreen(on: Boolean) {
        mainHandler.post { onFullscreenCallback(on) }
    }

    @JavascriptInterface
    fun onProviders(csv: String, current: String) {
        val list = csv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        mainHandler.post { onProvidersCallback(list, current.ifBlank { null }) }
    }

    @JavascriptInterface
    fun onProviderPicked(provider: String) {
        if (provider.isNotBlank()) {
            mainHandler.post { onProviderPickedCallback(provider) }
        }
    }

    @JavascriptInterface
    fun onWontPlay() {
        mainHandler.post { onWontPlayCallback() }
    }
}

private fun escapeJsString(s: String): String =
    s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ")

private fun buildDirectVidRiftHtml(
    embedUrl: String,
    playbackToken: String?,
    resumeSec: Double,
    qualityPref: String,
    autoNext: Boolean,
    nextSeason: Int?,
    nextEpisode: Int?,
    nextName: String?,
    nextStill: String?
): String {
    val tokenJs = playbackToken?.let { "\"${escapeJsString(it)}\"" } ?: "null"
    val nextObjJs = if (nextSeason != null && nextEpisode != null) {
        val nName = escapeJsString(nextName.orEmpty())
        val nStill = escapeJsString(nextStill.orEmpty())
        "{season:$nextSeason,episode:$nextEpisode,name:\"$nName\",still:\"$nStill\"}"
    } else "null"

    return """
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
    id="vr"
    src="$embedUrl"
    allowfullscreen
    allow="autoplay; encrypted-media; fullscreen; picture-in-picture; remote-playback"
    style="position:fixed;inset:0;width:100%;height:100%;border:0;background:#000"
  ></iframe>
  <script>
    (function() {
      var ORIGIN = "https://embed.vidrift.net";
      var frame = document.getElementById("vr");
      var TOKEN = $tokenJs;
      var RESUME = ${resumeSec.toInt()};
      var QUALITY = "${escapeJsString(qualityPref)}";
      var AUTONEXT = ${if (autoNext) "true" else "false"};
      var NEXT_INFO = $nextObjJs;

      function post(msg) {
        try {
          if (frame && frame.contentWindow) frame.contentWindow.postMessage(msg, ORIGIN);
        } catch (e) {}
      }

      window.__grimSend = post;
      window.__grimSetFullscreen = function(on) {
        post({ type: "vidrift:fullscreen-state", on: !!on });
      };
      window.__grimSetProvider = function(prov) {
        post({ type: "vidrift:mobile-option", option: "source", value: prov });
      };

      function sendHandshake() {
        if (TOKEN) post({ type: "vidrift:playback-token", token: TOKEN });
        if (RESUME > 10) post({ type: "vidrift:resume", currentTime: RESUME });
        post({ type: "vidrift:exit-control", show: false });
        post({ type: "vidrift:title-control", show: false });
        post({ type: "vidrift:quality-preference", label: QUALITY });
        post({ type: "vidrift:autonext-preference", enabled: AUTONEXT });
        if (NEXT_INFO) post({ type: "vidrift:nextup-info", next: NEXT_INFO });
      }

      frame.addEventListener("load", function() {
        sendHandshake();
        setTimeout(sendHandshake, 450);
      });

      window.addEventListener("message", function(e) {
        if (e.origin !== ORIGIN && e.origin !== "https://embed.vidrift.in") return;
        try {
          var d = typeof e.data === "string" ? JSON.parse(e.data) : e.data;
          if (!d || typeof d !== "object") return;
          var type = d.type || d.event || "";
          var B = window.GrimPlayerBridge;
          if (!B) return;
          if (type === "vidrift:progress") {
            var cur = Number(d.currentTime || d.time || d.position || 0);
            var dur = Number(d.duration || 0);
            var pct = typeof d.progress === "number" ? d.progress : (dur > 0 ? cur / dur : 0);
            B.onProgress(pct, cur, dur);
          } else if (type === "vidrift:episode") {
            var s = Number(d.season || 0);
            var ep = Number(d.episode || 0);
            if (s > 0 && ep > 0) B.onEpisode(s, ep);
          } else if (type === "vidrift:nextup-play") {
            B.onNextUpPlay();
          } else if (type === "vidrift:ended" || type === "vidrift:progress-ended") {
            B.onEnded();
          } else if (type === "vidrift:exit") {
            B.onExit();
          } else if (type === "vidrift:fullscreen") {
            B.onFullscreen(!!d.on);
          } else if (type === "vidrift:providers") {
            var arr = Array.isArray(d.providers) ? d.providers.map(function(x){
              return typeof x === "string" ? x : (x && (x.id || x.value || x.name) ? (x.id || x.value || x.name) : "");
            }).filter(Boolean) : [];
            B.onProviders(arr.join(","), typeof d.current === "string" ? d.current : "");
          } else if (type === "vidrift:provider-picked") {
            if (typeof d.provider === "string") B.onProviderPicked(d.provider);
          } else if (type === "vidrift:wont-play") {
            B.onWontPlay();
          }
        } catch (err) {}
      });
    })();
  </script>
</body>
</html>
""".trimIndent()
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WatchPlayerScreen(
    detail: MediaDetail,
    season: Int?,
    episode: Int?,
    resumeSec: Double,
    settings: UserSettings,
    preferredProvider: String,
    episodeProgress: Map<String, Float>,
    onFetchPlaybackToken: suspend (String, Int, Int?, Int?) -> PlaybackTokenResponse?,
    onLoadSeasonEpisodes: suspend (Int, Int) -> List<EpisodeInfo>,
    onFetchDownloads: suspend (String, Int, Int?, Int?) -> List<DownloadSource>?,
    onResolveDownloadUrl: suspend (String) -> String?,
    onProviderSelected: (String) -> Unit,
    onBack: () -> Unit,
    onSelectEpisode: (Int, Int) -> Unit,
    onProgressChange: (Float, Double, Double) -> Unit,
    onOpenDownloadUrl: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val isTv = detail.mediaType == "tv"
    var selectedSeason by remember(detail.id, season) { mutableIntStateOf(season ?: 1) }
    val currentEpisodeNum = episode ?: 1

    // Live season episodes
    var seasonEpisodes by remember(detail.id, selectedSeason) {
        mutableStateOf(detail.episodes.filter { it.seasonNumber == selectedSeason })
    }
    var seasonLoading by remember(detail.id, selectedSeason) { mutableStateOf(false) }
    var seasonDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(detail.id, selectedSeason, isTv) {
        if (isTv) {
            seasonLoading = true
            val live = onLoadSeasonEpisodes(detail.id, selectedSeason)
            if (live.isNotEmpty()) {
                seasonEpisodes = live
            }
            seasonLoading = false
        }
    }

    val currentEp = seasonEpisodes.firstOrNull { it.episodeNumber == currentEpisodeNum }
    val nextEp = remember(seasonEpisodes, currentEpisodeNum) {
        seasonEpisodes.firstOrNull { it.episodeNumber == currentEpisodeNum + 1 }
    }

    // Ad-free direct providers ONLY (Earth, Direct + dynamic VidRift providers)
    var activeProvider by remember(preferredProvider) { mutableStateOf(preferredProvider.ifBlank { "earth" }) }
    var dynamicProviders by remember { mutableStateOf<List<String>>(emptyList()) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    // Fetch live ad-free Direct playback token
    var tokenLoaded by remember(detail.id, selectedSeason, currentEpisodeNum, activeProvider, reloadNonce) {
        mutableStateOf(false)
    }
    var playbackToken by remember(detail.id, selectedSeason, currentEpisodeNum, activeProvider, reloadNonce) {
        mutableStateOf<String?>(null)
    }
    var usingDirectGrant by remember(detail.id, selectedSeason, currentEpisodeNum, activeProvider, reloadNonce) {
        mutableStateOf(true)
    }

    LaunchedEffect(detail.id, isTv, selectedSeason, currentEpisodeNum, activeProvider, reloadNonce) {
        tokenLoaded = false
        val tok = onFetchPlaybackToken(
            detail.mediaType,
            detail.id,
            if (isTv) selectedSeason else null,
            if (isTv) currentEpisodeNum else null
        )
        playbackToken = tok?.token
        usingDirectGrant = !tok?.token.isNullOrBlank()
        tokenLoaded = true
    }

    val embedUrl = remember(
        detail.id,
        detail.title,
        detail.backdrop,
        isTv,
        selectedSeason,
        currentEpisodeNum,
        activeProvider,
        usingDirectGrant,
        settings.autoNextEpisode,
        settings.autoSkipIntro,
        reloadNonce
    ) {
        val encTitle = URLEncoder.encode(detail.title, "UTF-8")
        val posterParam = if (detail.backdrop.isNotBlank()) {
            "&poster=${URLEncoder.encode(detail.backdrop, "UTF-8")}"
        } else ""
        val autoNextInt = if (settings.autoNextEpisode) 1 else 0
        val autoSkipInt = if (settings.autoSkipIntro) 1 else 0

        if (usingDirectGrant) {
            val idPart = if (isTv) {
                "type=tv&id=${detail.id}&season=$selectedSeason&episode=$currentEpisodeNum"
            } else {
                "type=movie&id=${detail.id}"
            }
            "https://embed.vidrift.net/embed2/play#$idPart&source=0&provider=$activeProvider&mobileSheets=false&fs=parent&hide=episodes&exit=1&seek=10&autonext=$autoNextInt&autoskip=$autoSkipInt&title=$encTitle$posterParam&waitForGrant=1&attempt=$reloadNonce"
        } else {
            // Fallback to VidRift embed with strict WebView ad-blocking
            if (isTv) {
                "https://embed.vidrift.net/embed/tv/${detail.id}/$selectedSeason/$currentEpisodeNum?brand=Grim&brandColor=f3f0ea&font=Space%20Grotesk&download=1&showTitle=0&fs=parent&hide=episodes"
            } else {
                "https://embed.vidrift.net/embed/movie/${detail.id}?brand=Grim&brandColor=f3f0ea&font=Space%20Grotesk&download=1&showTitle=0&fs=parent"
            }
        }
    }

    var isWebViewLoading by remember(embedUrl, reloadNonce) { mutableStateOf(true) }
    var isParentFullscreen by remember { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Live download sheet on watch screen
    var showDownloadSheet by remember { mutableStateOf(false) }
    var downloadsLoading by remember { mutableStateOf(false) }
    var downloadSources by remember { mutableStateOf<List<DownloadSource>>(emptyList()) }
    var resolvingToken by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showDownloadSheet, detail.id, selectedSeason, currentEpisodeNum) {
        if (showDownloadSheet) {
            downloadsLoading = true
            downloadSources = onFetchDownloads(
                detail.mediaType,
                detail.id,
                if (isTv) selectedSeason else null,
                if (isTv) currentEpisodeNum else null
            ).orEmpty()
            downloadsLoading = false
        }
    }

    val latestOnBack by rememberUpdatedState(onBack)
    val latestOnSelectEpisode by rememberUpdatedState(onSelectEpisode)
    val latestOnProgressChange by rememberUpdatedState(onProgressChange)
    val latestNextEp by rememberUpdatedState(nextEp)

    val effectiveFullscreen = isParentFullscreen || customFullscreenView != null

    // Toggle landscape + immersive bars in fullscreen video
    LaunchedEffect(effectiveFullscreen) {
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            if (effectiveFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        webViewRef?.evaluateJavascript("window.__grimSetFullscreen && window.__grimSetFullscreen($effectiveFullscreen);", null)
    }

    BackHandler(enabled = effectiveFullscreen) {
        if (customFullscreenView != null) {
            customViewCallback?.onCustomViewHidden()
            customFullscreenView = null
            customViewCallback = null
        }
        isParentFullscreen = false
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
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
        "S$selectedSeason · E${currentEp.episodeNumber} — ${currentEp.name}"
    } else if (isTv) {
        "S$selectedSeason · E$currentEpisodeNum"
    } else {
        detail.year
    }

    val allDirectProviders = remember(dynamicProviders) {
        (listOf("earth", "direct") + dynamicProviders).distinct()
    }

    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (effectiveFullscreen) Brush.verticalGradient(listOf(Color.Black, Color.Black))
                else Brush.verticalGradient(
                    0.0f to Color(0xFF1A1215),
                    0.35f to SevenColors.Bg,
                    1.0f to Color(0xFF050506)
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!effectiveFullscreen) {
                SubPageTopBar(
                    onBack = onBack,
                    title = detail.title,
                    subtitle = headerSubtitle,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SevenColors.Glass)
                                    .border(1.dp, SevenColors.SecondaryBtnBorder, CircleShape)
                                    .clickable { showDownloadSheet = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "Download",
                                    tint = SevenColors.Paper,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SevenColors.Glass)
                                    .border(1.dp, SevenColors.SecondaryBtnBorder, CircleShape)
                                    .clickable {
                                        isWebViewLoading = true
                                        reloadNonce++
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reload player",
                                    tint = SevenColors.Paper,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                )
            }

            // Player Stage: expands to full screen when fs=parent is active, else 16:9
            val stageModifier = if (effectiveFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            }

            Box(
                modifier = stageModifier.background(Color.Black)
            ) {
                if (tokenLoaded) {
                    val baseOrigin = settings.backendBaseUrl.trimEnd('/').ifBlank { "https://7movies.mn" } + "/"
                    val html = remember(
                        embedUrl,
                        playbackToken,
                        resumeSec,
                        settings.quality,
                        settings.autoNextEpisode,
                        nextEp
                    ) {
                        buildDirectVidRiftHtml(
                            embedUrl = embedUrl,
                            playbackToken = playbackToken,
                            resumeSec = resumeSec,
                            qualityPref = settings.quality,
                            autoNext = settings.autoNextEpisode,
                            nextSeason = if (isTv && nextEp != null) selectedSeason else null,
                            nextEpisode = nextEp?.episodeNumber,
                            nextName = nextEp?.name,
                            nextStill = nextEp?.still?.ifBlank { detail.backdrop }
                        )
                    }

                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(AndroidColor.BLACK)
                                this.settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    allowContentAccess = true
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    setSupportMultipleWindows(false)
                                    javaScriptCanOpenWindowsAutomatically = false
                                    userAgentString =
                                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
                                }
                                addJavascriptInterface(
                                    GrimPlayerBridge(
                                        onProgressCallback = { p, cur, dur ->
                                            latestOnProgressChange(p, cur, dur)
                                        },
                                        onEpisodeCallback = { s, e -> latestOnSelectEpisode(s, e) },
                                        onNextUpPlayCallback = {
                                            if (isTv) {
                                                latestNextEp?.let { nxt ->
                                                    latestOnSelectEpisode(selectedSeason, nxt.episodeNumber)
                                                }
                                            }
                                        },
                                        onEndedCallback = {
                                            latestOnProgressChange(1f, 0.0, 0.0)
                                            if (isTv && settings.autoNextEpisode) {
                                                latestNextEp?.let { nxt ->
                                                    latestOnSelectEpisode(selectedSeason, nxt.episodeNumber)
                                                }
                                            }
                                        },
                                        onExitCallback = { latestOnBack() },
                                        onFullscreenCallback = { on -> isParentFullscreen = on },
                                        onProvidersCallback = { list, _ ->
                                            if (list.isNotEmpty()) dynamicProviders = list
                                        },
                                        onProviderPickedCallback = { prov ->
                                            activeProvider = prov
                                            onProviderSelected(prov)
                                        },
                                        onWontPlayCallback = {
                                            if (usingDirectGrant && activeProvider == "earth") {
                                                activeProvider = "direct"
                                                onProviderSelected("direct")
                                                reloadNonce++
                                            }
                                        }
                                    ),
                                    "GrimPlayerBridge"
                                )
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isWebViewLoading = false
                                    }

                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): WebResourceResponse? {
                                        val reqUrl = request?.url?.toString()
                                        if (AdBlocker.isBlockedUrl(reqUrl)) {
                                            return AdBlocker.emptyResponse()
                                        }
                                        return super.shouldInterceptRequest(view, request)
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val reqUrl = request?.url?.toString()
                                        if (AdBlocker.isBlockedUrl(reqUrl)) return true
                                        val host = request?.url?.host
                                        return !AdBlocker.isAllowedNavigationHost(host)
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
                                loadDataWithBaseURL(baseOrigin, html, "text/html", "UTF-8", null)
                                webViewRef = this
                            }
                        },
                        update = { wv ->
                            val desiredKey = "$embedUrl#$reloadNonce"
                            if (wv.tag != desiredKey) {
                                wv.tag = desiredKey
                                isWebViewLoading = true
                                wv.loadDataWithBaseURL(baseOrigin, html, "text/html", "UTF-8", null)
                            }
                        }
                    )
                }

                if (!tokenLoaded || isWebViewLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xA6000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = SevenColors.Paper,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = if (!tokenLoaded) "Securing ad-free stream..." else "Loading ${activeProvider.replaceFirstChar { it.uppercase() }}...",
                                fontFamily = DmMonoFont,
                                fontSize = 11.sp,
                                color = SevenColors.Ink2
                            )
                        }
                    }
                }
            }

            if (!effectiveFullscreen) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 48.dp)
                ) {
                    // Ad-Free Direct Source Bar
                    item(key = "direct_sources") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(SevenColors.GoodGreen)
                                    )
                                    Text(
                                        text = if (usingDirectGrant) "DIRECT STREAM" else "STREAM SOURCE",
                                        fontFamily = DmMonoFont,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.16.em,
                                        color = SevenColors.Muted
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(SevenColors.Surface2)
                                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                        .clickable { isParentFullscreen = true }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fullscreen,
                                        contentDescription = "Fullscreen",
                                        tint = SevenColors.Paper,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Fullscreen",
                                        fontFamily = ManropeFont,
                                        fontSize = 11.5.sp,
                                        color = SevenColors.Paper
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                allDirectProviders.forEach { prov ->
                                    val selected = activeProvider.equals(prov, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) SevenColors.Paper else SevenColors.Surface2)
                                            .border(
                                                1.dp,
                                                if (selected) SevenColors.Paper else SevenColors.Hairline,
                                                RoundedCornerShape(999.dp)
                                            )
                                            .clickable {
                                                if (!selected) {
                                                    activeProvider = prov
                                                    onProviderSelected(prov)
                                                    reloadNonce++
                                                }
                                            }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = prov.replaceFirstChar { it.uppercase() },
                                            fontFamily = ManropeFont,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            color = if (selected) SevenColors.OnPaper else SevenColors.Paper
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Title + metadata strip
                    item(key = "player_info") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isTv && currentEp != null) {
                                    "S$selectedSeason E${currentEp.episodeNumber} · ${currentEp.name}"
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
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SevenColors.Surface1)
                                    .border(1.dp, SevenColors.Hairline, RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "UP NEXT · S$selectedSeason E${nextEp.episodeNumber}",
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
                                        .pressableScale(0.96f) { onSelectEpisode(selectedSeason, nextEp.episodeNumber) }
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

                    // TV Season Switcher & Full Live Episode List
                    if (isTv) {
                        item(key = "wp_episodes_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Episodes",
                                    fontFamily = SpaceGroteskFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 19.sp,
                                    letterSpacing = (-0.03).em,
                                    color = SevenColors.Paper
                                )
                                if (detail.seasons.isNotEmpty()) {
                                    Box {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(SevenColors.Surface2)
                                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                                .clickable { seasonDropdownExpanded = true }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = detail.seasons.firstOrNull { it.seasonNumber == selectedSeason }?.name
                                                    ?: "Season $selectedSeason",
                                                fontFamily = ManropeFont,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.5.sp,
                                                color = SevenColors.Paper
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = SevenColors.Muted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = seasonDropdownExpanded,
                                            onDismissRequest = { seasonDropdownExpanded = false },
                                            containerColor = SevenColors.PopoverBg
                                        ) {
                                            detail.seasons.forEach { s ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = "${s.name} (${s.episodeCount})",
                                                            fontFamily = ManropeFont,
                                                            color = if (s.seasonNumber == selectedSeason) SevenColors.Paper else SevenColors.Ink2
                                                        )
                                                    },
                                                    onClick = {
                                                        selectedSeason = s.seasonNumber
                                                        seasonDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (seasonLoading) {
                            item(key = "wp_ep_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = SevenColors.Paper,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        } else {
                            items(seasonEpisodes, key = { "wp_ep_${it.seasonNumber}_${it.episodeNumber}" }) { ep ->
                                val playingThis = ep.seasonNumber == (season ?: 1) && ep.episodeNumber == currentEpisodeNum
                                val prog = episodeProgress["${detail.id}_${ep.seasonNumber}_${ep.episodeNumber}"] ?: 0f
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
                                        .pressableScale(0.985f) { onSelectEpisode(ep.seasonNumber, ep.episodeNumber) }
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
                                        val statusLabel = when {
                                            playingThis -> " · Now playing"
                                            prog >= 0.85f -> " · Watched"
                                            prog > 0.05f -> " · ${(prog * 100).toInt()}%"
                                            else -> ""
                                        }
                                        Text(
                                            text = "${ep.runtime} min$statusLabel",
                                            fontFamily = DmMonoFont,
                                            fontSize = 11.sp,
                                            color = if (playingThis || prog >= 0.85f) SevenColors.GoodGreen else SevenColors.Muted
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

    // Live Download Bottom Sheet
    if (showDownloadSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDownloadSheet = false },
            containerColor = SevenColors.SheetBg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            dragHandle = { BottomSheetDefaults.DragHandle(color = SevenColors.HairlineStrong) }
        ) {
            LiveDownloadSheetContent(
                title = if (isTv) "${detail.title} S$selectedSeason E$currentEpisodeNum" else detail.title,
                loading = downloadsLoading,
                sources = downloadSources,
                resolvingToken = resolvingToken,
                onSelectSource = { src ->
                    if (src.token.isBlank()) {
                        onShowMessage("File unavailable right now")
                        return@LiveDownloadSheetContent
                    }
                    resolvingToken = src.token
                    scope.launch {
                        val url = onResolveDownloadUrl(src.token)
                        resolvingToken = null
                        if (!url.isNullOrBlank()) {
                            showDownloadSheet = false
                            onOpenDownloadUrl(url)
                        } else {
                            onShowMessage("Could not resolve file link. Try another option.")
                        }
                    }
                }
            )
        }
    }
}
