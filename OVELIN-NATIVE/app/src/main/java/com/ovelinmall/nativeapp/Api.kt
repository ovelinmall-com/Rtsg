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
        if (Demo.enabled) {
            val (code, text) = Demo.handle("GET", path, null)
            if (code !in 200..299) throw IOException("HTTP $code")
            return@withContext text
        }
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

    /** GET /api/products or /api/code-products ?platform= ; amount = digits of quantity (or name) */
    suspend fun codeProducts(platform: String, path: String = "/api/products"): List<CodePackage> {
        val a = org.json.JSONArray(get(path + "?platform=" + java.net.URLEncoder.encode(platform, "UTF-8").replace("+", "%20")))
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val q = if (o.isNull("quantity")) o.optString("name") else o.optString("quantity")
            CodePackage(o.getInt("id"), q.filter { it in '0'..'9' }.toIntOrNull() ?: -1, o.optString("price").toDoubleOrNull() ?: 0.0, o.optInt("available"))
        }
    }

    /** GET /api/subscription-plans */
    suspend fun plans(): List<Plan> {
        val a = org.json.JSONArray(get("/api/subscription-plans"))
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            fun s(k: String) = if (o.isNull(k)) "" else o.optString(k)
            val img = s("imageUrl").let { if (it.startsWith("/")) BASE + it else it }
            Plan(s("name"), s("productName"), o.optInt("intervalDays"), o.optString("price").toDoubleOrNull() ?: 0.0, img, s("description"), o.optInt("id"))
        }
    }

    /** GET /api/freefire-accounts */
    suspend fun ffAccounts(): List<FFAccount> {
        val a = org.json.JSONArray(get("/api/freefire-accounts"))
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val tags = listOf(
                Triple("level", "trophy", "مستوى %s"), Triple("evo_weapons_count", "zap", "Evo %s"), Triple("skins_count", "shirt", "%s سكن"),
                Triple("characters_count", "users", "%s شخصية"), Triple("rank", "medal", "%s"), Triple("server", "globe", "%s")
            ).filter { !o.isNull(it.first) && o.optString(it.first).isNotEmpty() }.map { it.second to it.third.format(o.optString(it.first)) }
            val cover = o.optString("cover_image").let { if (it.startsWith("/")) BASE + it else it }
            fun list(k: String) = o.optJSONArray(k)?.let { j -> List(j.length()) { j.getString(it) } } ?: emptyList()
            val images = (listOf(cover) + list("images").map { if (it.startsWith("/")) BASE + it else it }).filter { it.isNotEmpty() }
            val stats = listOf("level", "evo_weapons_count", "skins_count", "characters_count", "rank", "server")
                .filter { !o.isNull(it) && o.optString(it).isNotEmpty() }.associateWith { o.optString(it) }
            val desc = if (o.isNull("description")) "" else o.optString("description")
            FFAccount(o.optString("account_name"), o.optString("price").toDoubleOrNull() ?: 0.0, o.optString("status"), cover, tags, images, stats, desc, list("features"))
        }
    }

    /** GET /api/products?platform= (full product rows) */
    suspend fun products(platform: String, key: String = "platform"): List<Product> {
        val a = org.json.JSONArray(get("/api/products?$key=" + java.net.URLEncoder.encode(platform, "UTF-8")))
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            fun s(k: String) = if (o.isNull(k)) "" else o.optString(k)
            val img = s("imageUrl").let { if (it.startsWith("/")) BASE + it else it }
            Product(o.getInt("id"), s("name"), s("description"), s("price").toDoubleOrNull() ?: 0.0, s("oldPrice").toDoubleOrNull(), s("platform"),
                s("quantity"), s("deliveryTime"), img, s("badge"), s("ratingAvg").toDoubleOrNull() ?: 0.0, o.optInt("ratingCount"), o.optInt("salesCount"))
        }
    }

    suspend fun text(path: String): String = get(path)

    /** POST json -> (ok, error message) */
    suspend fun post(path: String, body: JSONObject): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (Demo.enabled) {
            val (code, text) = Demo.handle("POST", path, body)
            return@withContext (code in 200..299) to (runCatching { JSONObject(text).getString("error") }.getOrDefault(""))
        }
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        try {
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            if (c.responseCode in 200..299) true to ""
            else false to (runCatching { JSONObject(c.errorStream.bufferedReader().use { it.readText() }).getString("error") }.getOrDefault("حدث خطأ"))
        } finally {
            c.disconnect()
        }
    }

    /** GET /api/products/{id} -> product and its category */
    suspend fun product(id: Int): Pair<Product, String> {
        val o = JSONObject(get("/api/products/$id"))
        fun s(k: String) = if (o.isNull(k)) "" else o.optString(k)
        val img = s("imageUrl").let { if (it.startsWith("/")) BASE + it else it }
        return Product(o.getInt("id"), s("name"), s("description"), s("price").toDoubleOrNull() ?: 0.0, s("oldPrice").toDoubleOrNull(), s("platform"),
            s("quantity"), s("deliveryTime"), img, s("badge"), s("ratingAvg").toDoubleOrNull() ?: 0.0, o.optInt("ratingCount"), o.optInt("salesCount")) to s("category")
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
