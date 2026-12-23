package io.github.mucotr1923.parasiteos.system

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * The dismissible persona bubble shown through TYPE_APPLICATION_OVERLAY.
 *
 * Deliberately boring and safe: one small text view, no buttons except
 * "tap to dismiss", auto-dismiss after a few seconds, and a single
 * [hide] call (wired to the in-app stop switch) that removes it instantly.
 * It never covers a password field: it is not focusable and sits at the
 * bottom of the screen for a couple of seconds only.
 */
object OverlayBubbleController {

    private const val AUTO_DISMISS_MS = 6000L

    private val mainHandler = Handler(Looper.getMainLooper())
    private var attachedView: View? = null
    private var windowManager: WindowManager? = null

    private val dismissRunnable = Runnable { hide() }

    @Synchronized
    fun show(context: Context, line: String): Boolean {
        if (!Settings.canDrawOverlays(context)) return false

        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.WINDOW_SERVICE)
            as WindowManager

        hide()

        val density = appContext.resources.displayMetrics.density
        fun dp(value: Float): Int = (value * density).toInt()

        val background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16f).toFloat()
            setColor(Color.parseColor("#141415"))
            setStroke(dp(1f), Color.parseColor("#66dfc18b"))
        }

        val textView = TextView(appContext).apply {
            text = line
            textSize = 15f
            setTextColor(Color.parseColor("#f3efe8"))
            setPadding(dp(18f), dp(12f), dp(18f), dp(12f))
            elevation = dp(6f).toFloat()
            setOnClickListener { hide() }
        }
        textView.background = background

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(96f)
            width = (appContext.resources.displayMetrics.widthPixels * 0.86).toInt()
        }

        return try {
            manager.addView(textView, params)
            attachedView = textView
            windowManager = manager
            mainHandler.postDelayed(dismissRunnable, AUTO_DISMISS_MS)
            true
        } catch (e: Exception) {
            attachedView = null
            windowManager = null
            false
        }
    }

    @Synchronized
    fun hide() {
        mainHandler.removeCallbacks(dismissRunnable)
        val view = attachedView
        if (view != null) {
            try {
                windowManager?.removeView(view)
            } catch (e: Exception) {
                // Already removed by the system; nothing to clean up.
            }
        }
        attachedView = null
        windowManager = null
    }

    @Synchronized
    fun isShowing(): Boolean = attachedView != null
}
