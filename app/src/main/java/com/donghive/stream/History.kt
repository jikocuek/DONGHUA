package com.donghive.stream

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Hist(val key: String, val title: String, val poster: String, val url: String, val badge: String)

/** Riwayat tonton lokal (maks 15). */
object History {
    private fun sp(c: Context) = c.getSharedPreferences("hist", Context.MODE_PRIVATE)

    fun all(c: Context): List<Hist> {
        val arr = try {
            JSONArray(sp(c).getString("l", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Hist(o.optString("k"), o.optString("t"), o.optString("p"), o.optString("u"), o.optString("b"))
        }
    }

    fun add(c: Context, h: Hist) {
        val old = all(c)
        val prev = old.firstOrNull { it.key == h.key }
        val merged = h.copy(
            poster = h.poster.ifBlank { prev?.poster.orEmpty() },
            badge = h.badge.ifBlank { prev?.badge.orEmpty() },
        )
        val arr = JSONArray()
        (listOf(merged) + old.filter { it.key != h.key }).take(15).forEach {
            arr.put(
                JSONObject().put("k", it.key).put("t", it.title).put("p", it.poster)
                    .put("u", it.url).put("b", it.badge),
            )
        }
        sp(c).edit().putString("l", arr.toString()).apply()
    }
}
