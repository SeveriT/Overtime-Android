package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.feature.player.state.chapters
import dev.anilbeesetti.nextplayer.feature.player.utils.isApiVod
import kotlinx.coroutines.delay

/**
 * Overtime: "Up next" for Movies & series episodes, as in Overtime for Windows. In an episode's last
 * [UP_NEXT_LEAD_MS] (about when the end credits start; the streams carry no credit markers) a card names
 * the next episode in the queue (the rest of the season) with Play now and Cancel. With autoplay on it
 * counts down to the moment the next episode starts by itself. Cancel hides the card and stops the episode
 * at its end instead; seeking back out of the last part brings the card back.
 */
@Composable
fun BoxScope.UpNextOverlay(
    player: Player,
    autoplay: Boolean,
    controlsVisible: Boolean,
    enabled: Boolean,
) {
    var upNext by remember(player) { mutableStateOf<UpNext?>(null) }
    // The episode whose card was cancelled (its media id).
    var cancelledId by remember(player) { mutableStateOf<String?>(null) }
    LaunchedEffect(
        player,
        autoplay,
    ) {
        while (true) {
            val item = player.currentMediaItem
            val duration = player.duration
            val remaining = if (duration == C.TIME_UNSET || duration <= 0) {
                Long.MAX_VALUE
            } else {
                duration - player.currentPosition
            }
            val id = item?.mediaId
            // From the start of a "Credits" chapter when the file has one, else the last 45 seconds.
            val creditsMs = creditsStartMs(
                player,
                duration,
            )?.let { duration - it }
            val leadMs = creditsMs ?: UP_NEXT_LEAD_MS
            val rearm = remaining > leadMs + REARM_MS
            if (cancelledId != null && (id != cancelledId || rearm)) cancelledId = null
            val nextIndex = player.nextMediaItemIndex
            upNext = if (item?.isApiVod == true &&
                nextIndex != C.INDEX_UNSET &&
                // Too short for a fixed credits window to make sense.
                (creditsMs != null || duration >= UP_NEXT_LEAD_MS * 3) &&
                remaining in 1..leadMs
            ) {
                UpNext(
                    mediaId = id,
                    title = episodeLabel(player.getMediaItemAt(nextIndex).mediaMetadata.title),
                    seconds = ((remaining + 999) / 1_000).toInt(),
                )
            } else {
                null
            }
            // Cancelled: stop at the end instead of going on to the next episode.
            if (cancelledId != null && cancelledId == id && autoplay && player.isPlaying &&
                remaining <= STOP_BEFORE_END_MS
            ) {
                player.pause()
            }
            delay(if (remaining <= leadMs + REARM_MS) 250 else 1_000)
        }
    }

    val current = upNext
    // Kept for the exit animation once the card is gone.
    var shown by remember { mutableStateOf<UpNext?>(null) }
    if (current != null) shown = current
    val bottom by animateDpAsState(
        targetValue = if (controlsVisible) CONTROLS_CLEARANCE else 16.dp,
        label = "upNextBottom",
    )
    AnimatedVisibility(
        visible = enabled && current != null && current.mediaId != cancelledId,
        enter = fadeIn() + slideInHorizontally { it / 4 },
        exit = fadeOut() + slideOutHorizontally { it / 4 },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(
                end = 16.dp,
                bottom = bottom,
            ),
    ) {
        val card = shown ?: return@AnimatedVisibility
        UpNextCard(
            upNext = card,
            autoplay = autoplay,
            onPlay = { player.seekToNextMediaItem() },
            onCancel = { cancelledId = card.mediaId },
        )
    }
}

@Composable
private fun UpNextCard(
    upNext: UpNext,
    autoplay: Boolean,
    onPlay: () -> Unit,
    onCancel: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        // Set explicitly: a translucent container doesn't map to a theme role.
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 8.dp,
        modifier = Modifier.widthIn(max = 340.dp),
    ) {
        Column(
            Modifier.padding(
                start = 16.dp,
                end = 8.dp,
                top = 12.dp,
                bottom = 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = if (autoplay) {
                    stringResource(
                        R.string.up_next_in,
                        upNext.seconds,
                    )
                } else {
                    stringResource(R.string.up_next)
                },
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = upNext.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
            Row(
                Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onPlay,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 16.dp,
                    ),
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.play_now))
                }
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}

private data class UpNext(val mediaId: String?, val title: String, val seconds: Int)

/**
 * Where the end credits start, from the file's chapters ("Credits", "End credits", "Outro"…), when it
 * has them in its second half. IPTV streams rarely do; then Up next goes by the time left.
 */
@OptIn(UnstableApi::class)
private fun creditsStartMs(player: Player, durationMs: Long): Long? {
    if (durationMs <= 0 || !player.isCommandAvailable(Player.COMMAND_GET_TRACKS)) return null
    return player.currentTracks.chapters(durationMs)
        // The first match: a later "Post-credits scene" chapter isn't where the credits start.
        .firstOrNull { chapter ->
            chapter.startTimeMs >= durationMs / 2 &&
                CREDITS_CHAPTER.containsMatchIn(chapter.title?.toString().orEmpty())
        }?.startTimeMs
}

private val CREDITS_CHAPTER = Regex(
    """credits|outro|ending|\bend\b|lopputekstit|\bED\b""",
    RegexOption.IGNORE_CASE,
)

/** "Series · S1 E5 · Name" (how episodes are queued) without the series name, which is the same. */
private fun episodeLabel(title: CharSequence?): String {
    val text = title?.toString().orEmpty()
    return EPISODE_PART.find(text)?.groupValues?.get(1) ?: text
}

private val EPISODE_PART = Regex(""" · (S\d+ E\d+.*)$""")

/** Without a credits chapter the card shows in the last 45 seconds, Overtime for Windows' default. */
private const val UP_NEXT_LEAD_MS = 45_000L

/** How far before that window a seek must land to show the card again after Cancel. */
private const val REARM_MS = 5_000L

/** After Cancel the episode is paused this close to its end, before the player moves on. */
private const val STOP_BEFORE_END_MS = 400L

/** Keeps the card above the bottom controls (seek bar and buttons) while they show. */
private val CONTROLS_CLEARANCE = 136.dp
