package com.donghive.stream

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ───────────────────────── HOME (live, auto-refresh 30 dtk) ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(open: (String) -> Unit, onSearch: () -> Unit) {
    val ctx = LocalContext.current
    var state by remember { mutableStateOf<UiState<List<Section>>>(UiState.Loading) }
    var tick by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    var updated by remember { mutableStateOf("") }
    var hist by remember { mutableStateOf(History.all(ctx)) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            tick++
        }
    }
    LaunchedEffect(tick) {
        try {
            state = UiState.Ok(Repo.home())
            updated = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (state !is UiState.Ok) state = UiState.Error(e.message ?: "Gagal memuat")
        }
        hist = History.all(ctx)
        refreshing = false
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { refreshing = true; tick++ },
        modifier = Modifier.fillMaxSize(),
    ) {
        when (val s = state) {
            UiState.Loading -> HomeSkeleton()
            is UiState.Error -> ErrorView(s.msg) { state = UiState.Loading; tick++ }
            is UiState.Ok -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = NavPad)) {
                item { Hero(s.data.firstOrNull()?.items?.take(6).orEmpty(), updated, open, onSearch) }
                if (hist.isNotEmpty()) {
                    item { SectionTitle("Lanjutkan Menonton") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) { items(hist, key = { it.key }) { h -> WideCard(h) { open(h.url) } } }
                    }
                }
                items(s.data) { sec ->
                    Column {
                        SectionTitle(sec.title)
                        val ranked = sec.title.contains("popul", true) || sec.title.contains("top", true)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(sec.items, key = { _, it -> it.url }) { i, it ->
                                PosterCard(it, { open(it.url) }, Modifier.width(124.dp), rank = if (ranked) i + 1 else null)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Hero(list: List<Item>, updated: String, open: (String) -> Unit, onSearch: () -> Unit) {
    val pager = rememberPagerState { list.size }
    LaunchedEffect(list.size) {
        if (list.size > 1) while (true) {
            delay(5000)
            pager.animateScrollToPage((pager.currentPage + 1) % list.size)
        }
    }
    Box(Modifier.fillMaxWidth().height(470.dp)) {
        if (list.isNotEmpty()) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
                val it = list[i]
                Box(Modifier.fillMaxSize().clickable { open(it.url) }) {
                    AsyncImage(it.poster, it.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color(0x99000000),
                                    0.25f to Color.Transparent,
                                    0.55f to Color(0x33000000),
                                    1f to Color.Black,
                                ),
                            ),
                        ),
                    )
                    Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (it.badge.isNotBlank()) {
                                Chip(it.badge, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                            }
                            if (it.type.isNotBlank()) Chip(it.type, Color(0x55FFFFFF), Color.White)
                        }
                        Text(
                            it.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                        )
                        Button(onClick = { open(it.url) }, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Text("Tonton sekarang", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(list.size) { i ->
                    val on = i == pager.currentPage
                    Box(
                        Modifier.size(if (on) 18.dp else 6.dp, 6.dp).clip(CircleShape)
                            .background(if (on) MaterialTheme.colorScheme.primary else Color(0x66FFFFFF)),
                    )
                }
            }
        }
        // Top bar
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Logo(34.dp)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    "DONGHIVE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        brush = Brush.linearGradient(listOf(Color.White, MaterialTheme.colorScheme.secondary)),
                    ),
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                )
                if (updated.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFFF4D6D)))
                        Text(
                            "  LIVE · $updated",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xCCFFFFFF),
                        )
                    }
                }
            }
            IconButton(
                onClick = onSearch,
                modifier = Modifier.background(Color(0x66000000), CircleShape),
            ) { Icon(Icons.Filled.Search, "Cari", tint = Color.White) }
        }
    }
}

// ───────────────────────── JELAJAHI ─────────────────────────

