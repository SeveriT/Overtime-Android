package dev.anilbeesetti.nextplayer.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/**
 * Overtime: M3 Expressive connected button group, the replacement for segmented buttons. Use
 * [NextConnectedButton]s inside; the picked one turns round and a pressed one squeezes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NextConnectedButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        content = content,
    )
}

/** Button [index] of [count] in a [NextConnectedButtonRow]; the buttons share the width evenly. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RowScope.NextConnectedButton(
    selected: Boolean,
    onClick: () -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    label: @Composable () -> Unit,
) {
    ToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        enabled = enabled,
        shapes = when (index) {
            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
            count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        },
        modifier = modifier
            .weight(1f)
            .semantics { role = Role.RadioButton },
    ) {
        icon?.let {
            Box(
                Modifier.size(ToggleButtonDefaults.IconSize),
                contentAlignment = Alignment.Center,
            ) { it() }
            Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
        }
        label()
    }
}
