package dev.anilbeesetti.nextplayer.feature.player.streaminfo

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.feature.player.ui.OverlayView
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val REFRESH_MS = 1_000L
private const val COPIED_MS = 2_000L

/**
 * Overtime: stream details (as in Overtime for Windows), in the same side sheet as Favourites:
 * resolution and frame rate as the headline, then codec, bitrate, dropped frames, audio and how the
 * stream is delivered. Refreshes every second while open.
 */
@Composable
fun BoxScope.StreamInfoView(modifier: Modifier = Modifier, show: Boolean) {
    OverlayView(
        modifier = modifier,
        show = show,
        title = stringResource(R.string.stream_info),
    ) {
        if (!show) return@OverlayView
        var stats by remember { mutableStateOf<StreamStats?>(null) }
        var measuredFps by remember { mutableStateOf<Double?>(null) }
        LaunchedEffect(Unit) {
            var lastFrames: Int? = null
            var lastAt = 0L
            while (true) {
                val s = StreamInfo.snapshot()
                val now = System.nanoTime()
                val frames = s?.renderedFrames
                // Frames actually drawn per second (the declared rate can differ from what's shown)
                measuredFps = if (frames != null && lastFrames != null && frames >= lastFrames && now > lastAt) {
                    (frames - lastFrames) * 1e9 / (now - lastAt)
                } else {
                    null
                }
                lastFrames = frames
                lastAt = now
                stats = s
                delay(REFRESH_MS)
            }
        }

        val s = stats
        Column(
            modifier = Modifier
                .verticalScroll(state = rememberScrollState())
                .padding(top = 8.dp, bottom = 24.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Headline: what's mainly wanted — resolution and frame rate
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column {
                    Text(resolutionText(s), style = headline())
                    Label(stringResource(R.string.stream_info_resolution))
                }
                Column {
                    Text(
                        fpsText(measuredFps, s),
                        style = headline(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Label(stringResource(R.string.stream_info_frame_rate))
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))
            InfoRow(stringResource(R.string.stream_info_video), s?.videoCodec)
            InfoRow(stringResource(R.string.stream_info_declared_fps), s?.frameRate?.let { formatFps(it.toDouble()) })
            InfoRow(stringResource(R.string.stream_info_bitrate), s?.bitrateKbps?.let(::formatBitrate))
            InfoRow(
                stringResource(R.string.stream_info_dropped),
                s?.droppedFrames?.let { dropped ->
                    s.renderedFrames?.let { stringResource(R.string.stream_info_dropped_of, dropped, it) } ?: "$dropped"
                },
            )
            InfoRow(stringResource(R.string.stream_info_audio), audioText(s))
            InfoRow(
                stringResource(R.string.stream_info_source),
                s?.source?.let { if (s.recorded) "$it · ${stringResource(R.string.stream_info_recorded)}" else it },
            )
            if (s?.bufferMs != null) {
                InfoRow(
                    stringResource(R.string.stream_info_rewind_buffer),
                    "${formatMinutes(s.bufferMs)} · ${formatBytes(s.bufferBytes ?: 0)}",
                )
            }
            s?.url?.let { CopyUrlButton(it) }
        }
    }
}

/** Copies the stream address (it can hold login details, so it isn't shown). Confirms for a moment. */
@Composable
private fun CopyUrlButton(url: String) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_MS)
            copied = false
        }
    }
    FilledTonalButton(
        onClick = {
            context.getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText("Stream URL", url))
            copied = true
        },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Icon(
            if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(if (copied) R.string.stream_info_copied else R.string.stream_info_copy_url))
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun InfoRow(label: String, value: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(112.dp),
        )
        Text(
            value ?: "—",
            style = MaterialTheme.typography.bodyMedium.tabular(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun headline(): TextStyle =
    MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold).tabular()

private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

private fun resolutionText(s: StreamStats?): String {
    val w = s?.width ?: return "—"
    val h = s.height ?: return "—"
    return "$w×$h"
}

/** Measured rate when available (what is really shown), else the declared one. */
private fun fpsText(measured: Double?, s: StreamStats?): String {
    val fps = measured?.takeIf { it > 0.5 } ?: s?.frameRate?.toDouble() ?: return "—"
    return "${formatFps(fps)} fps"
}

private fun formatFps(fps: Double): String {
    // Snap near-integer rates (49.9 measured → 50); keep real fractional rates like 29.97
    val rounded = fps.roundToInt()
    return if (abs(fps - rounded) < 0.15) "$rounded" else String.format(Locale.US, "%.2f", fps)
}

private fun formatBitrate(kbps: Int): String =
    if (kbps >= 1000) "${(kbps / 100) / 10.0} Mbit/s" else "$kbps kbit/s"

private fun audioText(s: StreamStats?): String? {
    val codec = s?.audioCodec ?: return null
    val channels = when (s.audioChannels) {
        null -> null
        1 -> "mono"
        2 -> "stereo"
        6 -> "5.1"
        8 -> "7.1"
        else -> "${s.audioChannels} ch"
    }
    val rate = s.audioSampleRate?.let { "${it / 1000.0} kHz".replace(".0 kHz", " kHz") }
    return listOfNotNull(codec, channels, rate).joinToString(" · ")
}

private fun formatMinutes(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "${(bytes / 100_000_000) / 10.0} GB"
    bytes >= 1_000_000 -> "${bytes / 1_000_000} MB"
    else -> "${bytes / 1_000} kB"
}
