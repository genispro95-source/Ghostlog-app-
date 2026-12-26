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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var db: Db
    private lateinit var adapter: Adapter
    private var deletedOnly = false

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
        findViewById<ToggleButton>(R.id.toggleDeleted).setOnCheckedChangeListener { _, b -> deletedOnly = b; refresh() }
        findViewById<ImageButton>(R.id.btnMenu).setOnClickListener { v -> menu(v) }
    }

    override fun onResume() {
        super.onResume()
        findViewById<View>(R.id.accessCard).visibility = if (hasAccess()) View.GONE else View.VISIBLE
        refresh()
    }

    private fun refresh() {
        adapter.items = db.recent(500, deletedOnly)
        adapter.notifyDataSetChanged()
        findViewById<TextView>(R.id.empty).visibility =
            if (adapter.items.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun hasAccess(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: ""
        return flat.contains(packageName)
    }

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
            h.app.text = e.app
            h.chat.text = if (e.chat.isEmpty()) "(unknown chat)" else e.chat
            h.time.text = DateUtils.getRelativeTimeSpanString(e.postedAt)
            h.content.text = e.content
            h.badge.visibility = if (e.quick) View.VISIBLE else View.GONE
        }
    }
}
