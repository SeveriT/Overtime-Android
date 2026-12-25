package dev.anilbeesetti.nextplayer.feature.player

import android.graphics.Rect
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.DeviceInfo
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import dev.anilbeesetti.nextplayer.core.model.VideoContentScale
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.feature.player.extensions.toContentScale
import dev.anilbeesetti.nextplayer.feature.player.state.CuesState
import dev.anilbeesetti.nextplayer.feature.player.state.PictureInPictureState
import dev.anilbeesetti.nextplayer.feature.player.state.SubtitlePositionState
import dev.anilbeesetti.nextplayer.feature.player.state.VideoZoomAndContentScaleState
import dev.anilbeesetti.nextplayer.feature.player.state.rememberDeviceInfo
import dev.anilbeesetti.nextplayer.feature.player.ui.ShutterView
import dev.anilbeesetti.nextplayer.feature.player.ui.SubtitleConfiguration
import dev.anilbeesetti.nextplayer.feature.player.ui.SubtitleView

@OptIn(UnstableApi::class)
@Composable
fun PlayerContentFrame(
    modifier: Modifier = Modifier,
    player: Player,
    pictureInPictureState: PictureInPictureState,
    videoZoomAndContentScaleState: VideoZoomAndContentScaleState,
    subtitleConfiguration: SubtitleConfiguration,
    cuesState: CuesState,
    subtitlePositionState: SubtitlePositionState,
    videoVisible: Boolean = true,
    displayAspectRatio: Float? = null,
) {
    val presentationState = rememberPresentationState(player = player)
    // Overtime: picture-in-picture always shows the whole video. The full-screen zoom, pan and
    // Crop / 100 % scale would leave the small window very zoomed in.
    val inPip = pictureInPictureState.isInPictureInPictureMode
    val contentScale = if (inPip) {
        VideoContentScale.BEST_FIT
    } else {
        videoZoomAndContentScaleState.videoContentScale
    }
    val deviceInfo = rememberDeviceInfo(player)
    val videoModifier = Modifier
        .resizeWithContentScale(
            contentScale = contentScale.toContentScale(),
            sourceSizeDp = presentationState.videoSizeDp?.let { size ->
                size.copy(
                    width = with(LocalDensity.current) {
                        (
                            displayAspectRatio?.let {
                                size.height * it
                            } ?: size.width
                            ).toDp().value
                    },
                    height = with(LocalDensity.current) { size.height.toDp().value },
                )
            },
        )
        .graphicsLayer {
            scaleX = if (inPip) 1f else videoZoomAndContentScaleState.zoom
            scaleY = if (inPip) 1f else videoZoomAndContentScaleState.zoom
            translationX = if (inPip) 0f else videoZoomAndContentScaleState.offset.x
            translationY = if (inPip) 0f else videoZoomAndContentScaleState.offset.y
        }

    // Overtime: the PiP window's shape and its entry animation come from the video itself, fitted
    // into the player's frame, not from the (zoomed, cropped or mid-rotation) surface bounds.
    val videoAspectRatio = presentationState.videoSizeDp?.let { size ->
        val width = displayAspectRatio?.let { size.height * it } ?: size.width
        if (size.height > 0f && width > 0f) width / size.height else null
    }
    var frameBounds by remember { mutableStateOf<ComposeRect?>(null) }
    LaunchedEffect(
        frameBounds,
        videoAspectRatio,
    ) {
        val bounds = frameBounds ?: return@LaunchedEffect
        pictureInPictureState.setVideoViewRect(bounds.fitted(videoAspectRatio))
    }

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { frameBounds = it.boundsInWindow() },
    ) {
        if (deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE) {
            Icon(
                Icons.Outlined.CastConnected,
                contentDescription = stringResource(R.string.cast_to_device),
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center).size(72.dp),
            )
        } else if (videoVisible) {
            key(deviceInfo) {
                PlayerSurface(
                    player = player,
                    modifier = videoModifier,
                    surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                )
            }
        }

        AnimatedVisibility(
            visible =
                subtitleConfiguration.controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
            )
        }
        if (deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_LOCAL) {
            SubtitleView(
                bitmapModifier = videoModifier,
                cuesState = cuesState,
                positionState = subtitlePositionState,
                isInPictureInPictureMode = inPip,
                configuration = subtitleConfiguration,
            )
        }

        if (deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_LOCAL &&
            videoVisible && presentationState.coverSurface
        ) {
            ShutterView()
        }
    }
}

/** The centred rect of [aspectRatio] (width / height) that fits inside these bounds. */
private fun ComposeRect.fitted(aspectRatio: Float?): Rect {
    var w = width
    var h = height
    if (aspectRatio != null && w > 0f && h > 0f) {
        if (w / h > aspectRatio) w = h * aspectRatio else h = w / aspectRatio
    }
    val left = center.x - w / 2
    val top = center.y - h / 2
    return Rect(
        left.toInt(),
        top.toInt(),
        (left + w).toInt(),
        (top + h).toInt(),
    )
}
