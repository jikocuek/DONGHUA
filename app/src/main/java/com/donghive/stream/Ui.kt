package com.donghive.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val Scheme = darkColorScheme(
    primary = Color(0xFF9C7BFF),
    onPrimary = Color(0xFF10081F),
    secondary = Color(0xFF3DDCFF),
    background = Color(0xFF0B0B14),
    surface = Color(0xFF14141F),
    surfaceVariant = Color(0xFF1E1E2C),
    onBackground = Color(0xFFEDEDF7),
    onSurface = Color(0xFFEDEDF7),
    onSurfaceVariant = Color(0xFFA8A8BF),
)

@Composable
fun DonghiveTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Scheme, content = content)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Error(val msg: String) : UiState<Nothing>
    data class Ok<T>(val data: T) : UiState<T>
}

@Composable
fun Loading(modifier: Modifier = Modifier.fillMaxSize()) {
    Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun ErrorView(msg: String, modifier: Modifier = Modifier.fillMaxSize(), onRetry: () -> Unit) {
    Column(
        modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Gagal memuat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            msg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        Button(onClick = onRetry) { Text("Coba lagi") }
    }
}

@Composable
fun Chip(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .background(bg, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        color = fg,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
    )
}

@Composable
fun PosterCard(item: Item, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AsyncImage(
                model = item.poster,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(0.55f to Color.Transparent, 1f to Color(0xDD000000)),
                    ),
                ),
            )
            if (item.badge.isNotBlank()) {
                Chip(
                    item.badge,
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary,
                    Modifier.align(Alignment.BottomStart).padding(6.dp),
                )
            }
            if (item.type.isNotBlank()) {
                Chip(
                    item.type,
                    Color(0xAA000000),
                    Color.White,
                    Modifier.align(Alignment.TopEnd).padding(6.dp),
                )
            }
        }
        Text(
            item.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
        )
    }
}

/** Grid poster dengan infinite scroll; semua halaman diambil live. */
@Composable
fun PagedGrid(
    key: Any?,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    loader: suspend (Int) -> List<Item>,
) {
    var items by remember(key) { mutableStateOf(emptyList<Item>()) }
    var page by remember(key) { mutableIntStateOf(0) }
    var loading by remember(key) { mutableStateOf(false) }
    var end by remember(key) { mutableStateOf(false) }
    var error by remember(key) { mutableStateOf<String?>(null) }
    val load by rememberUpdatedState(loader)
    val scope = rememberCoroutineScope()

    fun loadNext() {
        if (loading || end) return
        loading = true
        error = null
        scope.launch {
            try {
                val next = load(page + 1)
                val fresh = next.filter { n -> items.none { it.url == n.url } }
                if (fresh.isEmpty()) end = true
                items = items + fresh
                page += 1
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Gagal memuat"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(key) { loadNext() }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(110.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier,
    ) {
        itemsIndexed(items, key = { _, it -> it.url }) { i, item ->
            PosterCard(item, { onOpen(item.url) })
            if (i >= items.size - 4) {
                LaunchedEffect(items.size) { loadNext() }
            }
        }
        if (loading) {
            item(span = { GridItemSpan(maxLineSpan) }) { Loading(Modifier.fillMaxWidth().padding(16.dp)) }
        }
        error?.let { msg ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                ErrorView(msg, Modifier.fillMaxWidth()) { loadNext() }
            }
        }
        if (!loading && error == null && items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "Tidak ada hasil",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
