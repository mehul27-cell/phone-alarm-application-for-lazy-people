package com.example.taskalarm

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.LinearLayout

val MINT = Color.parseColor("#E3F5F2")
val INK = Color.parseColor("#3F3F46")
val ORANGE = Color.parseColor("#F59E0B")

fun Context.dp(n: Int) = (n * resources.displayMetrics.density).toInt()

fun Context.card(color: Int) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(20).toFloat()
}

fun Context.wide() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }

fun Context.prettyButton(label: String, primary: Boolean, action: () -> Unit) = Button(this).apply {
    text = label
    textSize = 16f
    isAllCaps = false
    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    setTextColor(if (primary) Color.WHITE else INK)
    background = card(if (primary) ORANGE else Color.WHITE)
    stateListAnimator = null
    minHeight = dp(52)
    layoutParams = wide()
    setOnClickListener { action() }
}
