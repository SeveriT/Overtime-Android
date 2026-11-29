package dev.anilbeesetti.nextplayer.feature.player.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import dev.anilbeesetti.nextplayer.core.common.Utils
import java.util.Date
import kotlinx.coroutines.delay

/**
 * Overtime: small always-on info on the video while the controls are hidden (they show the same and
 * more): playback position / length top left, battery and clock top right. Each part is a setting
 * (Settings > Player > On-screen info), all off by default.
 */
@Composable
fun BoxScope.PlayerStatusOverlay(
    player: Player,
    visible: Boolean,
    isLive: Boolean,
    showPlaybackTime: Boolean,
    showBattery: Boolean,
    showClock: Boolean,
) {
    if (!showPlaybackTime && !showBattery && !showClock) return
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(cutout)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            if (showPlaybackTime && !isLive) {
                PlaybackTime(player, Modifier.align(Alignment.TopStart))
            }
            Row(
                Modifier.align(Alignment.TopEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showBattery) Battery()
                if (showClock) Clock()
            }
        }
    }
}

private val shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), offset = Offset(0f, 1f), blurRadius = 4f)

@Composable
private fun OsdText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        // Small caption size, like a phone's status bar
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Normal,
            shadow = shadow,
            fontFeatureSettings = "tnum",
        ),
        color = Color.White,
        modifier = modifier,
    )
}

@Composable
private fun PlaybackTime(player: Player, modifier: Modifier) {
    var text by remember { mutableStateOf("") }
    LaunchedEffect(player) {
        while (true) {
            val duration = player.duration
            text = if (duration == C.TIME_UNSET || duration <= 0) {
                ""
            } else {
                "${Utils.formatDurationMillis(player.currentPosition.coerceAtLeast(0))} / ${Utils.formatDurationMillis(duration)}"
            }
            delay(500)
        }
    }
    if (text.isNotEmpty()) OsdText(text, modifier)
}

@Composable
private fun Battery() {
    val context = LocalContext.current
    var level by remember { mutableStateOf<Int?>(null) }
    var charging by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        fun read(intent: Intent?) {
            intent ?: return
            val raw = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (raw >= 0 && scale > 0) level = raw * 100 / scale
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = read(intent)
        }
        // Sticky broadcast: the current state comes back at once
        read(
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            ),
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    val percent = level ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (charging) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(1.dp))
        }
        OsdText("$percent%")
    }
}

@Composable
private fun Clock() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    LaunchedEffect(context) {
        // The phone's own 12/24-hour format
        val format = DateFormat.getTimeFormat(context)
        while (true) {
            val now = System.currentTimeMillis()
            text = format.format(Date(now))
            delay(60_000 - now % 60_000) // next whole minute
        }
    }
    OsdText(text)
}
