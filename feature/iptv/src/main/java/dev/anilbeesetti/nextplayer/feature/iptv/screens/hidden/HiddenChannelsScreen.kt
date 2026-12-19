@file:kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.anilbeesetti.nextplayer.feature.iptv.screens.hidden

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.components.NextSegmentedListItem
import dev.anilbeesetti.nextplayer.core.ui.components.NextTopAppBar
import dev.anilbeesetti.nextplayer.feature.iptv.data.IptvRepository
import dev.anilbeesetti.nextplayer.feature.iptv.screens.livetv.ChannelLogo
import dev.anilbeesetti.nextplayer.feature.iptv.screens.screenSheet
import org.koin.compose.koinInject

/**
 * Settings > Live TV: Guide refresh (how old a saved guide may be before the launch refresh downloads
 * it again), then every channel hidden from Live TV (long-press > Hide channel), with Show to bring it
 * back at once.
 */
@Composable
fun HiddenChannelsScreen(onNavigateUp: () -> Unit) {
    val repository = koinInject<IptvRepository>()
    val known by repository.channels.collectAsState()
    val hidden by repository.hidden.collectAsState()
    val sources by repository.sources.collectAsState()
    val guideRefreshHours by repository.guideRefreshHours.collectAsState()
    val channels = remember(
        known,
        hidden,
    ) {
        known.values.flatten().filter { it.id in hidden }.distinctBy { it.id }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }
    Scaffold(
        topBar = {
            NextTopAppBar(
                title = stringResource(R.string.live_tv),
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
                start = 12.dp,
                end = 12.dp,
                top = 16.dp,
                bottom = 16.dp + padding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                SectionTitle(stringResource(R.string.guide_refresh))
            }
            item {
                FlowRow(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IptvRepository.GUIDE_REFRESH_CHOICES.forEach { hours ->
                        FilterChip(
                            selected = hours == guideRefreshHours,
                            onClick = { repository.setGuideRefreshHours(hours) },
                            label = {
                                Text(
                                    if (hours == 0) {
                                        stringResource(R.string.guide_refresh_every_start)
                                    } else {
                                        stringResource(
                                            R.string.guide_refresh_hours,
                                            hours,
                                        )
                                    },
                                )
                            },
                        )
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.guide_refresh_info),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = 8.dp,
                        vertical = 4.dp,
                    ),
                )
            }
            item {
                SectionTitle(
                    stringResource(R.string.hidden_channels),
                    Modifier.padding(top = 16.dp),
                )
            }
            item {
                Text(
                    stringResource(
                        if (channels.isEmpty()) {
                            R.string.hidden_channels_empty
                        } else {
                            R.string.hidden_channels_info
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = 8.dp,
                        vertical = 4.dp,
                    ),
                )
            }
            itemsIndexed(
                channels,
                key = { _, channel -> channel.id },
            ) { index, channel ->
                val where = listOfNotNull(
                    channel.group.takeIf { it.isNotBlank() },
                    sources.firstOrNull { it.id == channel.sourceId }?.name?.takeIf {
                        sources.size >
                            1
                    },
                ).joinToString(" \u00B7 ")
                NextSegmentedListItem(
                    isFirstItem = index == 0,
                    isLastItem = index == channels.lastIndex,
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        end = 8.dp,
                        top = 8.dp,
                        bottom = 8.dp,
                    ),
                    onClick = {},
                    leadingContent = {
                        ChannelLogo(
                            url = channel.logo,
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            imageModifier = Modifier.fillMaxSize().padding(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.LiveTv,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    content = {
                        Text(
                            channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    supportingContent = if (where.isNotEmpty()) {
                        {
                            Text(
                                where,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        null
                    },
                    trailingContent = {
                        FilledTonalButton(
                            onClick = {
                                repository.setHidden(
                                    channel.id,
                                    false,
                                )
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.live_tv_show_channel))
                        }
                    },
                )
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
        modifier = modifier.padding(
            horizontal = 8.dp,
            vertical = 4.dp,
        ),
    )
}
