package com.example.taskalarm

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private lateinit var list: LinearLayout

    private val pickSound = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs(this).edit().putString("sound", uri.toString()).apply()
            toast("Sound changed")
        }
    }
    private val notify = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(48), dp(24), dp(24))
        }
        fun button(text: String, action: () -> Unit) =
            box.addView(prettyButton(text, text == "+ Add alarm", action))
        box.addView(ImageView(this).apply { setImageResource(R.drawable.logo) }, dp(120), dp(120))
        box.addView(TextView(this).apply { text = "Alarm for Lazy Ppl"; textSize = 26f; setTextColor(INK) })

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(list, wide())
        button("+ Add alarm") {
            TimePickerDialog(this, { _, h, m ->
                Scheduler.put(this, h * 60 + m, true)
                refresh()
            }, 7, 0, false).show()
        }
        button("Change sound") { pickSound.launch(arrayOf("audio/*")) }
        setContentView(ScrollView(this).apply { setBackgroundColor(MINT); isFillViewport = true; addView(box) })
        if (Build.VERSION.SDK_INT >= 33) notify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        refresh()
    }

    private fun refresh() {
        list.removeAllViews()
        Scheduler.all(this).forEach { t ->
            val row = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                background = card(android.graphics.Color.WHITE)
                setPadding(dp(20), dp(10), dp(12), dp(10))
            }
            val h = t / 60
            val label = "%d:%02d %s".format((h + 11) % 12 + 1, t % 60, if (h < 12) "AM" else "PM")
            row.addView(TextView(this).apply { text = label; textSize = 28f; setTextColor(INK) },
                LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Switch(this).apply {
                isChecked = Scheduler.isOn(context, t)
                setOnCheckedChangeListener { _, on -> Scheduler.put(context, t, on) }
            })
            row.addView(TextView(this).apply {
                text = "✕"; textSize = 20f; setTextColor(INK)
                contentDescription = "Delete alarm"
                setPadding(dp(16), dp(8), dp(8), dp(8))
                setOnClickListener { Scheduler.delete(context, t); refresh() }
            })
            list.addView(row, wide())
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
