package dev.anilbeesetti.nextplayer.feature.iptv.screens.livetv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.components.BindTopLevelFab
import dev.anilbeesetti.nextplayer.core.ui.components.LocalNavigationBottomPadding
import dev.anilbeesetti.nextplayer.core.ui.components.NextSegmentedListItem
import dev.anilbeesetti.nextplayer.core.ui.components.NextTopAppBar
import dev.anilbeesetti.nextplayer.core.ui.components.TopLevelFabKey
import dev.anilbeesetti.nextplayer.core.ui.components.isCompactHeight
import dev.anilbeesetti.nextplayer.core.ui.designsystem.NextIcons
import dev.anilbeesetti.nextplayer.feature.iptv.model.Channel
import dev.anilbeesetti.nextplayer.feature.iptv.screens.FavouriteStar
import dev.anilbeesetti.nextplayer.feature.iptv.screens.FavouriteToggle
import dev.anilbeesetti.nextplayer.feature.iptv.screens.ShapedIcon
import dev.anilbeesetti.nextplayer.feature.iptv.screens.screenSheet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** What the screen hands back to navigation. */
data class LiveTvActions(
    val addSource: () -> Unit,
    val editSource: (String) -> Unit,
    /** All sources, like the Sources dialog on Windows. */
    val openSources: () -> Unit,
    /** Plays [channel], with the channels shown alongside so the player's next/previous zaps. */
    val play: (channel: Channel, list: List<Channel>) -> Unit,
    val openSettings: () -> Unit,
)

