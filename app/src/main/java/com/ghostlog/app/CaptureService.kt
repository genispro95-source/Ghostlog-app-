package com.ghostlog.app

import android.accessibilityservice.AccessibilityService
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Reads the chat screen so your OWN messages are kept even after you unsend them.
 * It watches the message box: when text you typed disappears (you sent or cleared it),
 * that text is logged as "out". It only runs in the chat apps listed in the config.
 */
class CaptureService : AccessibilityService() {

    private lateinit var db: Db
    private val lastCompose = HashMap<String, String>()  // per app: current text in the box
    private val chatTitle = HashMap<String, String>()    // per app: current chat name

    // Known resource ids for the chat name shown at the top (best-effort; falls back if absent).
    private val titleIds = mapOf(
        "com.whatsapp" to "com.whatsapp:id/conversation_contact_name",
        "com.google.android.apps.messaging" to "com.google.android.apps.messaging:id/conversation_title",
        "com.samsung.android.messaging" to "com.samsung.android.messaging:id/action_bar_title"
    )

    override fun onServiceConnected() { db = Db(applicationContext) }
    private fun ensureDb() { if (!this::db.isInitialized) db = Db(applicationContext) }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        ensureDb()
        val pkg = event.packageName?.toString() ?: return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> updateChat(pkg)

            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
                val src = event.source ?: return
                try {
                    if (!src.isEditable || src.isPassword) return
                    val now = (event.text?.joinToString(" ") ?: "").trim()
                    val prev = lastCompose[pkg] ?: ""
                    if (now.isEmpty() && prev.isNotEmpty()) {
                        log(pkg, prev)                 // box cleared -> you sent (or cleared) it
                        lastCompose[pkg] = ""
                    } else {
                        lastCompose[pkg] = now
                    }
                } finally { src.recycle() }
            }

            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                // Send button tapped while the box still had text
                val prev = lastCompose[pkg] ?: ""
                if (prev.isNotEmpty()) { log(pkg, prev); lastCompose[pkg] = "" }
            }
        }
    }

    private fun log(pkg: String, text: String) {
        if (text.length < 1 || text.length > 4000) return
        val chat = chatTitle[pkg] ?: "(chat)"
        if (db.isDuplicate("out", pkg, chat, text, 4000)) return
        db.insert("out", "", pkg, appLabel(pkg), chat, text, System.currentTimeMillis())
    }

    private fun updateChat(pkg: String) {
        val root = rootInActiveWindow ?: return
        try {
            titleIds[pkg]?.let { id ->
                val hits = root.findAccessibilityNodeInfosByViewId(id)
                if (hits != null && hits.isNotEmpty()) {
                    val t = hits[0].text?.toString()?.trim()
                    hits.forEach { it.recycle() }
                    if (!t.isNullOrEmpty()) { chatTitle[pkg] = t; return }
                }
            }
            // fallback: a short text near the top of the screen is usually the chat name
            val top = resources.displayMetrics.heightPixels * 0.14
            findTopTitle(root, top)?.let { chatTitle[pkg] = it }
        } finally { root.recycle() }
    }

    private fun findTopTitle(node: AccessibilityNodeInfo, maxY: Double): String? {
        val r = android.graphics.Rect(); node.getBoundsInScreen(r)
        val t = node.text?.toString()?.trim()
        if (!t.isNullOrEmpty() && t.length in 1..40 && r.top in 1..maxY.toInt() && node.className?.contains("TextView") == true) return t
        for (i in 0 until node.childCount) {
            val c = node.getChild(i) ?: continue
            val found = findTopTitle(c, maxY); c.recycle()
            if (found != null) return found
        }
        return null
    }

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) { pkg }
}
