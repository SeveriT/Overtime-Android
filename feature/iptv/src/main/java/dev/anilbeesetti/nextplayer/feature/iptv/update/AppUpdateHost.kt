package dev.anilbeesetti.nextplayer.feature.iptv.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.designsystem.NextIcons
import java.util.Locale

/**
 * Shows the in-app update flow ([AppUpdater.state]) as dialogs. Place once at the root of the app;
 * the daily background check and Settings > About > Check for updates both feed it.
 */
@Composable
fun AppUpdateHost() {
    val context = LocalContext.current
    val state by AppUpdater.state.collectAsState()

    when (val s = state) {
        UpdateState.Idle, UpdateState.Checking -> Unit

        is UpdateState.UpToDate -> UpdateDialog(
            title = stringResource(R.string.update_up_to_date_title),
            confirmLabel = stringResource(R.string.okay),
            onConfirm = AppUpdater::dismiss,
        ) { Text(stringResource(R.string.update_up_to_date, s.currentVersion)) }

        is UpdateState.Available -> UpdateDialog(
            title = stringResource(R.string.update_available_title),
            withIcon = true,
            confirmLabel = stringResource(R.string.update_update),
            onConfirm = { AppUpdater.downloadAndInstall(context, s.info) },
            laterSkip = { AppUpdater.skip(context, s.info.version) },
        ) {
            ReleaseText(stringResource(R.string.update_available_versions, s.info.version, s.currentVersion), s.info.notes)
        }

        is UpdateState.Downloading -> UpdateDialog(
            title = stringResource(R.string.update_downloading_title),
            confirmLabel = stringResource(R.string.cancel),
            onConfirm = AppUpdater::dismiss,
            dismissible = false, // stays open; Cancel stops it
        ) {
            Text(stringResource(R.string.update_downloading_version, s.info.version))
            LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
            val mb = { bytes: Long -> String.format(Locale.getDefault(), "%.1f", bytes / 1_048_576f) }
            Text(
                stringResource(R.string.update_downloaded_mb, mb(s.downloadedBytes), mb(s.info.apkSizeBytes)),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // Downloaded in the background: one tap to Android's installer
        is UpdateState.ReadyToInstall -> UpdateDialog(
            title = stringResource(R.string.update_ready_title),
            withIcon = true,
            confirmLabel = stringResource(R.string.update_install),
            onConfirm = { AppUpdater.install(context, s.apk) },
            laterSkip = { AppUpdater.skip(context, s.info.version) },
        ) {
            ReleaseText(stringResource(R.string.update_ready_versions, s.info.version, s.currentVersion), s.info.notes)
        }

        is UpdateState.NeedsInstallPermission -> UpdateDialog(
            title = stringResource(R.string.update_permission_title),
            confirmLabel = stringResource(R.string.update_install),
            onConfirm = { AppUpdater.install(context, s.apk) },
            extra = stringResource(R.string.update_open_settings) to { AppUpdater.openInstallPermissionSettings(context) },
        ) { Text(stringResource(R.string.update_permission_text)) }

        is UpdateState.Failed -> UpdateDialog(
            title = stringResource(R.string.update_failed_title),
            confirmLabel = stringResource(R.string.okay),
            onConfirm = AppUpdater::dismiss,
        ) { Text(s.message) }
    }
}

/**
 * One update dialog. [laterSkip] adds Skip + Later (Later just closes); [extra] adds one more
 * button (label to action) next to the confirm button.
 */
@Composable
private fun UpdateDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissible: Boolean = true,
    withIcon: Boolean = false,
    laterSkip: (() -> Unit)? = null,
    extra: Pair<String, () -> Unit>? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (dismissible) AppUpdater.dismiss() },
        icon = if (withIcon) {
            { Icon(NextIcons.Update, contentDescription = null) }
        } else {
            null
        },
        title = { Text(title, textAlign = if (withIcon) TextAlign.Center else TextAlign.Start) },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = if (withIcon) Alignment.CenterHorizontally else Alignment.Start,
            ) { content() }
        },
        confirmButton = {
            Row {
                if (laterSkip != null) {
                    TextButton(onClick = laterSkip) { Text(stringResource(R.string.update_skip)) }
                    TextButton(onClick = AppUpdater::dismiss) { Text(stringResource(R.string.update_later)) }
                }
                if (extra != null) {
                    TextButton(onClick = extra.second) { Text(extra.first) }
                }
                TextButton(onClick = onConfirm) { Text(confirmLabel, fontWeight = FontWeight.SemiBold) }
            }
        },
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
    )
}

@Composable
private fun ReleaseText(versions: String, notes: String) {
    Text(
        versions,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
    if (notes.isNotBlank()) {
        Text(
            notes,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
        )
    }
}
