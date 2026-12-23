package com.example.taskalarm

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts

class AlarmActivity : ComponentActivity() {
    private lateinit var box: LinearLayout
    private var target = ""
    private var fails = 0
    private var showingPhoto = false

    private val camera = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { photo ->
        if (photo == null) return@registerForActivityResult
        val ok = try { Vision.matches(this, target, photo) } catch (e: Exception) { fails = 5; false }
        if (ok) stopAlarm()
        else if (++fails >= 5) math(hard = true) // backup so you are never stuck
        else toast("That doesn't look like your $target. Try again.")
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {}
        })
        box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(32), dp(32), dp(32))
            setBackgroundColor(MINT)
        }
        setContentView(box)
        target = state?.getString("target") ?: OBJECTS.keys.random()
        fails = state?.getInt("fails") ?: 0
        val photo = state?.getBoolean("photo") ?: ((0..1).random() == 0)
        if (photo && fails < 5) photoTask()
        else math(hard = fails >= 5)
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        if (target.isNotEmpty()) out.putString("target", target)
        out.putInt("fails", fails)
        out.putBoolean("photo", showingPhoto)
    }

    private fun title(s: String) = box.addView(TextView(this).apply {
        text = s; textSize = 32f; gravity = Gravity.CENTER; setTextColor(INK)
    })

    private fun button(s: String, action: () -> Unit) =
        box.addView(prettyButton(s, true, action))

    private fun photoTask() {
        showingPhoto = true
        box.removeAllViews()
        title("Show me your $target")
        button("Open camera") { camera.launch(null) }
    }

    private fun math(hard: Boolean) {
        showingPhoto = false
        box.removeAllViews()
        val a = (12..49).random()
        val b = (3..9).random()
        val c = if (hard) (100..999).random() else (10..50).random()
        title("$a × $b + $c = ?")
        val input = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER }
        box.addView(input)
        button("Submit") {
            if (input.text.toString().toIntOrNull() == a * b + c) stopAlarm()
            else { toast("Wrong, try this one"); math(hard) }
        }
        // Hidden after 5 failed photos, when the hard sum is the backup
        if (!hard) button("Show an object instead") { photoTask() }
    }

    private fun stopAlarm() {
        stopService(Intent(this, AlarmService::class.java))
        finish()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
