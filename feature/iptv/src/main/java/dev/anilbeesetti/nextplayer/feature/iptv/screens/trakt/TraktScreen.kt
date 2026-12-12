package dev.anilbeesetti.nextplayer.feature.iptv.screens.trakt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
                    IconButton(onClick = onNavigateUp) {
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
                    Text(
                        if (config.username.isNotBlank()) {
                            stringResource(R.string.trakt_signed_in_as, config.username)
                        } else {
                            stringResource(R.string.trakt_signed_in)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.size(8.dp))
                    OutlinedButton(onClick = viewModel::signOut) {
                        Text(stringResource(R.string.trakt_sign_out))
                    }
                }
                item {
                    SectionTitle(
                        stringResource(R.string.trakt_while_watching),
                        Modifier.padding(top = 16.dp),
                    )
                    SwitchRow(
                        title = stringResource(R.string.trakt_scrobble),
                        description = stringResource(R.string.trakt_scrobble_info),
                        checked = config.scrobble,
                        onChange = viewModel::setScrobble,
                    )
                    SwitchRow(
                        title = stringResource(R.string.trakt_mark_watched),
                        description = stringResource(R.string.trakt_mark_watched_info),
                        checked = config.markWatched,
                        onChange = viewModel::setMarkWatched,
                    )
                }
            } else {
                item { AppKeys(viewModel, state) }
                if (config.hasApp) {
                    item { SignIn(viewModel, state, onOpen = { uriHandler.openUri(it) }) }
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
        TextButton(onClick = { uriHandler.openUri(APPS_URL) }) {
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
            ) {
                Text(stringResource(R.string.trakt_sign_in))
            }
            return@Column
        }
        Card(
            shape = RoundedCornerShape(16.dp),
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
                    stringResource(R.string.trakt_enter_code, code.verificationUrl),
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
                Button(onClick = {
                    clipboard.setText(AnnotatedString(code.userCode))
                    onOpen(code.verificationUrl)
                }) {
                    Text(stringResource(R.string.trakt_open_activate))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.trakt_waiting),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = viewModel::cancelSignIn) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
        )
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
