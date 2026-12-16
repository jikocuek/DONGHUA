package com.donghive.stream

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.height
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import coil.compose.SubcomposeAsyncImage
import kotlin.math.cos
import kotlin.math.sin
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

val NavPad = 116.dp

@Composable
fun shimmerBrush(): Brush {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = 0f,
        targetValue = 1600f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "x",
    )
    return Brush.linearGradient(
        listOf(Color(0xFF111116), Color(0xFF22222B), Color(0xFF111116)),
        start = Offset(x - 400f, 0f),
        end = Offset(x, 200f),
    )
}

@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    Box(modifier.background(shimmerBrush()))
}

fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.95f else 1f, label = "bounce")
    this.graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

@Composable
fun Logo(logoSize: Dp, modifier: Modifier = Modifier) {
    val a = MaterialTheme.colorScheme.primary
    val b = MaterialTheme.colorScheme.secondary
    Canvas(modifier.size(logoSize)) {
        val w = this.size.width
        val r = w / 2f * 0.96f
        val hex = Path().apply {
            for (i in 0 until 6) {
                val ang = Math.toRadians((60 * i - 90).toDouble())
                val px = w / 2f + r * cos(ang).toFloat()
                val py = w / 2f + r * sin(ang).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(hex, Brush.linearGradient(listOf(a, b), start = Offset.Zero, end = Offset(w, w)))
        val play = Path().apply {
            moveTo(w * 0.42f, w * 0.30f)
            lineTo(w * 0.42f, w * 0.70f)
            lineTo(w * 0.73f, w * 0.50f)
            close()
        }
        drawPath(play, Color.Black)
    }
}

@Composable
fun Poster(model: Any?, desc: String?, modifier: Modifier = Modifier) {
    SubcomposeAsyncImage(
        model = model,
        contentDescription = desc,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = { ShimmerBox(Modifier.fillMaxSize()) },
        error = {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) { Logo(30.dp) }
        },
    )
}

@Composable
fun HomeSkeleton() {
    Column(Modifier.fillMaxSize()) {
        ShimmerBox(Modifier.fillMaxWidth().height(470.dp))
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) {
                ShimmerBox(Modifier.width(124.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(14.dp)))
            }
        }
    }
}

private val Scheme = darkColorScheme(
    primary = Color(0xFFA384FF),
    onPrimary = Color(0xFF0E0524),
    secondary = Color(0xFF3DDCFF),
    background = Color.Black,
    surface = Color(0xFF0C0C0F),
    surfaceVariant = Color(0xFF17171D),
    onBackground = Color(0xFFF2F2FA),
    onSurface = Color(0xFFF2F2FA),
    onSurfaceVariant = Color(0xFF9A9AAE),
    outline = Color(0xFF2A2A35),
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
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(start = 16.dp, top = 22.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(width = 4.dp, height = 18.dp).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))),
        )
        Text(
            text,
            modifier = Modifier.padding(start = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun PosterCard(item: Item, onClick: () -> Unit, modifier: Modifier = Modifier, rank: Int? = null) {
    Column(modifier.bounceClick(onClick).clip(RoundedCornerShape(14.dp))) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
        ) {
            Poster(item.poster, item.title, Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(colorStops = arrayOf(0.5f to Color.Transparent, 1f to Color(0xEE000000))),
                ),
            )
            if (rank != null) {
                Text(
                    "$rank",
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 2.dp),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                )
            }
            if (item.badge.isNotBlank()) {
                Chip(
                    item.badge,
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary,
                    Modifier.align(if (rank != null) Alignment.TopStart else Alignment.BottomStart).padding(6.dp),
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
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 7.dp, bottom = 2.dp, start = 2.dp),
        )
    }
}

@Composable
fun WideCard(h: Hist, onClick: () -> Unit) {
    Box(
        Modifier.width(210.dp).bounceClick(onClick).aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
    ) {
        Poster(h.poster, h.title, Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(colorStops = arrayOf(0.3f to Color.Transparent, 1f to Color(0xF0000000))),
            ),
        )
        Icon(
            Icons.Filled.PlayArrow, null, tint = Color.White,
            modifier = Modifier.align(Alignment.Center).size(38.dp)
                .background(Color(0x66000000), CircleShape).padding(4.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            if (h.badge.isNotBlank()) {
                Chip(h.badge, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
            }
            Text(
                h.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
fun EpisodeRow(ep: Episode, poster: String, current: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth()
            .bounceClick(onClick)
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(shape)
            .background(if (current) primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (current) primary else MaterialTheme.colorScheme.outline, shape)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.width(112.dp).aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Poster(poster, null, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color(0x55000000)))
            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(28.dp))
            if (ep.num.isNotBlank()) {
                Chip("EP ${ep.num}", Color(0xCC000000), Color.White, Modifier.align(Alignment.BottomStart).padding(5.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                ep.title.ifBlank { "Episode ${ep.num}" },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (ep.date.isNotBlank()) {
                Text(
                    ep.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (current) {
                Text(
                    "● Sedang diputar",
                    style = MaterialTheme.typography.labelSmall,
                    color = primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

class Tab(val route: String, val label: String, val icon: ImageVector)

/** Navbar melayang berbentuk pil. */
@Composable
fun FloatingNav(tabs: List<Tab>, current: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(32.dp)
    Row(
        modifier
            .shadow(20.dp, shape, ambientColor = primary, spotColor = primary)
            .clip(shape)
            .background(Color(0xF2101014))
            .border(1.dp, Color(0x33FFFFFF), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { t ->
            val sel = current == t.route
            Row(
                Modifier.clip(CircleShape)
                    .background(if (sel) primary.copy(alpha = 0.2f) else Color.Transparent)
                    .clickable { onSelect(t.route) }
                    .padding(horizontal = if (sel) 18.dp else 16.dp, vertical = 11.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(t.icon, t.label, tint = if (sel) primary else Color(0xFF8A8A99))
                AnimatedVisibility(sel) {
                    Text(
                        t.label,
                        color = primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Grid poster dengan infinite scroll; semua halaman diambil live. */
@Composable
fun PagedGrid(
    key: Any?,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomPad: Dp = 0.dp,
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
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp + bottomPad),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
