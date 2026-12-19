package dev.anilbeesetti.nextplayer.settings.screens.appearance

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import dev.anilbeesetti.nextplayer.core.model.ColorTheme
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.designsystem.NextIcons
import dev.anilbeesetti.nextplayer.core.ui.theme.colorSchemeFor

/**
 * Settings > Appearance > Color theme: a swatch per theme, drawn with that theme's own colours in
 * the app's dark mode. The picked swatch morphs from a circle into an M3 Expressive cookie.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ColorThemePicker(
    selected: ColorTheme,
    dynamicColors: Boolean,
    onSelect: (ColorTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ListItemDefaults.segmentedColors().containerColor)
            .padding(vertical = 16.dp),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ColorTheme.entries) { theme ->
                ColorSwatch(
                    theme = theme,
                    picked = !dynamicColors && theme == selected,
                    onClick = { onSelect(theme) },
                )
            }
        }
        if (dynamicColors) {
            Text(
                stringResource(R.string.color_theme_dynamic_on),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColorSwatch(theme: ColorTheme, picked: Boolean, onClick: () -> Unit) {
    val scheme = remember(theme) { colorSchemeFor(theme) }
    val morph = remember {
        Morph(
            MaterialShapes.Circle,
            MaterialShapes.Cookie9Sided,
        )
    }
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val progress by animateFloatAsState(
        targetValue = if (picked) 1f else 0f,
        animationSpec = spatial,
        label = "swatchMorph",
    )
    val turn by animateFloatAsState(
        targetValue = if (picked) 40f else 0f,
        animationSpec = spatial,
        label = "swatchTurn",
    )
    val name = stringResource(theme.label())
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics {
                this.selected = picked
                contentDescription = name
            }
            .padding(
                horizontal = 8.dp,
                vertical = 4.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Primary on top, secondary and tertiary below, like Android's wallpaper colour picker.
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = turn }
                    .clip(
                        MorphShape(
                            morph,
                            progress,
                        ),
                    ),
            ) {
                drawRect(scheme.primary)
                drawRect(
                    scheme.secondary,
                    topLeft = Offset(
                        0f,
                        size.height / 2,
                    ),
                    size = Size(
                        size.width / 2,
                        size.height / 2,
                    ),
                )
                drawRect(
                    scheme.tertiary,
                    topLeft = Offset(
                        size.width / 2,
                        size.height / 2,
                    ),
                    size = Size(
                        size.width / 2,
                        size.height / 2,
                    ),
                )
            }
            if (picked) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        NextIcons.Check,
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
            color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** [morph] at [progress] (0 = start shape, 1 = end shape), scaled to the component's size. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    private val matrix = Matrix()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        matrix.reset()
        matrix.scale(
            size.width,
            size.height,
        )
        val path = morph.toPath(progress = progress)
        path.transform(matrix)
        return Outline.Generic(path)
    }
}

private fun ColorTheme.label(): Int = when (this) {
    ColorTheme.TEAL -> R.string.color_theme_teal
    ColorTheme.SKY -> R.string.color_theme_sky
    ColorTheme.VIOLET -> R.string.color_theme_violet
    ColorTheme.ROSE -> R.string.color_theme_rose
    ColorTheme.AMBER -> R.string.color_theme_amber
    ColorTheme.FOREST -> R.string.color_theme_forest
}
