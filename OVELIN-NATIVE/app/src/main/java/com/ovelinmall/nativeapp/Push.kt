package com.ovelinmall.nativeapp

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

private const val CHANNEL = "ovelin_urgent"
private const val EXTRA_ROUTE = "route"

object Push {
    /** route of a tapped notification, consumed by MainActivity */
    var route by mutableStateOf<String?>(null)

    /** IMPORTANCE_HIGH makes notifications pop up at the top of the screen. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "الإشعارات العاجلة", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "الطلبات والشحن والدعم"
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun askPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= 33 && activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7)
    }

    fun handle(intent: Intent?) {
        intent?.getStringExtra(EXTRA_ROUTE)?.let { route = it; intent.removeExtra(EXTRA_ROUTE) }
    }

    /** Call after sign-in. Does nothing until google-services.json is added. */
    fun register() {
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { send(it) }
        }
    }

    /** On sign-out this phone must stop receiving the previous account's notifications. */
    fun unregister() {
        runCatching { FirebaseMessaging.getInstance().deleteToken() }
    }

    fun send(token: String) {
        CoroutineScope(Dispatchers.IO).launch { Session.send("/api/push/fcm-token", JSONObject().put("token", token)) }
    }

    fun show(context: Context, title: String, body: String, url: String) {
        createChannel(context)
        val uri = Uri.parse(url)
        val path = (uri.encodedPath?.takeIf { it.startsWith("/") } ?: "/") + (uri.encodedQuery?.let { "?$it" } ?: "")
        val id = System.currentTimeMillis().toInt()
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_ROUTE, path).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        // notify() is silently ignored when the permission was refused
        runCatching { context.getSystemService(NotificationManager::class.java).notify(id, notification) }
    }
}

/** The server sends data-only, high-priority messages, so this runs in foreground and background. */
class PushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        Session.init(applicationContext)
        Push.send(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val d = message.data
        val title = d["title"] ?: return
        Push.show(applicationContext, title, d["body"] ?: "", d["url"] ?: "/")
    }
}