@Composable
fun LiveTvScreen(viewModel: LiveTvViewModel, actions: LiveTvActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LiveTvContent(
        state,
        viewModel,
        actions,
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
private fun LiveTvContent(
    state: LiveTvUiState,
    viewModel: LiveTvViewModel,
    actions: LiveTvActions,
) {
    // Resume the channel watched last (sources are added from the Sources list or the empty screen);
    // before any channel was watched, Settings like the other tabs.
    val last by viewModel.lastChannel.collectAsStateWithLifecycle()
    val resume = last
    if (resume != null) {
        BindTopLevelFab(
            key = TopLevelFabKey.LIVE_TV,
            icon = NextIcons.Play,
            onClick = {
                actions.play(
                    resume.first,
                    resume.second,
                )
            },
        )
    } else {
        BindTopLevelFab(
            key = TopLevelFabKey.LIVE_TV,
            icon = NextIcons.Settings,
            onClick = actions.openSettings,
        )
    }
    val bottomPadding = LocalNavigationBottomPadding.current

    // A phone held sideways folds the title bar, the group row and the search field into one row.
    val compact = isCompactHeight()
    val topActions: @Composable RowScope.() -> Unit = {
        if (state.sources.isNotEmpty()) {
            IconButton(
                onClick = viewModel::toggleGuide,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    if (state.showGuide) {
                        Icons.AutoMirrored.Rounded.List
                    } else {
                        NextIcons.TvGuide
                    },
                    contentDescription = stringResource(
                        if (state.showGuide) {
                            R.string.live_tv_show_list
                        } else {
                            R.string.live_tv_show_guide
                        },
                    ),
                )
            }
        }
        if (state.sources.isNotEmpty()) {
            IconButton(
                onClick = actions.openSources,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ViewList,
                    contentDescription = stringResource(R.string.iptv_sources),
                )
            }
        }
        if (state.sources.isNotEmpty()) {
            IconButton(
                onClick = { viewModel.refreshAll() },
                shapes = IconButtonDefaults.shapes(),
                enabled = !state.busy,
            ) {
                // While playlists or guides update, the button turns into the M3
                // Expressive loading indicator (the shape-morphing ring).
                if (state.busy) {
                    LoadingIndicator(
                        modifier = Modifier.size(32.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.live_tv_refresh),
                    )
                }
            }
        }
        // Always there, as on NextPlayer's other main screens.
        IconButton(
            onClick = actions.openSettings,
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                NextIcons.Settings,
                contentDescription = stringResource(R.string.settings),
            )
        }
    }
    val searchField: @Composable (Modifier) -> Unit = { modifier ->
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::search,
            placeholder = {
                Text(
                    stringResource(
                        if (state.group ==
                            null
                        ) {
                            R.string.live_tv_search
                        } else {
                            R.string.live_tv_search_group
                        },
                    ),
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                )
            },
            trailingIcon = if (state.query.isNotEmpty()) {
                {
                    IconButton(onClick = {
                        viewModel.search("")
                    }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(
                                R.string.live_tv_clear_search,
                            ),
                        )
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            modifier = modifier,
        )
    }

    Scaffold(
        topBar = {
            if (compact) {
                CompactHeader(
                    group = state.group,
                    showSearch = state.sources.isNotEmpty(),
                    onBack = viewModel::backToGroups,
                    searchField = searchField,
                    actions = topActions,
                )
            } else {
                NextTopAppBar(
                    title = stringResource(R.string.live_tv),
                    fontWeight = FontWeight.Bold,
                    actions = topActions,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { padding ->
        // Pull down to update every playlist and guide, like the refresh button. Only a pull shows the
        // indicator: the quiet refresh at launch keeps to the status line.
        var pulled by remember { mutableStateOf(false) }
        val busy by rememberUpdatedState(state.busy)
        LaunchedEffect(
            pulled,
            state.busy,
        ) {
            if (pulled && !state.busy) {
                // Give the refresh a moment to start before deciding it is over.
                delay(800)
                if (!busy) pulled = false
            }
        }
        val pullState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = pulled,
            onRefresh = {
                if (!state.busy && state.sources.isNotEmpty()) {
                    pulled = true
                    viewModel.refreshAll()
                }
            },
            state = pullState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullState,
                    isRefreshing = pulled,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
            modifier = Modifier.fillMaxSize().screenSheet(padding),
        ) {
            if (state.sources.isEmpty()) {
                EmptyState(onAdd = actions.addSource)
                return@PullToRefreshBox
            }
            Column(Modifier.fillMaxSize()) {
                // Sources (when there are several), then groups, then search.
                if (state.sources.size > 1) {
                    ChipRow(
                        state.sources.map {
                            it.id to it.name
                        },
                        state.sourceId,
                    ) { viewModel.selectSource(it) }
                }
                // Back from a group returns to the group list, as on Windows.
                BackHandler(enabled = state.group != null) { viewModel.backToGroups() }
                state.group?.takeIf { !compact }?.let { group ->
                    Row(
                        Modifier.fillMaxWidth().padding(
                            start = 4.dp,
                            end = 16.dp,
                            top = 4.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = viewModel::backToGroups,
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(
                                    R.string.live_tv_back_to_groups,
                                ),
                            )
                        }
                        Text(
                            groupLabel(group),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (!compact) {
                    searchField(
                        Modifier.fillMaxWidth().padding(
                            horizontal = 12.dp,
                            vertical = 4.dp,
                        ),
                    )
                }
                state.status?.let { status ->
                    Text(
                        when (status) {
                            is LiveTvStatus.Loading -> when {
                                status.quiet -> stringResource(
                                    R.string.live_tv_updating,
                                    status.source,
                                )

                                status.guide -> stringResource(
                                    R.string.live_tv_loading_guide,
                                    status.source,
                                )

                                else -> stringResource(
                                    R.string.live_tv_loading_channels,
                                    status.source,
                                )
                            }

                            is LiveTvStatus.Failed -> stringResource(
                                R.string.live_tv_source_error,
                                status.source,
                                status.message,
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (status is LiveTvStatus.Failed) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 4.dp,
                        ),
                    )
                }
                if (state.group == null && state.query.isBlank()) {
                    GroupList(
                        groups = state.groups,
                        bottomPadding = 8.dp + bottomPadding,
                        onOpen = viewModel::selectGroup,
                        onToggleFavorite = viewModel::toggleFavoriteGroup,
                    )
                    return@Column
                }
                if (state.channels.isEmpty()) {
                    Text(
                        when {
                            state.query.isNotBlank() -> stringResource(
                                R.string.live_tv_no_match,
                                state.query,
                            )

                            state.group == GROUP_FAVORITES -> stringResource(
                                R.string.live_tv_no_favourites,
                            )

                            else -> stringResource(R.string.live_tv_no_channels)
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
                if (state.showGuide) {
                    GuideGrid(
                        channels = state.channels,
                        epg = state.epg,
                        now = state.now,
                        bottomPadding = 8.dp + bottomPadding,
                        onPlay = { channel ->
                            actions.play(
                                channel,
                                state.channels,
                            )
                        },
                    )
                    return@Column
                }
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        end = 8.dp,
                        top = 4.dp,
                        bottom =
                            8.dp + bottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(
                        state.channels,
                        key = { _, channel -> channel.id },
                    ) { index, channel ->
                        val (now, next) = remember(
                            channel.id,
                            state.epg,
                            state.now,
                        ) {
                            state.epg.nowNext(
                                channel,
                                state.now,
                            )
                        }
                        ChannelRow(
                            channel = channel,
                            now = now?.title,
                            next = next?.let { "${formatClock(it.start)} ${it.title}" },
                            progress = now?.let {
                                (
                                    (state.now - it.start).toFloat() /
                                        (it.stop - it.start).coerceAtLeast(1)
                                    ).coerceIn(
                                    0f,
                                    1f,
                                )
                            },
                            favorite = channel.id in state.favorites,
                            isFirstItem = index == 0,
                            isLastItem = index == state.channels.lastIndex,
                            onClick = {
                                actions.play(
                                    channel,
                                    state.channels,
                                )
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(channel) },
                            onHide = { viewModel.hide(channel) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * The Live TV header on a phone held sideways: the group (or the tab's name), the search field and the
 * buttons share one row, so the channels and the guide keep most of the short screen.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactHeader(
    group: String?,
    showSearch: Boolean,
    onBack: () -> Unit,
    searchField: @Composable (Modifier) -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                // The rail already keeps the start side clear of the cutout.
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.End),
            )
            .padding(
                start = 4.dp,
                end = 8.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (group != null) {
            IconButton(
                onClick = onBack,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.live_tv_back_to_groups),
                )
            }
            Text(
                groupLabel(group),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 200.dp).padding(end = 8.dp),
            )
        } else {
            Text(
                stringResource(R.string.live_tv),
                style = MaterialTheme.typography.titleLargeEmphasized,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.padding(
                    start = 12.dp,
                    end = 12.dp,
                ),
            )
        }
        if (showSearch) {
            searchField(Modifier.weight(1f))
        } else {
            Spacer(Modifier.weight(1f))
        }
        actions()
    }
}

/** "All channels" and "Favourites" are named by the app; playlist groups by the playlist. */
@Composable
private fun groupLabel(group: String): String = when (group) {
    GROUP_ALL -> stringResource(R.string.live_tv_all_channels)
    GROUP_FAVORITES -> stringResource(R.string.live_tv_favourites)
    else -> group
}

/**
 * Every group of the source, as on Windows: All channels, Favourites, then starred groups and the rest,
 * each with its channel count and (for the playlist's own groups) a star to pin it to the top.
 * Drawn as one M3 Expressive segmented list, like Next Player's own lists.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GroupList(
    groups: List<GroupEntry>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onOpen: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = 8.dp,
            end = 8.dp,
            top = 4.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(
            groups,
            key = { _, group -> group.name },
        ) { index, group ->
            NextSegmentedListItem(
                isFirstItem = index == 0,
                isLastItem = index == groups.lastIndex,
                contentPadding = PaddingValues(
                    start = 8.dp,
                    end = 4.dp,
                    top = 6.dp,
                    bottom = 6.dp,
                ),
                onClick = { onOpen(group.name) },
                leadingContent = { GroupBadge(group.name) },
                content = {
                    Text(
                        groupLabel(group.name),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            group.count.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (group.name != GROUP_ALL && group.name != GROUP_FAVORITES) {
                            FavouriteToggle(
                                favorite = group.favorite,
                                onToggle = { onToggleFavorite(group.name) },
                                contentDescription = stringResource(
                                    if (group.favorite) {
                                        R.string.live_tv_unstar_group
                                    } else {
                                        R.string.live_tv_star_group
                                    },
                                ),
                                filledIcon = Icons.Rounded.Star,
                                outlinedIcon = Icons.Rounded.StarBorder,
                            )
                        } else {
                            Spacer(Modifier.size(48.dp))
                        }
                    }
                },
            )
        }
    }
}

/**
 * The leading badge of a group: All channels and Favourites get M3 Expressive shapes of their own,
 * the playlist's groups a plain circle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GroupBadge(group: String) {
    val (shape, container, content) = when (group) {
        GROUP_ALL -> Triple(
            MaterialShapes.Cookie4Sided.toShape(),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )

        GROUP_FAVORITES -> Triple(
            MaterialShapes.Sunny.toShape(),
            MaterialTheme.colorScheme.tertiaryContainer,
            FavouriteStar,
        )

        else -> Triple(
            CircleShape,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
    Box(
        Modifier.size(40.dp).clip(shape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            when (group) {
                GROUP_ALL -> Icons.Rounded.GridView
                GROUP_FAVORITES -> Icons.Rounded.Star
                else -> Icons.Rounded.LiveTv
            },
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ChipRow(
    options: List<Pair<String, String>>,
    selected: String?,
    onSelect: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        items(
            options,
            key = { it.first },
        ) { (id, label) ->
            FilterChip(
                selected = id == selected,
                onClick = {
                    onSelect(id)
                },
                label = {
                    Text(
                        label,
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

/**
 * A channel in a list: also used by the player's channel list, which highlights the one playing.
 * A segment of an M3 Expressive list: pass [isFirstItem] / [isLastItem] for the rounded ends.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ChannelRow(
    channel: Channel,
    now: String?,
    next: String?,
    progress: Float?,
    favorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    selected: Boolean = false,
    isFirstItem: Boolean = false,
    isLastItem: Boolean = false,
    /** Long-press offers "Hide channel" when set. */
    onHide: (() -> Unit)? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        NextSegmentedListItem(
            selected = selected,
            isFirstItem = isFirstItem,
            isLastItem = isLastItem,
            contentPadding = PaddingValues(
                start = 8.dp,
                end = 4.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
            colors = ListItemDefaults.segmentedColors(
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    ListItemDefaults.segmentedColors().contentColor
                },
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = 0.4f,
                ),
            ),
            onClick = onClick,
            onLongClick = onHide?.let { { menuOpen = true } },
            leadingContent = {
                ChannelLogo(
                    url = channel.logo,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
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
            supportingContent = {
                Column {
                    Text(
                        now ?: channel.group,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    progress?.let {
                        LinearProgressIndicator(
                            progress = { it },
                            strokeCap = StrokeCap.Round,
                            drawStopIndicator = {},
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(4.dp),
                        )
                    }
                    next?.let {
                        Text(
                            stringResource(
                                R.string.live_tv_next,
                                it,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            },
            trailingContent = {
                FavouriteToggle(
                    favorite = favorite,
                    onToggle = onToggleFavorite,
                    contentDescription = stringResource(
                        if (favorite) {
                            R.string.live_tv_remove_favourite
                        } else {
                            R.string.live_tv_add_favourite
                        },
                    ),
                    filledIcon = Icons.Rounded.Star,
                    outlinedIcon = Icons.Rounded.StarBorder,
                )
            },
        )
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.live_tv_hide_channel)) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                    )
                },
                onClick = {
                    menuOpen = false
                    onHide?.invoke()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyState(onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(
            16.dp,
            Alignment.CenterVertically,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShapedIcon(Icons.Rounded.LiveTv)
        Text(
            stringResource(R.string.live_tv),
            style = MaterialTheme.typography.headlineSmallEmphasized,
        )
        Text(
            stringResource(R.string.live_tv_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onAdd,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.heightIn(min = ButtonDefaults.MediumContainerHeight),
            contentPadding = ButtonDefaults.MediumContentPadding,
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.MediumIconSize),
            )
            Spacer(Modifier.size(ButtonDefaults.MediumIconSpacing))
            Text(
                stringResource(R.string.live_tv_add_a_source),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

internal fun formatClock(millis: Long): String = SimpleDateFormat(
    "HH:mm",
    Locale.getDefault(),
).format(Date(millis))
