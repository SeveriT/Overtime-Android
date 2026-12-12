package dev.anilbeesetti.nextplayer.feature.player.state

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.ProgressStateWithTickInterval

/**
 * Overtime: the position and length the seek bar shows. For a rewindable live channel the bar's length
 * (the recorded span) grows all the time, but the player screen only learns the new length every few
 * seconds, so the bar used to lurch each time it arrived. Here the length keeps growing at real-time
 * speed between those updates, and while watching live the knob stays on the growing end. Anything else
 * (videos, movies) shows the player's values unchanged.
 */
@Stable
internal interface BarProgress {
    val positionMs: Long
    val durationMs: Long
}

@Stable
private class SmoothBarProgress : BarProgress {
    override var positionMs by mutableLongStateOf(0L)
    override var durationMs by mutableLongStateOf(C.TIME_UNSET)
}

@UnstableApi
private class PlayerBarProgress(private val progressState: ProgressStateWithTickInterval) : BarProgress {
    override val positionMs: Long get() = progressState.currentPositionMs
    override val durationMs: Long get() = progressState.durationMs
}

@UnstableApi
@Composable
internal fun rememberBarProgress(player: Player?, progressState: ProgressStateWithTickInterval): BarProgress {
    val isRewindableLive = player != null && player.isCurrentMediaItemDynamic && player.isCurrentMediaItemSeekable
    if (!isRewindableLive) return remember(progressState) { PlayerBarProgress(progressState) }
    val bar = remember(player, progressState) { SmoothBarProgress() }
    LaunchedEffect(bar, progressState) {
        var lastReported = Long.MIN_VALUE
        var reportedAt = 0L
        var shown = C.TIME_UNSET
        var lastFrame = SystemClock.elapsedRealtime()
        while (true) {
            withFrameMillis { }
            val reported = progressState.durationMs
            val position = progressState.currentPositionMs
            val now = SystemClock.elapsedRealtime()
            val frameMs = now - lastFrame
            lastFrame = now
            if (reported != lastReported) {
                lastReported = reported
                reportedAt = now
            }
            if (reported == C.TIME_UNSET || reported <= 0) {
                shown = reported
                bar.positionMs = position
                bar.durationMs = reported
                continue
            }
            // Where the live edge should be now: it moves on in real time between the player's updates.
            val target = reported + (now - reportedAt).coerceIn(0L, MAX_EXTRAPOLATION_MS)
            shown = when {
                // First value, or the bar really got shorter (the oldest recording was dropped): take it.
                shown <= 0 || target < shown - SNAP_BACK_MS -> target
                // Never step backwards for small corrections; catch up gently (at most 2x real time).
                target > shown -> minOf(target, shown + frameMs * 2)
                else -> shown
            }
            val atLive = reported - position <= AT_LIVE_MS
            bar.durationMs = shown
            bar.positionMs = if (atLive) shown else position.coerceAtMost(shown)
        }
    }
    return bar
}

/** Longer than the media session's position updates (3 s), so the length never stalls between them. */
private const val MAX_EXTRAPOLATION_MS = 4_000L

/** A drop bigger than this in the bar's length is real (oldest recording dropped), not jitter. */
private const val SNAP_BACK_MS = 3_000L

/** Within this of the end counts as watching live (matches the LIVE button). */
private const val AT_LIVE_MS = 1_000L
