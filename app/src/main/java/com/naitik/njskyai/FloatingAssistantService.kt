package com.naitik.njskyai

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.drawable.GradientDrawable
import kotlin.math.abs

class FloatingAssistantService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubble: View? = null
    private var panel: View? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private lateinit var panelParams: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun overlayParams(width: Int, height: Int) = WindowManager.LayoutParams(
        width, height, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START; x = 22; y = 180 }

    private fun rounded(color: Int, radius: Float): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun showBubble() {
        if (bubble != null) return
        val view = TextView(this).apply {
            text = "✦"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(113, 94, 224), 100f)
            elevation = 14f
            contentDescription = "Open NJ Sky floating assistant"
        }
        bubbleParams = overlayParams(dp(58), dp(58)).apply {
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = bubbleParams.x; startY = bubbleParams.y; moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (abs(dx) > dp(5) || abs(dy) > dp(5)) moved = true
                    bubbleParams.x = (startX + dx).coerceAtLeast(0)
                    bubbleParams.y = (startY + dy).coerceAtLeast(0)
                    windowManager.updateViewLayout(view, bubbleParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) showPanel()
                    true
                }
                else -> true
            }
        }
        bubble = view
        windowManager.addView(view, bubbleParams)
    }

    private fun showPanel() {
        if (panel != null) {
            panel?.visibility = View.VISIBLE
            bubble?.visibility = View.GONE
            return
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(Color.rgb(20, 25, 42), dp(22).toFloat())
            elevation = 18f
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(this).apply {
            text = "NJ SKY AI"
            textSize = 16f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        val close = Button(this).apply { text = "×"; setOnClickListener { stopSelf() } }
        val minimize = Button(this).apply { text = "—"; setOnClickListener { panel?.visibility = View.GONE; bubble?.visibility = View.VISIBLE } }
        header.addView(title, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(minimize, LinearLayout.LayoutParams(dp(48), dp(42)))
        header.addView(close, LinearLayout.LayoutParams(dp(48), dp(42)))
        val info = TextView(this).apply {
            text = "Floating assistant is ready. Enter a request to continue in the full AI workspace."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(12))
        }
        val prompt = EditText(this).apply {
            hint = "Ask NJ Sky…"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setSingleLine(false)
            minLines = 2
            background = rounded(Color.rgb(39, 46, 67), dp(14).toFloat())
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val open = Button(this).apply {
            text = "Open AI workspace"
            setOnClickListener {
                val launch = Intent(this@FloatingAssistantService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra("nj_sky_prompt", prompt.text.toString())
                startActivity(launch)
            }
        }
        card.addView(header)
        card.addView(info)
        card.addView(prompt, LinearLayout.LayoutParams(-1, dp(92)))
        card.addView(open, LinearLayout.LayoutParams(-1, dp(48)))
        panelParams = overlayParams(dp(310), dp(270)).apply {
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        panel = card
        bubble?.visibility = View.GONE
        windowManager.addView(card, panelParams)
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0
        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { downX = event.rawX; downY = event.rawY; startX = panelParams.x; startY = panelParams.y; true }
                MotionEvent.ACTION_MOVE -> {
                    panelParams.x = (startX + (event.rawX - downX).toInt()).coerceAtLeast(0)
                    panelParams.y = (startY + (event.rawY - downY).toInt()).coerceAtLeast(0)
                    windowManager.updateViewLayout(card, panelParams); true
                }
                else -> true
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        panel?.let { runCatching { windowManager.removeView(it) } }
        bubble?.let { runCatching { windowManager.removeView(it) } }
        panel = null; bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
