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
import kotlin.math.abs

/**
 * Overtime: the position and length the seek bar shows.
 *
 * The player screen only hears the real values every half second and guesses in between, and a rewindable
 * live channel's length (the recorded span) arrives in steps as the stream comes in. Shown as they are,
 * each correction nudged the knob. On a long film or a long recording that is under a pixel, but on a
 * clip of a few seconds, or a channel opened a moment ago, the knob visibly jumped back and forth.
 *
 * So the bar runs on its own clock: the position moves at playback speed, a live channel's length grows at
 * real time, and both are steered gently towards what the player reports — never by more than a quarter of
 * real-time speed, so the knob doesn't slide backwards while playing. Seeks, loop restarts, channel switches
 * and pauses still show at once. While watching live the knob stays on the growing end.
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

/** A value that runs on at a given rate and is steered softly towards a target, or snaps on a real jump. */
private class Follower(private val snapMs: Double) {
    private var value = Double.NaN

    fun reset() {
        value = Double.NaN
    }

    fun follow(target: Long, frameMs: Long, rate: Double): Long {
        val error = if (value.isNaN()) {
            Double.POSITIVE_INFINITY
        } else {
            target -
                (value + frameMs * rate)
        }
        value = if (abs(error) > snapMs) {
            target.toDouble()
        } else {
            val maxCorrection = frameMs * MAX_CORRECTION
            value + frameMs * rate +
                (error * frameMs / CORRECTION_TIME_MS).coerceIn(
                    -maxCorrection,
                    maxCorrection,
                )
        }
        return value.toLong()
    }

    fun set(target: Long): Long {
        value = target.toDouble()
        return target
    }
}

@UnstableApi
@Composable
internal fun rememberBarProgress(
    player: Player?,
    progressState: ProgressStateWithTickInterval,
): BarProgress {
    if (player == null) return remember(progressState) { PlainBarProgress(progressState) }
    val bar = remember(
        player,
        progressState,
    ) { SmoothBarProgress() }
    LaunchedEffect(
        bar,
        progressState,
    ) {
        val position = Follower(snapMs = POSITION_SNAP_MS)
        val length = Follower(snapMs = LENGTH_SNAP_MS)
        var lastReportedLength = Long.MIN_VALUE
        var lengthReportedAt = 0L
        var lastFrame = SystemClock.elapsedRealtime()
        while (true) {
            withFrameMillis {}
            val now = SystemClock.elapsedRealtime()
            val frameMs = (now - lastFrame).coerceIn(
                0L,
                MAX_FRAME_MS,
            )
            lastFrame = now
            val reportedPosition = progressState.currentPositionMs
            val reportedLength = progressState.durationMs
            val playing = player.isPlaying
            val speed = player.playbackParameters.speed.toDouble()

            if (reportedLength == C.TIME_UNSET || reportedLength <= 0) {
                length.reset()
                bar.durationMs = reportedLength
                bar.positionMs =
                    if (playing) {
                        position.follow(
                            reportedPosition,
                            frameMs,
                            speed,
                        )
                    } else {
                        position.set(reportedPosition)
                    }
                continue
            }

            val isRewindableLive =
                player.isCurrentMediaItemDynamic && player.isCurrentMediaItemSeekable
            val shownLength = if (isRewindableLive) {
                if (reportedLength != lastReportedLength) {
                    lastReportedLength = reportedLength
                    lengthReportedAt = now
                }
                // Where the live edge should be now: it moves on in real time between the player's updates.
                val target =
                    reportedLength + (now - lengthReportedAt).coerceIn(
                        0L,
                        MAX_EXTRAPOLATION_MS,
                    )
                // If the length stops arriving (stream stalled), stop growing it rather than run away.
                val growing = now - lengthReportedAt < MAX_EXTRAPOLATION_MS
                length.follow(
                    target,
                    frameMs,
                    rate = if (growing) 1.0 else 0.0,
                )
            } else {
                lastReportedLength = Long.MIN_VALUE
                length.set(reportedLength)
            }

            val atLive = isRewindableLive && reportedLength - reportedPosition <= AT_LIVE_MS
            val shownPosition = when {
                atLive -> position.set(shownLength)

                playing -> position.follow(
                    reportedPosition,
                    frameMs,
                    speed,
                )

                else -> position.set(reportedPosition)
            }
            bar.durationMs = shownLength
            bar.positionMs = shownPosition.coerceIn(
                0L,
                shownLength,
            )
        }
    }
    return bar
}

@UnstableApi
private class PlainBarProgress(private val progressState: ProgressStateWithTickInterval) :
    BarProgress {
    override val positionMs: Long get() = progressState.currentPositionMs
    override val durationMs: Long get() = progressState.durationMs
}

/** A position difference bigger than this is a real jump (seek, loop back to the start, new video). */
private const val POSITION_SNAP_MS = 1_500.0

/** A length difference bigger than this is real (new channel, oldest recording dropped), not stepping. */
private const val LENGTH_SNAP_MS = 3_000.0

/** Differences are steered out over roughly this long... */
private const val CORRECTION_TIME_MS = 1_500.0

/** ...but never faster than this share of real time, so the knob keeps a steady pace. */
private const val MAX_CORRECTION = 0.25

/** A longer gap between frames (app paused, screen off) doesn't count as playback time. */
private const val MAX_FRAME_MS = 100L

/** Longer than the gaps between the length's steps (stream segments), so it never stalls between them. */
private const val MAX_EXTRAPOLATION_MS = 10_000L

/** Within this of the end counts as watching live (matches the LIVE button). */
private const val AT_LIVE_MS = 1_000L
