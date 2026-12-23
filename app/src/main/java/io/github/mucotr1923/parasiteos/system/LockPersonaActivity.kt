package io.github.mucotr1923.parasiteos.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mucotr1923.parasiteos.R

/**
 * The showWhenLocked persona row.
 *
 * This activity floats above the keyguard for a few seconds when the
 * screen wakes at night, in the morning or on low battery. It does NOT
 * replace, imitate or bypass the secure PIN/pattern/password/biometric
 * lock screen: the system lock screen stays exactly as Android draws it,
 * and this translucent row simply finishes as soon as the user unlocks
 * (USER_PRESENT) or after a short timeout.
 */
class LockPersonaActivity : ComponentActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var receiver: BroadcastReceiver? = null

    private val finishRunnable = Runnable { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        val line = intent?.getStringExtra(EXTRA_LINE)
            ?: getString(R.string.lock_fallback_line)

        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, receivedIntent: Intent) {
                if (receivedIntent.action == Intent.ACTION_USER_PRESENT) {
                    finish()
                }
            }
        }
        registerReceiver(receiver, IntentFilter(Intent.ACTION_USER_PRESENT))

        handler.postDelayed(finishRunnable, AUTO_FINISH_MS)

        setContent {
            MaterialTheme(colorScheme = LockColors) {
                LockPersonaRow(line = line)
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(finishRunnable)
        receiver?.let {
            try {
                unregisterReceiver(it)
            } catch (e: Exception) {
                // Already unregistered.
            }
        }
        receiver = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_LINE = "io.github.mucotr1923.parasiteos.EXTRA_LINE"
        private const val AUTO_FINISH_MS = 8000L
    }
}

private val LockColors = darkColorScheme(
    primary = Color(0xFFDFC18B),
    background = Color(0xFF0A0A0B),
    surface = Color(0xFF121214),
    onBackground = Color(0xFFF3EFE8),
    onSurface = Color(0xFFF3EFE8)
)

@Composable
private fun LockPersonaRow(line: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE60A0A0B)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .height(1.dp)
                    .background(Color(0xFFDFC18B))
            )
            Text(
                text = line,
                color = Color(0xFFF3EFE8),
                fontFamily = FontFamily.Serif,
                fontSize = 21.sp,
                lineHeight = 28.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "ParasiteOS",
                color = Color(0xFFDFC18B),
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
