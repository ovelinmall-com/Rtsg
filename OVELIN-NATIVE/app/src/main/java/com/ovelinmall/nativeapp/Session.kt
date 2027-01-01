package com.ovelinmall.nativeapp

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.CookieHandler
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpCookie
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/** Cookie session, same as the website: POST /auth/login sets it, GET /auth/me reads it. */
object Session {
    var user by mutableStateOf<JSONObject?>(null)
        private set

    private val jar = CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER)

    /** Call once before any request: restores the saved cookies (app-private storage). */
    fun init(context: Context) {
        Demo.init(context)
        if (Demo.enabled) user = Demo.userJson()
        val prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)
        val uri = URI(Api.BASE)
        runCatching {
            val saved = JSONArray(prefs.getString("cookies", "[]"))
            for (i in 0 until saved.length()) {
                val o = saved.getJSONObject(i)
                val left = if (o.getLong("expires") < 0) -1L else (o.getLong("expires") - System.currentTimeMillis()) / 1000
                if (left == -1L || left > 0) jar.cookieStore.add(uri, HttpCookie(o.getString("name"), o.getString("value")).apply {
                    path = "/"; domain = uri.host; maxAge = left; secure = true; version = 0
                })
            }
        }
        CookieHandler.setDefault(object : CookieHandler() {
            override fun get(u: URI, h: MutableMap<String, MutableList<String>>) = jar.get(u, h)
            override fun put(u: URI, h: MutableMap<String, MutableList<String>>) {
                jar.put(u, h)
                if (h.keys.none { it != null && it.equals("Set-Cookie", true) }) return
                val out = JSONArray()
                for (c in jar.cookieStore.cookies) out.put(JSONObject().put("name", c.name).put("value", c.value)
                    .put("expires", if (c.maxAge < 0) -1L else System.currentTimeMillis() + c.maxAge * 1000))
                prefs.edit().putString("cookies", out.toString()).apply()
            }
        })
    }

    private suspend fun call(method: String, path: String, body: JSONObject? = null): Pair<Int, String> = withContext(Dispatchers.IO) {
        if (Demo.enabled) return@withContext Demo.handle(method, path, body)
        val c = URL(Api.BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        // HttpURLConnection has no PATCH in its allowed list; Android's OkHttp-backed one accepts it,
        // and the field is set reflectively where it does not
        runCatching { c.requestMethod = method }.onFailure {
            HttpURLConnection::class.java.getDeclaredField("method").apply { isAccessible = true }.set(c, method)
        }
        c.setRequestProperty("Accept", "application/json")
        try {
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally {
            c.disconnect()
        }
    }

    /** Authenticated GET with the session cookie. Throws on any non-2xx answer. */
    suspend fun get(path: String): String {
        val (code, text) = call("GET", path)
        if (code == 401) user = null
        if (code !in 200..299) throw java.io.IOException("HTTP $code")
        return text
    }

    /** POST JSON. Returns null on success, otherwise the server's message. A network error is
     *  reported as unknown outcome: the request may have reached the server. */
    suspend fun send(path: String, body: JSONObject): String? = runCatching {
        val (code, text) = call("POST", path, body)
        if (code in 200..299) null else runCatching { JSONObject(text).getString("error") }.getOrDefault("فشل الطلب ($code)")
    }.getOrElse { "انقطع الاتصال. راجع سجل المعاملات قبل إعادة الإرسال" }

    /** multipart field "file" to /api/receipts/upload, returns receiptPath */
    suspend fun uploadReceipt(jpeg: ByteArray): String = upload("/api/receipts/upload", "file", "receiptPath", jpeg)

    suspend fun upload(path: String, field: String, resultKey: String, jpeg: ByteArray): String = withContext(Dispatchers.IO) {
        if (Demo.enabled) return@withContext "demo-receipt"
        val boundary = "ovelin" + System.currentTimeMillis()
        val c = URL(Api.BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 60000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        try {
            c.outputStream.use {
                it.write("--$boundary\r\nContent-Disposition: form-data; name=\"$field\"; filename=\"image.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n".toByteArray())
                it.write(jpeg)
                it.write("\r\n--$boundary--\r\n".toByteArray())
            }
            if (c.responseCode !in 200..299) throw java.io.IOException("upload ${c.responseCode}")
            JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getString(resultKey)
        } finally {
            c.disconnect()
        }
    }

    suspend fun post(path: String, body: JSONObject): Pair<Int, String> = call("POST", path, body)

    suspend fun delete(path: String) {
        val (code, _) = call("DELETE", path)
        if (code !in 200..299) throw java.io.IOException("HTTP $code")
    }

    /** Authenticated binary GET (receipt images). */
    suspend fun bytes(path: String): ByteArray = withContext(Dispatchers.IO) {
        val c = URL(if (path.startsWith("http")) path else Api.BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        try {
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
            c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }

    /** PATCH, returns null on success. */
    suspend fun patch(path: String, body: JSONObject): String? = runCatching {
        val (code, text) = call("PATCH", path, body)
        if (code in 200..299) null else runCatching { JSONObject(text).getString("error") }.getOrDefault("فشل الطلب ($code)")
    }.getOrElse { "تعذر تنفيذ التعديل، راجع القائمة قبل الإعادة" }

    suspend fun put(path: String, body: JSONObject): String? = runCatching {
        val (code, text) = call("PUT", path, body)
        if (code in 200..299) null else runCatching { JSONObject(text).getString("error") }.getOrDefault("فشل الطلب ($code)")
    }.getOrElse { "تعذر الحفظ" }

    suspend fun googleSignIn(idToken: String): String? = runCatching {
        val (code, text) = call("POST", "/api/auth/google", JSONObject().put("idToken", idToken))
        if (code in 200..299) {
            refresh()
            if (user == null) "تعذر بدء الجلسة" else null
        } else runCatching { JSONObject(text).getString("error") }.getOrDefault("فشل الدخول ($code)")
    }.getOrElse { "تعذر الاتصال بالسيرفر" }

    /** Returns null on success, otherwise the server's error message. */
    suspend fun login(identifier: String, password: String): String? = runCatching {
        val (code, text) = call("POST", "/api/auth/login", JSONObject().put("identifier", identifier).put("password", password))
        if (code in 200..299) { user = JSONObject(text).getJSONObject("user"); null }
        else runCatching { JSONObject(text).getString("error") }.getOrDefault("خطأ غير متوقع")
    }.getOrElse { "تعذر الاتصال بالسيرفر" }

    /** A network failure keeps the current state; only 401/403 signs out. */
    suspend fun refresh() {
        runCatching {
            val (code, text) = call("GET", "/api/auth/me")
            if (code in 200..299) user = JSONObject(text) else if (code == 401 || code == 403) user = null
        }
    }

    /** Offline demo: no server, answers come from memory. */
    fun enterDemo() {
        Demo.enable()
        user = Demo.userJson()
    }

    suspend fun logout() {
        if (Demo.enabled) { Demo.disable(); user = null; return }
        Push.unregister()
        runCatching { call("POST", "/api/auth/logout") }
        jar.cookieStore.removeAll()
        CookieHandler.getDefault()?.put(URI(Api.BASE), mutableMapOf("Set-Cookie" to mutableListOf()))
        user = null
    }
}
