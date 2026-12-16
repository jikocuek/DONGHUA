package com.donghive.stream

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class Item(val title: String, val url: String, val poster: String, val badge: String, val type: String)
data class Section(val title: String, val items: List<Item>)
data class Episode(val num: String, val title: String, val date: String, val url: String)
data class Detail(
    val title: String,
    val poster: String,
    val synopsis: String,
    val info: List<Pair<String, String>>,
    val genres: List<String>,
    val episodes: List<Episode>,
)
data class Mirror(val name: String, val url: String, val embed: Boolean = true)
data class PlayerData(
    val title: String,
    val mirrors: List<Mirror>,
    val prev: String?,
    val next: String?,
    val series: String?,
)

/** Semua data diambil LIVE dari situs setiap kali dipanggil (tanpa cache). */
object Repo {
    // Ganti di sini bila domain berubah.
    const val BASE = "https://donghive.vip"
    const val UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private suspend fun fetch(url: String): Document = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url)
            .header("User-Agent", UA)
            .header("Accept-Language", "id,en;q=0.8")
            .header("Referer", "$BASE/")
            .build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            Jsoup.parse(r.body?.string().orEmpty(), url)
        }
    }

    private fun Element.poster(): String {
        for (img in select("img")) {
            for (k in listOf("data-lazy-src", "data-src", "data-original", "src")) {
                val v = img.absUrl(k)
                if (v.isNotBlank() && !v.startsWith("data:")) return v
            }
            val set = img.attr("data-lazy-srcset").ifBlank { img.attr("srcset") }
            val first = set.split(",").firstOrNull()?.trim()?.substringBefore(" ").orEmpty()
            if (first.isNotBlank() && !first.startsWith("data:")) {
                return org.jsoup.internal.StringUtil.resolve(img.baseUri(), first)
            }
        }
        // Fallback: background-image di style
        val style = selectFirst("[style*=url(]")?.attr("style").orEmpty()
        val m = Regex("""url\(['"]?([^'")]+)""").find(style)?.groupValues?.get(1)
        return m?.let { org.jsoup.internal.StringUtil.resolve(baseUri(), it) }.orEmpty()
    }

    private fun cards(root: Element): List<Item> = root.select("article.bs").mapNotNull { a ->
        val link = a.selectFirst("a[href]") ?: return@mapNotNull null
        val title = a.selectFirst("div.tt h2")?.text()?.takeIf { it.isNotBlank() }
            ?: a.selectFirst("div.tt")?.ownText()?.trim()?.takeIf { it.isNotBlank() }
            ?: link.attr("title")
        if (title.isBlank()) return@mapNotNull null
        Item(
            title = title,
            url = link.absUrl("href"),
            poster = a.poster(),
            badge = a.selectFirst(".epx")?.text().orEmpty(),
            type = a.selectFirst(".typez")?.text().orEmpty(),
        )
    }.distinctBy { it.url }

    suspend fun home(): List<Section> {
        val doc = fetch("$BASE/")
        val sections = doc.select("div.bixbox:not(:has(div.bixbox))").mapNotNull { box ->
            val items = cards(box)
            if (items.isEmpty()) return@mapNotNull null
            val title = box.selectFirst(".releases h1, .releases h2, .releases h3, h2, h3")?.text()
                ?.takeIf { it.isNotBlank() } ?: "Terbaru"
            Section(title, items)
        }
        if (sections.isNotEmpty()) return sections
        val all = cards(doc)
        if (all.isEmpty()) throw IOException("Konten tidak ditemukan (situs mungkin memblokir / struktur berubah)")
        return listOf(Section("Terbaru", all))
    }

    /** order: update | popular | latest | title ; status: "" | Ongoing | Completed */
    suspend fun browse(page: Int, order: String, status: String): List<Item> {
        val s = URLEncoder.encode(status, "UTF-8")
        return cards(fetch("$BASE/anime/?page=$page&status=$s&type=&order=$order"))
    }

    suspend fun search(query: String, page: Int): List<Item> {
        val q = URLEncoder.encode(query, "UTF-8")
        val url = if (page <= 1) "$BASE/?s=$q" else "$BASE/page/$page/?s=$q"
        return cards(fetch(url))
    }

    suspend fun detail(url: String): Detail {
        val d = fetch(url)
        val info = d.select(".info-content .spe span, .spe span").mapNotNull { sp ->
            val t = sp.text()
            val i = t.indexOf(':')
            if (i <= 0) null else t.substring(0, i).trim() to t.substring(i + 1).trim()
        }.filter { it.second.isNotBlank() }
        val eps = d.select(".eplister li a").map { a ->
            Episode(
                num = a.selectFirst(".epl-num")?.text().orEmpty(),
                title = a.selectFirst(".epl-title")?.text().orEmpty(),
                date = a.selectFirst(".epl-date")?.text().orEmpty(),
                url = a.absUrl("href"),
            )
        }
        return Detail(
            title = d.selectFirst("h1.entry-title")?.text().orEmpty(),
            poster = d.selectFirst(".thumb")?.poster().orEmpty(),
            synopsis = d.selectFirst(".entry-content[itemprop=description], .synp .entry-content")
                ?.text().orEmpty(),
            info = info,
            genres = d.select(".genxed a").map { it.text() },
            episodes = eps,
        )
    }

    private fun decodeMirror(v: String): String? {
        val html = try {
            String(Base64.decode(v, Base64.DEFAULT))
        } catch (e: IllegalArgumentException) {
            v
        }
        val src = Jsoup.parse(html).selectFirst("iframe")?.attr("src")?.takeIf { it.isNotBlank() }
            ?: html.trim().takeIf { it.startsWith("http") || it.startsWith("//") }
            ?: return null
        return if (src.startsWith("//")) "https:$src" else src
    }

    suspend fun player(url: String): PlayerData {
        val d = fetch(url)
        val mirrors = mutableListOf<Mirror>()
        d.select("select.mirror option").forEach { o ->
            val v = o.attr("value")
            if (v.isBlank()) return@forEach
            val u = decodeMirror(v) ?: return@forEach
            mirrors += Mirror(o.text().ifBlank { "Server ${mirrors.size + 1}" }, u)
        }
        if (mirrors.isEmpty()) {
            val bad = Regex("disqus|facebook|twitter|google\\.com/recaptcha|youtube\\.com/embed/videoseries")
            d.select("#pembed iframe, .video-content iframe, .player-embed iframe, .megavid iframe, iframe[src]")
                .map { it.attr("src") }
                .firstOrNull { it.isNotBlank() && !bad.containsMatchIn(it) }
                ?.let { mirrors += Mirror("Default", if (it.startsWith("//")) "https:$it" else it) }
        }
        mirrors += Mirror("Halaman Web", url, embed = false)
        return PlayerData(
            title = d.selectFirst("h1.entry-title")?.text().orEmpty(),
            mirrors = mirrors,
            prev = d.selectFirst("a[rel=prev]")?.absUrl("href")?.takeIf { it.isNotBlank() },
            next = d.selectFirst("a[rel=next]")?.absUrl("href")?.takeIf { it.isNotBlank() },
            series = d.selectFirst(".nvsc a")?.absUrl("href")?.takeIf { it.isNotBlank() },
        )
    }
}
