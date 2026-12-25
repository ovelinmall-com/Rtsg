package com.ovelinmall.nativeapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Api {
    const val BASE = "https://ovelinmall.com"

    private suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        c.setRequestProperty("Accept", "application/json")
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** GET /api/categories */
    suspend fun categories(): List<Category> {
        val a = org.json.JSONArray(get("/api/categories"))
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            Category(o.getString("slug"), o.optString("name"), o.optString("description"), o.optInt("productCount"))
        }
    }

    /** GET /api/settings/service-maintenance -> { slug: bool } */
    suspend fun maintenance(): Map<String, Boolean> {
        val o = JSONObject(get("/api/settings/service-maintenance"))
        val m = HashMap<String, Boolean>()
        for (k in o.keys()) m[k] = o.optBoolean(k, false)
        return m
    }
}
