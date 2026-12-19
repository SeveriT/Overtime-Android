@file:kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.anilbeesetti.nextplayer.feature.iptv.screens.trakt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.components.NextTopAppBar
import dev.anilbeesetti.nextplayer.core.ui.components.PreferenceItem
import dev.anilbeesetti.nextplayer.core.ui.components.PreferenceSwitch
import dev.anilbeesetti.nextplayer.feature.iptv.screens.screenSheet

/**
 * Settings > Trakt: the user's own Trakt API app (Client ID and secret), sign-in with a code, and
 * what gets sent while watching.
 */
@Composable
fun TraktScreen(viewModel: TraktViewModel, onNavigateUp: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val config = state.config
    val uriHandler = LocalUriHandler.current
    Scaffold(
        topBar = {
            NextTopAppBar(
                title = stringResource(R.string.trakt),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateUp,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_up),
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().screenSheet(padding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 16.dp + padding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (config.signedIn) {
                item {
                    SectionTitle(stringResource(R.string.trakt_account))
                    // Next Player's settings rows: one segmented group per section.
                    PreferenceItem(
                        title = if (config.username.isNotBlank()) {
                            stringResource(
                                R.string.trakt_signed_in_as,
                                config.username,
                            )
                        } else {
                            stringResource(R.string.trakt_signed_in)
                        },
                        icon = Icons.Rounded.AccountCircle,
                        enabled = true,
                        isFirstItem = true,
                        isLastItem = true,
                        onClick = {},
                        trailingContent = {
                            OutlinedButton(
                                onClick = viewModel::signOut,
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(stringResource(R.string.trakt_sign_out))
                            }
                        },
                    )
                }
                item {
                    SectionTitle(
                        stringResource(R.string.trakt_while_watching),
                        Modifier.padding(top = 16.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PreferenceSwitch(
                            title = stringResource(R.string.trakt_scrobble),
                            description = stringResource(R.string.trakt_scrobble_info),
                            icon = Icons.Rounded.Sensors,
                            isChecked = config.scrobble,
                            onClick = { viewModel.setScrobble(!config.scrobble) },
                            isFirstItem = true,
                        )
                        PreferenceSwitch(
                            title = stringResource(R.string.trakt_mark_watched),
                            description = stringResource(R.string.trakt_mark_watched_info),
                            icon = Icons.Rounded.TaskAlt,
                            isChecked = config.markWatched,
                            onClick = { viewModel.setMarkWatched(!config.markWatched) },
                            isLastItem = true,
                        )
                    }
                }
            } else {
                item {
                    AppKeys(
                        viewModel,
                        state,
                    )
                }
                if (config.hasApp) {
                    item {
                        SignIn(
                            viewModel,
                            state,
                            onOpen = { uriHandler.openUri(it) },
                        )
                    }
                }
            }
            state.error?.let { error ->
                item {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppKeys(viewModel: TraktViewModel, state: TraktUiState) {
    val uriHandler = LocalUriHandler.current
    var clientId by rememberSaveable { mutableStateOf(state.config.clientId) }
    var clientSecret by rememberSaveable { mutableStateOf(state.config.clientSecret) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.trakt_api_app))
        Text(
            stringResource(R.string.trakt_api_app_info),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = { uriHandler.openUri(APPS_URL) },
            shapes = ButtonDefaults.shapes(),
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.trakt_open_apps))
        }
        OutlinedTextField(
            value = clientId,
            onValueChange = { clientId = it },
            label = { Text(stringResource(R.string.trakt_client_id)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = clientSecret,
            onValueChange = { clientSecret = it },
            label = { Text(stringResource(R.string.trakt_client_secret)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        val changed = clientId.trim() != state.config.clientId ||
            clientSecret.trim() != state.config.clientSecret
        Button(
            onClick = {
                viewModel.setApp(
                    clientId,
                    clientSecret,
                )
            },
            enabled = changed && clientId.isNotBlank(),
            shapes = ButtonDefaults.shapes(),
        ) {
            Text(stringResource(R.string.trakt_save_keys))
        }
    }
}

@Composable
private fun SignIn(viewModel: TraktViewModel, state: TraktUiState, onOpen: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    Column(
        Modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionTitle(stringResource(R.string.trakt_account))
        val code = state.code
        if (code == null) {
            Button(
                onClick = viewModel::startSignIn,
                enabled = !state.working,
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.MediumContentPadding,
                modifier = Modifier.heightIn(min = ButtonDefaults.MediumContainerHeight),
            ) {
                Text(
                    stringResource(R.string.trakt_sign_in),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            return@Column
        }
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(
                        R.string.trakt_enter_code,
                        code.verificationUrl,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        clipboard.setText(AnnotatedString(code.userCode))
                    },
                ) {
                    Text(
                        code.userCode,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        letterSpacing = 4.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.trakt_copy_code),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(code.userCode))
                        onOpen(code.verificationUrl)
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.trakt_open_activate))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LoadingIndicator(Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.trakt_waiting),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = viewModel::cancelSignIn,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(vertical = 4.dp),
    )
}

private const val APPS_URL = "https://trakt.tv/oauth/applications/new"
