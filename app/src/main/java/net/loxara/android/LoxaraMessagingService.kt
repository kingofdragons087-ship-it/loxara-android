package net.loxara.android

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class LoxaraMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val url = message.data["url"] ?: return
        if (!isSafeLoxaraNotificationUrl(url)) return

        val title = message.notification?.title ?: "تعريب جديد على LOXARA"
        val body = message.notification?.body
            ?: message.data["title"]
            ?: "تم نشر تعريب جديد"

        val openIntent = Intent(this, MainActivity::class.java).apply {
            action = "OPEN_TRANSLATION"
            putExtra("url", url)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            url.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, "loxara_updates")
            .setSmallIcon(R.drawable.loxara_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(this)
                .notify(url.hashCode(), notification)
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        com.google.firebase.messaging.FirebaseMessaging.getInstance()
            .subscribeToTopic("loxara_updates")
        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("loxara_test")
    }

    private fun isSafeLoxaraNotificationUrl(value: String): Boolean {
        return try {
            val uri = android.net.Uri.parse(value)
            uri.scheme == "https" &&
                uri.host?.lowercase() in setOf("www.loxara.net", "loxara.net")
        } catch (_: Exception) {
            false
        }
    }
}
