package com.ghostlog.app

import android.app.Notification
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Logs incoming message notifications and records when they disappear.
 * This service posts no notifications itself.
 */
class LoggerService : NotificationListenerService() {

    private lateinit var db: Db

    // Apps whose notifications are worth keeping. Add more package names here.
    private val messaging = setOf(
        "com.whatsapp", "com.whatsapp.w4b",
        "com.instagram.android",
        "org.telegram.messenger", "org.thunderdog.challegram",
        "com.facebook.orca", "com.facebook.mlite",
        "org.thoughtcrime.securesms",            // Signal
        "com.snapchat.android",
        "com.discord",
        "com.google.android.apps.messaging",     // Google Messages / SMS
        "com.samsung.android.messaging",
        "com.viber.voip",
        "kik.android",
        "com.microsoft.teams"
    )

    override fun onListenerConnected() { db = Db(applicationContext) }

    private fun ensureDb() { if (!this::db.isInitialized) db = Db(applicationContext) }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        ensureDb()
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        if (!messaging.contains(pkg)) return

        val n = sbn.notification ?: return
        // Skip ongoing/group-summary/silent-service notifications
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val x = n.extras
        val chat = (x.getCharSequence(Notification.EXTRA_TITLE) ?: "").toString().trim()
        var text = (x.getCharSequence(Notification.EXTRA_TEXT) ?: "").toString().trim()
        val big = (x.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: "").toString().trim()
        if (big.length > text.length) text = big
        if (text.isEmpty() && chat.isEmpty()) return
        // Ignore the "you have N new messages" summary lines
        if (text.matches(Regex("""\d+\s+(new\s+)?messages?""", RegexOption.IGNORE_CASE))) return

        db.insert("in", sbn.key ?: "$pkg:${sbn.id}", pkg, appLabel(pkg), chat, text, sbn.postTime)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        ensureDb()
        val pkg = sbn.packageName ?: return
        if (!messaging.contains(pkg)) return
        db.markRemoved(sbn.key ?: "$pkg:${sbn.id}", System.currentTimeMillis())
    }

    private fun appLabel(pkg: String): String = try {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) { pkg }
}
