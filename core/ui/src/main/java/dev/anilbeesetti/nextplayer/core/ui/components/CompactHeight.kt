package dev.anilbeesetti.nextplayer.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Overtime: true when the window is short, as on a phone held sideways. Screens then use slimmer bars
 * and fold rows together so the content keeps most of the height. 480 dp is Material's compact-height
 * limit.
 */
@Composable
fun isCompactHeight(): Boolean = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP

private const val COMPACT_HEIGHT_DP = 480
