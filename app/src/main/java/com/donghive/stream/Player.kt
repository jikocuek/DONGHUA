package com.donghive.stream

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private fun String.norm() = trimEnd('/')

private fun embedPage(src: String): String {
    val s = src.replace("\"", "&quot;")
    val inner = if (Regex("""\.(mp4|m3u8|webm)(\?|$)""").containsMatchIn(src)) {
        """<video src="$s" controls autoplay playsinline style="position:absolute;inset:0;width:100%;height:100%;background:#000"></video>"""
    } else {
        """<iframe src="$s" allowfullscreen webkitallowfullscreen mozallowfullscreen
            allow="autoplay; fullscreen; encrypted-media; picture-in-picture"></iframe>"""
    }
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>html,body{margin:0;height:100%;background:#000;overflow:hidden}
        iframe{position:absolute;inset:0;width:100%;height:100%;border:0}</style></head>
        <body>$inner</body></html>"""
}

@Composable
fun PlayerScreen(
    url: String,
    onBack: () -> Unit,
    onEpisode: (String) -> Unit,
    onSeries: (String) -> Unit,
) {
    val ctx = LocalContext.current
    var state by remember(url) { mutableStateOf<UiState<PlayerData>>(UiState.Loading) }
    var detail by remember(url) { mutableStateOf<Detail?>(null) }
    var sel by remember(url) { mutableIntStateOf(0) }
    var tick by remember(url) { mutableIntStateOf(0) }

    LaunchedEffect(url, tick) {
        try {
            state = UiState.Ok(Repo.player(url))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state = UiState.Error(e.message ?: "Gagal memuat")
        }
    }

    val d = (state as? UiState.Ok)?.data
    val seriesUrl = d?.series

    // Daftar episode live (refresh tiap 60 dtk)
    LaunchedEffect(seriesUrl) {
        if (seriesUrl != null) while (true) {
            try {
                detail = Repo.detail(seriesUrl)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // abaikan; coba lagi siklus berikutnya
            }
            delay(60_000)
        }
    }

    val eps = detail?.episodes.orEmpty()
    val idx = eps.indexOfFirst { it.url.norm() == url.norm() }
    val curEp = eps.getOrNull(idx)
    val prevUrl = d?.prev ?: if (idx >= 0) eps.getOrNull(idx + 1)?.url else null
    val nextUrl = d?.next ?: eps.getOrNull(idx - 1)?.url

    LaunchedEffect(d, detail) {
        if (d != null) {
            History.add(
                ctx,
                Hist(
                    key = d.series ?: url,
                    title = detail?.title?.ifBlank { null } ?: d.title,
                    poster = detail?.poster.orEmpty(),
                    url = url,
                    badge = curEp?.num?.takeIf { it.isNotBlank() }?.let { "Ep $it" }.orEmpty(),
                ),
            )
        }
    }

    Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
            Text(
                d?.title.orEmpty(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
            val cur = d?.mirrors?.getOrNull(sel)
            when {
                cur != null -> PlayerWebView(cur.url, cur.embed, Modifier.fillMaxSize())
                state is UiState.Loading -> Loading()
            }
        }

        when (val s = state) {
            UiState.Loading -> Unit
            is UiState.Error -> ErrorView(s.msg) { state = UiState.Loading; tick++ }
            is UiState.Ok -> {
                val listState = rememberLazyListState()
                LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                s.data.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (curEp != null) {
                                Text(
                                    "Episode ${curEp.num}" + if (curEp.date.isNotBlank()) " · ${curEp.date}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { prevUrl?.let(onEpisode) },
                                enabled = prevUrl != null,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                            ) { Icon(Icons.Filled.KeyboardArrowLeft, null); Text("Sebelumnya") }
                            FilledTonalButton(
                                onClick = { nextUrl?.let(onEpisode) },
                                enabled = nextUrl != null,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                            ) { Text("Berikutnya"); Icon(Icons.Filled.KeyboardArrowRight, null) }
                        }
                    }
                    item { SectionTitle("Server") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(s.data.mirrors) { i, m -> FilterChip(sel == i, { sel = i }, { Text(m.name) }) }
                        }
                    }
                    item {
                        Text(
                            "Video tidak muncul? Ganti server. “Halaman Web” memuat halaman episode langsung.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("Buka di browser") }
                    }
                    if (eps.isNotEmpty()) {
                        item { SectionTitle("Pilih Episode (${eps.size})") }
                        item { EpisodeStrip(eps, idx, onEpisode) }
                        item { Box(Modifier.padding(top = 8.dp)) }
                        itemsIndexed(eps, key = { _, e -> e.url }) { i, ep ->
                            EpisodeRow(ep, detail?.poster.orEmpty(), i == idx) {
                                if (i != idx) onEpisode(ep.url)
                            }
                        }
                    } else if (seriesUrl != null) {
                        item { Loading(Modifier.fillMaxWidth().padding(24.dp)) }
                    }
                    if (seriesUrl != null) {
                        item {
                            OutlinedButton(
                                onClick = { onSeries(seriesUrl) },
                                modifier = Modifier.padding(16.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) { Text("Lihat detail donghua") }
                        }
                    }
                }
            }
        }
    }
}

/** Strip nomor episode horizontal; otomatis scroll ke episode yang sedang diputar. */
@Composable
private fun EpisodeStrip(eps: List<Episode>, current: Int, onEpisode: (String) -> Unit) {
    val state = rememberLazyListState()
    LaunchedEffect(current, eps.size) {
        if (current >= 0) state.scrollToItem((current - 2).coerceAtLeast(0))
    }
    val primary = MaterialTheme.colorScheme.primary
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(eps) { i, ep ->
            val on = i == current
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.clip(shape)
                    .background(if (on) primary else MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, if (on) primary else MaterialTheme.colorScheme.outline, shape)
                    .clickable { if (!on) onEpisode(ep.url) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    ep.num.ifBlank { "${eps.size - i}" },
                    fontWeight = FontWeight.Bold,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlayerWebView(url: String, embed: Boolean, modifier: Modifier = Modifier) {
    val activity = LocalContext.current as Activity
    key(url, embed) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                val host = Uri.parse(url).host
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        userAgentString = Repo.UA
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        allowContentAccess = true
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        // Blokir iklan/popup: klik user yang mengarah ke host lain diabaikan.
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                            request.isForMainFrame && request.hasGesture() && request.url.host != host
                    }
                    webChromeClient = FullscreenClient(activity)
                    if (embed) {
                        // Muat embed di dalam halaman milik donghive.vip supaya pemutar menerima
                        // referer/origin induk yang benar (penyebab umum layar hitam).
                        loadDataWithBaseURL(Repo.BASE + "/", embedPage(url), "text/html", "utf-8", null)
                    } else {
                        loadUrl(url, mapOf("Referer" to Repo.BASE + "/"))
                    }
                }
            },
            onRelease = { it.destroy() },
        )
    }
}

private class FullscreenClient(private val activity: Activity) : WebChromeClient() {
    private var custom: View? = null
    private var callback: WebChromeClient.CustomViewCallback? = null

    override fun getDefaultVideoPoster(): android.graphics.Bitmap =
        android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)

    override fun onShowCustomView(view: View, cb: WebChromeClient.CustomViewCallback) {
        if (custom != null) {
            cb.onCustomViewHidden()
            return
        }
        custom = view
        callback = cb
        (activity.window.decorView as ViewGroup).addView(
            view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        WindowInsetsControllerCompat(activity.window, activity.window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onHideCustomView() {
        custom?.let { (activity.window.decorView as ViewGroup).removeView(it) }
        custom = null
        callback?.onCustomViewHidden()
        callback = null
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            .show(WindowInsetsCompat.Type.systemBars())
    }
}
