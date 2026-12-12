package dev.anilbeesetti.nextplayer.feature.player.service

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import dev.anilbeesetti.nextplayer.feature.iptv.trakt.TraktRepository

/**
 * Overtime: tells Trakt what plays. Start when playback runs (also after a seek), a pause-stop when
 * the user pauses, and a stop when the item is left, skipped, finished or the player closes. Only
 * movies and episodes from Movies & series are sent; the repository ignores everything else.
 */
internal class TraktScrobbleListener(
    private val trakt: TraktRepository,
    private val player: () -> Player?,
) : Player.Listener {

    /** The item Trakt was last told is playing, so it gets exactly one stop. */
    private var activeId: String? = null

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        val player = player() ?: return
        val id = player.currentMediaItem?.mediaId ?: return
        if (isPlaying) {
            start(id, player.progress())
        } else if (!player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            // Paused by the user (not buffering, which also stops "playing").
            trakt.onPaused(id, player.progress())
            activeId = null
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState != Player.STATE_ENDED) return
        val id = activeId ?: return
        trakt.onStopped(id, 100f)
        activeId = null
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        val old = oldPosition.mediaItem
        val new = newPosition.mediaItem
        if (old != null && old.mediaId != new?.mediaId) {
            // Next/previous, autoplay to the next episode, or the queue cleared on close.
            if (activeId == old.mediaId) {
                trakt.onStopped(old.mediaId, progress(oldPosition.positionMs, old.durationMs()))
                activeId = null
            }
            return
        }
        if (reason == Player.DISCONTINUITY_REASON_SEEK && new != null) {
            val player = player() ?: return
            // Trakt estimates progress from the last start: tell it where playback is now.
            if (player.isPlaying) start(new.mediaId, player.progress())
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val player = player() ?: return
        if (mediaItem != null && player.isPlaying) start(mediaItem.mediaId, player.progress())
    }

    /** The player is closing: whatever was playing stops here. */
    fun release(player: Player) {
        val id = activeId ?: return
        if (player.currentMediaItem?.mediaId == id) trakt.onStopped(id, player.progress())
        activeId = null
    }

    private fun start(id: String, progress: Float) {
        activeId = id
        trakt.onPlaying(id, progress)
    }

    private fun Player.progress(): Float = progress(currentPosition, duration)

    private fun MediaItem.durationMs(): Long = mediaMetadata.durationMs ?: C.TIME_UNSET

    private fun progress(position: Long, duration: Long): Float {
        if (duration <= 0 || duration == C.TIME_UNSET) return 0f
        return (position.toFloat() / duration * 100f).coerceIn(0f, 100f)
    }
}
