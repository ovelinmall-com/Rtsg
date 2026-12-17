package com.ovelinmall.nativeapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Stats(val platformCount: Long, val serviceCount: Long, val completedOrderCount: Long)
data class Smm2Platform(val slug: String, val name: String, val hint: String)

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

    /** GET /api/stats/social-overview */
    suspend fun stats(): Stats {
        val o = JSONObject(get("/api/stats/social-overview"))
        return Stats(o.getLong("platformCount"), o.getLong("serviceCount"), o.getLong("completedOrderCount"))
    }

    /** GET /api/settings/service-maintenance -> { slug: bool } */
    suspend fun maintenance(): Map<String, Boolean> {
        val o = JSONObject(get("/api/settings/service-maintenance"))
        val m = HashMap<String, Boolean>()
        for (k in o.keys()) m[k] = o.optBoolean(k, false)
        return m
    }

    /** GET /api/smm2/platforms */
    suspend fun smm2Platforms(): List<Smm2Platform> {
        val a = JSONArray(get("/api/smm2/platforms"))
        val out = ArrayList<Smm2Platform>()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            out.add(Smm2Platform(o.getString("slug"), o.getString("name"), o.optString("hint", "")))
        }
        return out
    }
}
