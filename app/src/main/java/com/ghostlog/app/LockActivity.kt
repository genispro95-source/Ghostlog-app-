package com.ghostlog.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** PIN gate. Default PIN is 0000; it can be changed inside the app. */
class LockActivity : AppCompatActivity() {

    private val entered = StringBuilder()
    private lateinit var dots: TextView
    private lateinit var msg: TextView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        // Hide contents from the app switcher / screenshots
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_lock)
        dots = findViewById(R.id.dots)
        msg = findViewById(R.id.lockMsg)

        val ids = intArrayOf(R.id.k0,R.id.k1,R.id.k2,R.id.k3,R.id.k4,R.id.k5,R.id.k6,R.id.k7,R.id.k8,R.id.k9)
        for (i in ids.indices) findViewById<Button>(ids[i]).setOnClickListener { press(i.toString()) }
        findViewById<Button>(R.id.kDel).setOnClickListener {
            if (entered.isNotEmpty()) entered.deleteCharAt(entered.length - 1); render()
        }
    }

    override fun onResume() { super.onResume(); entered.clear(); render() }

    private fun press(d: String) {
        if (entered.length >= 8) return
        entered.append(d); render()
        val pin = getSharedPreferences("cfg", Context.MODE_PRIVATE).getString("pin", "0000")!!
        if (entered.length >= pin.length) {
            if (entered.toString() == pin) {
                msg.text = ""
                startActivity(Intent(this, MainActivity::class.java)); overridePendingTransition(0,0); entered.clear(); render()
            } else {
                msg.text = getString(R.string.wrong_pin); entered.clear(); render()
            }
        }
    }

    private fun render() {
        dots.text = "•".repeat(entered.length).ifEmpty { "– – – –" }
    }
}
