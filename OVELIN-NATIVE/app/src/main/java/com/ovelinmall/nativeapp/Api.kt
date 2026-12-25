package com.ovelinmall.nativeapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.CookieHandler
import java.net.HttpURLConnection
import java.net.URL
import java.net.URI
import java.util.UUID

/** HTTP client shared by native pages. The cookie store is deliberately shared so the
 * native login screen (when ported) and protected wallet endpoints use the same session. */
object Api {
    const val BASE = "https://ovelinmall.com"

    private val cookies = CookieManager(null, CookiePolicy.ACCEPT_ALL)

    init {
        CookieHandler.setDefault(cookies)
    }

    class ApiException(val status: Int, override val message: String) : IOException(message)

    /** Cookie header shared with the React WebView compatibility layer. */
    fun cookieHeader(): String = runCatching {
        cookies.get(URI(BASE), emptyMap())
            .entries
            .firstOrNull { it.key.equals("Cookie", ignoreCase = true) }
            ?.value
            ?.joinToString("; ")
            .orEmpty()
    }.getOrDefault("")

    /** Import first-party WebView cookies so already-open native screens keep the same session. */
    fun importWebCookies(header: String) {
        if (header.isBlank()) return
        val setCookies = header.split(';')
            .map { it.trim() }
            .filter { it.isNotBlank() && it.contains('=') }
            .map { "$it; Domain=ovelinmall.com; Path=/; Secure" }
        if (setCookies.isNotEmpty()) {
            runCatching { cookies.put(URI(BASE), mapOf("Set-Cookie" to setCookies)) }
        }
    }

    private suspend fun request(
        path: String,
        method: String = "GET",
        body: JSONObject? = null
    ): String = withContext(Dispatchers.IO) {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15000
        c.readTimeout = 25000
        c.setRequestProperty("Accept", "application/json")
        try {
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(response).optString("error") }
                    .getOrNull().orEmpty().ifBlank { "HTTP $code" }
                throw ApiException(code, message)
            }
            response
        } finally {
            c.disconnect()
        }
    }

    suspend fun getJson(path: String): JSONObject = JSONObject(request(path))

    suspend fun getArray(path: String): org.json.JSONArray = org.json.JSONArray(request(path))

    suspend fun postJson(path: String, body: JSONObject): JSONObject =
        JSONObject(request(path, "POST", body))

    suspend fun patch(path: String, body: JSONObject): JSONObject =
        JSONObject(request(path, "PATCH", body))

    suspend fun delete(path: String): JSONObject =
        JSONObject(request(path, "DELETE"))

    /** Uploads the already-compressed receipt using the same multipart field name as the web app. */
    suspend fun uploadReceipt(bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val boundary = "----Ovelin-${UUID.randomUUID()}"
        val c = URL(BASE + "/api/receipts/upload").openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 20000
        c.readTimeout = 30000
        c.doOutput = true
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        try {
            c.outputStream.use { out ->
                out.write("--$boundary\r\n".toByteArray())
                out.write("Content-Disposition: form-data; name=\"file\"; filename=\"receipt.jpg\"\r\n".toByteArray())
                out.write("Content-Type: image/jpeg\r\n\r\n".toByteArray())
                out.write(bytes)
                out.write("\r\n--$boundary--\r\n".toByteArray())
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(response).optString("error") }
                    .getOrNull().orEmpty().ifBlank { "HTTP $code" }
                throw ApiException(code, message)
            }
            JSONObject(response).getString("receiptPath")
        } finally {
            c.disconnect()
        }
    }

    /** Public settings are not user-specific; authentication is not required. */
    suspend fun maintenance(): Map<String, Boolean> {
        val o = getJson("/api/settings/service-maintenance")
        val m = HashMap<String, Boolean>()
        for (k in o.keys()) m[k] = o.optBoolean(k, false)
        return m
    }
}
