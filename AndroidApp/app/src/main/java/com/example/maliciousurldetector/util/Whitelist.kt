package com.example.maliciousurldetector.util

import android.content.Context
import android.content.Context.MODE_PRIVATE
import java.net.URI

object Whitelist {
    private const val PREF = "app_prefs"
    private const val KEY = "whitelist"

    private fun hostOf(s: String): String? = try {
        val u = if (s.startsWith("http", true)) s else "http://$s"
        URI(u).host?.lowercase()
    } catch (_: Exception) { null }

    fun get(ctx: Context): Set<String> =
        ctx.getSharedPreferences(PREF, MODE_PRIVATE)
            .getStringSet(KEY, emptySet()) ?: emptySet()

    fun add(ctx: Context, urlOrHost: String) {
        val h = hostOf(urlOrHost) ?: return
        val sp = ctx.getSharedPreferences(PREF, MODE_PRIVATE)
        val cur = sp.getStringSet(KEY, emptySet())?.toMutableSet() ?: mutableSetOf()
        cur += h
        sp.edit().putStringSet(KEY, cur).apply()
    }

    fun remove(ctx: Context, hostOrUrl: String) {
        val h = hostOf(hostOrUrl) ?: return
        val sp = ctx.getSharedPreferences(PREF, MODE_PRIVATE)
        val cur = sp.getStringSet(KEY, emptySet())?.toMutableSet() ?: mutableSetOf()
        cur -= h
        sp.edit().putStringSet(KEY, cur).apply()
    }

    fun contains(ctx: Context, urlOrHost: String): Boolean {
        val h = hostOf(urlOrHost) ?: return false
        return h in get(ctx)
    }
}
