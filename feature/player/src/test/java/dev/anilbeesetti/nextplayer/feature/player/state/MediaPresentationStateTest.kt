package dev.anilbeesetti.nextplayer.feature.player.state

import android.os.Bundle
import androidx.media3.common.FlagSet
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.Mockito
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MediaPresentationStateTest {
    @Test
    fun hidesSeekBufferingAndShowsBufferingAfterPlaybackResumes() = runTest {
        val player = Mockito.mock(Player::class.java)
        val listenerCaptor = ArgumentCaptor.forClass(Player.Listener::class.java)
        Mockito.`when`(player.playbackState).thenReturn(Player.STATE_BUFFERING)
        val state = MediaPresentationState(player)
        val observation = backgroundScope.launch { state.observe() }
        runCurrent()
        Mockito.verify(player).addListener(listenerCaptor.capture())
        val listener = listenerCaptor.value

        fun dispatch(playbackState: Int, vararg events: Int) {
            Mockito.`when`(player.playbackState).thenReturn(playbackState)
            listener.onEvents(
                player,
                Player.Events(FlagSet.Builder().addAll(*events).build()),
            )
        }

        assertTrue(state.showBufferingIndicator)
        dispatch(
            Player.STATE_READY,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
        )
        val position = Mockito.mock(Player.PositionInfo::class.java)
        listener.onPositionDiscontinuity(
            position,
            position,
            Player.DISCONTINUITY_REASON_SEEK,
        )
        dispatch(
            Player.STATE_BUFFERING,
            Player.EVENT_POSITION_DISCONTINUITY,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
        )
        assertFalse(state.showBufferingIndicator)

        dispatch(
            Player.STATE_READY,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
        )
        dispatch(
            Player.STATE_BUFFERING,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
        )
        assertTrue(state.showBufferingIndicator)

        listener.onPositionDiscontinuity(
            position,
            position,
            Player.DISCONTINUITY_REASON_SEEK,
        )
        dispatch(
            Player.STATE_BUFFERING,
            Player.EVENT_POSITION_DISCONTINUITY,
        )
        assertFalse(state.showBufferingIndicator)
        dispatch(
            Player.STATE_BUFFERING,
            Player.EVENT_MEDIA_ITEM_TRANSITION,
        )
        assertTrue(state.showBufferingIndicator)

        observation.cancelAndJoin()
        Mockito.verify(player).removeListener(listener)
    }

    @Test
    fun liveChannelSwitchSpinsUntilPlayingAndTimelineUpdatesDoNotRestartIt() = runTest {
        val player = Mockito.mock(Player::class.java)
        val listenerCaptor = ArgumentCaptor.forClass(Player.Listener::class.java)
        fun live(url: String) = MediaItem.Builder()
            .setMediaId(url)
            .setRequestMetadata(
                MediaItem.RequestMetadata.Builder()
                    .setExtras(
                        Bundle().apply {
                            putBoolean(
                                API_LIVE_KEY,
                                true,
                            )
                        },
                    )
                    .build(),
            )
            .build()
        var playing = false
        Mockito.`when`(player.currentMediaItem).thenReturn(live("http://a/1.ts"))
        Mockito.`when`(player.playbackState).thenReturn(Player.STATE_BUFFERING)
        Mockito.`when`(player.isPlaying).thenAnswer { playing }
        val state = MediaPresentationState(player)
        val observation = backgroundScope.launch { state.observe() }
        runCurrent()
        Mockito.verify(player).addListener(listenerCaptor.capture())
        val listener = listenerCaptor.value

        fun dispatch(playbackState: Int, vararg events: Int) {
            Mockito.`when`(player.playbackState).thenReturn(playbackState)
            listener.onEvents(
                player,
                Player.Events(FlagSet.Builder().addAll(*events).build()),
            )
        }

        // Opening a channel: spins until it plays.
        assertTrue(state.showBufferingIndicator)
        playing = true
        dispatch(
            Player.STATE_READY,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
        )
        advanceTimeBy(500)
        runCurrent()
        assertFalse(state.showBufferingIndicator)

        // Live rewind's timeline updates report the same channel again: no spinner.
        dispatch(
            Player.STATE_READY,
            Player.EVENT_MEDIA_ITEM_TRANSITION,
        )
        advanceTimeBy(500)
        runCurrent()
        assertFalse(state.showBufferingIndicator)

        // Another channel, the old state still saying "playing": spins through the stall until it plays.
        Mockito.`when`(player.currentMediaItem).thenReturn(live("http://a/2.ts"))
        dispatch(
            Player.STATE_READY,
            Player.EVENT_MEDIA_ITEM_TRANSITION,
        )
        assertTrue(state.showBufferingIndicator)
        playing = false
        dispatch(
            Player.STATE_BUFFERING,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
        )
        advanceTimeBy(500)
        runCurrent()
        assertTrue(state.showBufferingIndicator)
        playing = true
        dispatch(
            Player.STATE_READY,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
        )
        advanceTimeBy(500)
        runCurrent()
        assertFalse(state.showBufferingIndicator)

        observation.cancelAndJoin()
    }
}

private const val API_LIVE_KEY = "dev.anilbeesetti.nextplayer.api.LIVE"
