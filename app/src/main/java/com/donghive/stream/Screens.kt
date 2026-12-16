package com.donghive.stream

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

// ───────────────────────── HOME (auto-refresh tiap 60 dtk) ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(open: (String) -> Unit) {
    var state by remember { mutableStateOf<UiState<List<Section>>>(UiState.Loading) }
    var tick by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            tick++
        }
    }
    LaunchedEffect(tick) {
        try {
            state = UiState.Ok(Repo.home())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (state !is UiState.Ok) state = UiState.Error(e.message ?: "Gagal memuat")
        }
        refreshing = false
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { refreshing = true; tick++ },
        modifier = Modifier.fillMaxSize(),
    ) {
        when (val s = state) {
            UiState.Loading -> Loading()
            is UiState.Error -> ErrorView(s.msg) { state = UiState.Loading; tick++ }
            is UiState.Ok -> LazyColumn(Modifier.fillMaxSize()) {
                item { Hero(s.data.firstOrNull()?.items?.take(6).orEmpty(), open) }
                items(s.data) { sec ->
                    Text(
                        sec.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 10.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(sec.items, key = { it.url }) { PosterCard(it, { open(it.url) }, Modifier.width(120.dp)) }
                    }
                }
                item { Box(Modifier.height(24.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Hero(list: List<Item>, open: (String) -> Unit) {
    if (list.isEmpty()) return
    val pager = rememberPagerState { list.size }
    LaunchedEffect(list.size) {
        if (list.size > 1) while (true) {
            delay(5000)
            pager.animateScrollToPage((pager.currentPage + 1) % list.size)
        }
    }
    Box(Modifier.fillMaxWidth().height(380.dp)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
            val it = list[i]
            Box(Modifier.fillMaxSize().clickable { open(it.url) }) {
                AsyncImage(it.poster, it.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.3f to Color.Transparent,
                                1f to MaterialTheme.colorScheme.background,
                            ),
                        ),
                    ),
                )
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp).padding(bottom = 14.dp)) {
                    if (it.badge.isNotBlank()) {
                        Chip(it.badge, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                    }
                    Text(
                        it.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                    Button(onClick = { open(it.url) }) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Text("Tonton")
                    }
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            repeat(list.size) { i ->
                Box(
                    Modifier.size(if (i == pager.currentPage) 16.dp else 6.dp, 6.dp)
                        .clip(CircleShape)
                        .background(if (i == pager.currentPage) MaterialTheme.colorScheme.primary else Color(0x66FFFFFF)),
                )
            }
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
    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(orders) { (k, v) -> FilterChip(order == k, { order = k }, { Text(v) }) }
            items(statuses) { (k, v) -> FilterChip(status == k, { status = k }, { Text(v) }) }
        }
        PagedGrid(key = order + status, onOpen = open, modifier = Modifier.weight(1f)) { p ->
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
        delay(500)
        submitted = q.trim()
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = q,
            onValueChange = { q = it },
            singleLine = true,
            placeholder = { Text("Cari donghua…") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        )
        if (submitted.length >= 2) {
            PagedGrid(key = submitted, onOpen = open, modifier = Modifier.weight(1f)) { p ->
                Repo.search(submitted, p)
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Ketik minimal 2 huruf", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ───────────────────────── DETAIL ─────────────────────────

@Composable
fun DetailScreen(url: String, onBack: () -> Unit, onPlay: (String) -> Unit) {
    var state by remember(url) { mutableStateOf<UiState<Detail>>(UiState.Loading) }
    var tick by remember(url) { mutableIntStateOf(0) }
    LaunchedEffect(url, tick) {
        try {
            state = UiState.Ok(Repo.detail(url))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state = UiState.Error(e.message ?: "Gagal memuat")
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
            modifier = Modifier.padding(8.dp).background(Color(0x99000000), CircleShape),
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", tint = Color.White) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailBody(d: Detail, onPlay: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val first = d.episodes.lastOrNull()
    val latest = d.episodes.firstOrNull()
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(Modifier.fillMaxWidth().height(320.dp)) {
                AsyncImage(
                    d.poster, null,
                    Modifier.fillMaxSize().alpha(0.35f),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(0f to Color.Transparent, 1f to MaterialTheme.colorScheme.background),
                        ),
                    ),
                )
                Row(
                    Modifier.align(Alignment.BottomStart).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AsyncImage(
                        d.poster, d.title,
                        Modifier.width(120.dp).height(180.dp).clip(RoundedCornerShape(12.dp)),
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
                if (first != null) Button(onClick = { onPlay(first.url) }) {
                    Icon(Icons.Filled.PlayArrow, null); Text("Mulai")
                }
                if (latest != null && latest != first) OutlinedButton(onClick = { onPlay(latest.url) }) {
                    Text("Episode terbaru")
                }
            }
        }
        if (d.genres.isNotEmpty()) item {
            FlowRow(
                Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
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
                modifier = Modifier.clickable { expanded = !expanded }.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        item {
            Text(
                "Episode (${d.episodes.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
            )
        }
        if (d.episodes.isEmpty()) item {
            Text(
                "Belum ada episode.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
        items(d.episodes, key = { it.url }) { ep ->
            Row(
                Modifier.fillMaxWidth()
                    .clickable { onPlay(ep.url) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    ep.num.ifBlank { "•" },
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Column(Modifier.weight(1f)) {
                    Text(ep.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                    if (ep.date.isNotBlank()) Text(
                        ep.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        item { Box(Modifier.height(24.dp)) }
    }
}
