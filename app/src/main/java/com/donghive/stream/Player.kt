package com.donghive.stream

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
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

@Composable
fun PlayerScreen(
    url: String,
    onBack: () -> Unit,
    onEpisode: (String) -> Unit,
    onSeries: (String) -> Unit,
) {
    var state by remember(url) { mutableStateOf<UiState<PlayerData>>(UiState.Loading) }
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

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
            Text(
                (state as? UiState.Ok)?.data?.title.orEmpty(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
        when (val s = state) {
            UiState.Loading -> Loading()
            is UiState.Error -> ErrorView(s.msg) { state = UiState.Loading; tick++ }
            is UiState.Ok -> {
                val d = s.data
                val cur = d.mirrors.getOrNull(sel)
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
                    if (cur != null) PlayerWebView(cur.url, Modifier.fillMaxSize())
                }
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { d.prev?.let(onEpisode) },
                        enabled = d.prev != null,
                        modifier = Modifier.weight(1f),
                    ) { Icon(Icons.Filled.KeyboardArrowLeft, null); Text("Sebelumnya") }
                    OutlinedButton(
                        onClick = { d.series?.let(onSeries) },
                        enabled = d.series != null,
                    ) { Icon(Icons.Filled.List, "Semua episode") }
                    OutlinedButton(
                        onClick = { d.next?.let(onEpisode) },
                        enabled = d.next != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Berikutnya"); Icon(Icons.Filled.KeyboardArrowRight, null) }
                }
                Text(
                    "Server",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(d.mirrors) { i, m -> FilterChip(sel == i, { sel = i }, { Text(m.name) }) }
                }
                Text(
                    "Jika video tidak muncul, ganti server. “Halaman Web” memuat halaman episode langsung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlayerWebView(url: String, modifier: Modifier = Modifier) {
    val activity = LocalContext.current as Activity
    key(url) {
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
                    }
                    webViewClient = object : WebViewClient() {
                        // Blokir iklan/popup: klik user yang mengarah ke host lain diabaikan.
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                            request.isForMainFrame && request.hasGesture() && request.url.host != host
                    }
                    webChromeClient = FullscreenClient(activity)
                    loadUrl(url, mapOf("Referer" to Repo.BASE + "/"))
                }
            },
            onRelease = { it.destroy() },
        )
    }
}

private class FullscreenClient(private val activity: Activity) : WebChromeClient() {
    private var custom: View? = null
    private var callback: WebChromeClient.CustomViewCallback? = null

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
