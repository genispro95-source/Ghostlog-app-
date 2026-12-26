package com.ghostlog.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var db: Db
    private lateinit var adapter: Adapter
    private var filter = "all"

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_main)
        db = Db(applicationContext)

        val rv = findViewById<RecyclerView>(R.id.list)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = Adapter(); rv.adapter = adapter

        findViewById<Button>(R.id.btnAccess).setOnClickListener {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        }
        findViewById<Button>(R.id.btnAcc).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<Button>(R.id.fAll).setOnClickListener { filter = "all"; paint(); refresh() }
        findViewById<Button>(R.id.fOut).setOnClickListener { filter = "out"; paint(); refresh() }
        findViewById<Button>(R.id.fIn).setOnClickListener { filter = "in"; paint(); refresh() }
        findViewById<ImageButton>(R.id.btnMenu).setOnClickListener { v -> menu(v) }
        paint()
    }

    override fun onResume() {
        super.onResume()
        findViewById<View>(R.id.accessCard).visibility = if (hasNotifAccess()) View.GONE else View.VISIBLE
        findViewById<View>(R.id.accCard).visibility = if (hasAccAccess()) View.GONE else View.VISIBLE
        refresh()
    }

    private fun paint() {
        val on = ContextCompat.getColor(this, R.color.accent)
        val off = ContextCompat.getColor(this, R.color.card2)
        for (t in listOf("all" to R.id.fAll, "out" to R.id.fOut, "in" to R.id.fIn))
            findViewById<Button>(t.second).backgroundTintList =
                android.content.res.ColorStateList.valueOf(if (filter == t.first) on else off)
    }

    private fun refresh() {
        adapter.items = db.recent(filter)
        adapter.notifyDataSetChanged()
        findViewById<TextView>(R.id.empty).visibility = if (adapter.items.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun hasNotifAccess(): Boolean =
        (Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: "").contains(packageName)

    private fun hasAccAccess(): Boolean =
        (Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: "").contains(packageName)

    private fun menu(anchor: View) {
        val pm = PopupMenu(this, anchor)
        pm.menu.add("Change PIN"); pm.menu.add("Clear log")
        pm.setOnMenuItemClickListener {
            when (it.title) {
                "Change PIN" -> changePin()
                "Clear log" -> AlertDialog.Builder(this).setMessage("Delete the whole log?")
                    .setPositiveButton("Delete") { _, _ -> db.clear(); refresh() }
                    .setNegativeButton("Cancel", null).show()
            }
            true
        }
        pm.show()
    }

    private fun changePin() {
        val input = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "New PIN (4-8 digits)"
        }
        AlertDialog.Builder(this).setTitle("Change PIN").setView(input)
            .setPositiveButton("Save") { _, _ ->
                val p = input.text.toString()
                if (p.length in 4..8) getSharedPreferences("cfg", Context.MODE_PRIVATE).edit().putString("pin", p).apply()
                else Toast.makeText(this, "Need 4-8 digits", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("Cancel", null).show()
    }

    inner class Adapter : RecyclerView.Adapter<Adapter.VH>() {
        var items: List<Entry> = emptyList()
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val app: TextView = v.findViewById(R.id.app)
            val chat: TextView = v.findViewById(R.id.chat)
            val time: TextView = v.findViewById(R.id.time)
            val content: TextView = v.findViewById(R.id.content)
            val badge: TextView = v.findViewById(R.id.badge)
        }
        override fun onCreateViewHolder(p: ViewGroup, t: Int) =
            VH(LayoutInflater.from(p.context).inflate(R.layout.row, p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, i: Int) {
            val e = items[i]
            val arrow = if (e.dir == "out") "↗ You" else "↘ " + e.app
            h.app.text = arrow
            h.app.setTextColor(ContextCompat.getColor(this@MainActivity,
                if (e.dir == "out") R.color.good else R.color.accent2))
            h.chat.text = (if (e.chat.isEmpty()) "(unknown chat)" else e.chat) +
                (if (e.dir == "out") "  ·  " + e.app else "")
            h.time.text = DateUtils.getRelativeTimeSpanString(e.postedAt)
            h.content.text = e.content
            h.badge.visibility = if (e.quick) View.VISIBLE else View.GONE
        }
    }
}