@Composable
fun BrowseScreen(open: (String) -> Unit) {
    val orders = listOf("update" to "Update", "popular" to "Populer", "latest" to "Terbaru", "title" to "A-Z")
    val statuses = listOf("" to "Semua", "Ongoing" to "Ongoing", "Completed" to "Tamat")
    var order by remember { mutableStateOf("update") }
    var status by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            "Jelajahi",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(orders) { (k, v) -> FilterChip(order == k, { order = k }, { Text(v) }) }
            items(statuses) { (k, v) -> FilterChip(status == k, { status = k }, { Text(v) }) }
        }
        PagedGrid(key = order + status, onOpen = open, modifier = Modifier.weight(1f), bottomPad = NavPad) { p ->
            Repo.browse(p, order, status)
        }
    }
}

// ───────────────────────── CARI ─────────────────────────

@Composable
fun SearchScreen(open: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf("") }
    LaunchedEffect(q) {
        delay(450)
        submitted = q.trim()
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        OutlinedTextField(
            value = q,
            onValueChange = { q = it },
            singleLine = true,
            placeholder = { Text("Cari donghua…") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(14.dp),
        )
        if (submitted.length >= 2) {
            PagedGrid(key = submitted, onOpen = open, modifier = Modifier.weight(1f), bottomPad = NavPad) { p ->
                Repo.search(submitted, p)
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Ketik minimal 2 huruf", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ───────────────────────── DETAIL (live, refresh 60 dtk) ─────────────────────────

@Composable
fun DetailScreen(url: String, onBack: () -> Unit, onPlay: (String) -> Unit) {
    var state by remember(url) { mutableStateOf<UiState<Detail>>(UiState.Loading) }
    var tick by remember(url) { mutableIntStateOf(0) }
    LaunchedEffect(url, tick) {
        while (true) {
            try {
                state = UiState.Ok(Repo.detail(url))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (state !is UiState.Ok) state = UiState.Error(e.message ?: "Gagal memuat")
            }
            delay(60_000)
        }
    }
    Box(Modifier.fillMaxSize()) {
        when (val s = state) {
            UiState.Loading -> Loading()
            is UiState.Error -> ErrorView(s.msg) { state = UiState.Loading; tick++ }
            is UiState.Ok -> DetailBody(s.data, onPlay)
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.statusBarsPadding().padding(8.dp).background(Color(0x99000000), CircleShape),
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", tint = Color.White) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailBody(d: Detail, onPlay: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val first = d.episodes.lastOrNull()
    val latest = d.episodes.firstOrNull()
    LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(340.dp)) {
                AsyncImage(d.poster, null, Modifier.fillMaxSize().alpha(0.4f), contentScale = ContentScale.Crop)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(colorStops = arrayOf(0f to Color.Transparent, 1f to Color.Black)),
                    ),
                )
                Row(
                    Modifier.align(Alignment.BottomStart).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AsyncImage(
                        d.poster, d.title,
                        Modifier.width(124.dp).height(186.dp).clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            d.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                        d.info.take(4).forEach { (k, v) ->
                            Text(
                                "$k: $v",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (first != null) Button(onClick = { onPlay(first.url) }, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.PlayArrow, null); Text("Mulai Ep ${first.num}")
                }
                if (latest != null && latest != first) {
                    OutlinedButton(onClick = { onPlay(latest.url) }, shape = RoundedCornerShape(14.dp)) {
                        Text("Terbaru Ep ${latest.num}")
                    }
                }
            }
        }
        if (d.genres.isNotEmpty()) item {
            FlowRow(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) { d.genres.forEach { SuggestionChip(onClick = {}, label = { Text(it) }) } }
        }
        if (d.synopsis.isNotBlank()) item {
            Text(
                d.synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { expanded = !expanded }.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        item { SectionTitle("Episode (${d.episodes.size})") }
        if (d.episodes.isEmpty()) item {
            Text(
                "Belum ada episode.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
        items(d.episodes, key = { it.url }) { ep ->
            EpisodeRow(ep, d.poster, false) { onPlay(ep.url) }
        }
    }
}
