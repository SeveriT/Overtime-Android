package dev.anilbeesetti.nextplayer.feature.player.state

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dev.anilbeesetti.nextplayer.feature.player.utils.isApiLive
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@UnstableApi
@Composable
fun rememberMediaPresentationState(player: Player?): MediaPresentationState {
    val mediaPresentationState = remember(player) { MediaPresentationState(player = player) }
    LaunchedEffect(key1 = player) { mediaPresentationState.observe() }
    return mediaPresentationState
}

@Stable
class MediaPresentationState(private val player: Player?) {
    var showBufferingIndicator: Boolean by mutableStateOf(value = false)
        private set

    suspend fun observe() = coroutineScope {
        val player = player ?: return@coroutineScope
        var isSeeking = false
        // Overtime: from the moment a live channel starts (opened or switched to) until its picture
        // plays, the loading indicator shows even when the player doesn't report buffering (a switch
        // counts as a seek, and the old channel's last state can linger for a moment).
        var switching = false
        var switchJob: Job? = null
        var lastItemKey: String? = null

        fun update() {
            val isBuffering = player.playbackState == Player.STATE_BUFFERING
            showBufferingIndicator = (isBuffering && !isSeeking) || switching
        }

        fun endSwitch() {
            switchJob?.cancel()
            switching = false
            update()
        }

        fun onItemMaybeChanged() {
            val item = player.currentMediaItem ?: return
            val key = item.itemKey()
            // Live rewind updates the channel's timeline every few seconds; only another channel counts.
            if (key == lastItemKey) return
            // Coming back to a channel that already plays (the screen restarted) isn't a switch.
            val firstLook = lastItemKey == null
            lastItemKey = key
            switchJob?.cancel()
            switching = item.isApiLive && !(firstLook && player.isPlaying)
            if (!switching) return
            val startedAt = SystemClock.elapsedRealtime()
            var sawStall = !player.isPlaying
            switchJob = launch {
                while (true) {
                    delay(SWITCH_CHECK_MS)
                    val playing = player.isPlaying && player.playbackState == Player.STATE_READY
                    if (!playing) sawStall = true
                    val elapsed = SystemClock.elapsedRealtime() - startedAt
                    // Playing (after the switch's stall, or long enough that it isn't the old channel's
                    // state), stopped by an error, or taking far too long: done.
                    if ((playing && (sawStall || elapsed >= SWITCH_SETTLE_MS)) ||
                        player.playerError != null || elapsed >= SWITCH_TIMEOUT_MS
                    ) {
                        break
                    }
                }
                switching = false
                update()
            }
        }

        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) isSeeking = true
            }

            override fun onRenderedFirstFrame() {
                if (switching) endSwitch()
            }

            override fun onEvents(player: Player, events: Player.Events) {
                val isBuffering = player.playbackState == Player.STATE_BUFFERING
                if (!isBuffering || events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                    isSeeking = false
                }
                if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) onItemMaybeChanged()
                update()
            }
        }
        onItemMaybeChanged()
        update()
        player.addListener(listener)
        try {
            awaitCancellation()
        } finally {
            player.removeListener(listener)
        }
    }
}

/** Overtime: how often to check whether a switched-to channel plays yet. */
private const val SWITCH_CHECK_MS = 200L

/** Overtime: playing this long after a switch is the new channel, even without a visible stall. */
private const val SWITCH_SETTLE_MS = 1_500L

/** Overtime: never spin longer than this after a channel switch, whatever the player reports. */
private const val SWITCH_TIMEOUT_MS = 20_000L
