@file:kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.anilbeesetti.nextplayer.feature.iptv.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import dev.anilbeesetti.nextplayer.core.ui.designsystem.NextIcons
import dev.anilbeesetti.nextplayer.feature.iptv.model.LibraryItem
import dev.anilbeesetti.nextplayer.feature.iptv.model.LibraryKind
import dev.anilbeesetti.nextplayer.feature.iptv.screens.ConnectedToggleGroup
import dev.anilbeesetti.nextplayer.feature.iptv.screens.ToggleOption
import dev.anilbeesetti.nextplayer.feature.iptv.screens.pressScale
import dev.anilbeesetti.nextplayer.feature.iptv.screens.screenSheet

/** Movies or Series: category chips, search, and a poster grid. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpen: (sourceId: String, item: LibraryItem) -> Unit,
    onSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val bottomPadding = LocalNavigationBottomPadding.current
    BindTopLevelFab(
        key = TopLevelFabKey.LIBRARY,
        icon = NextIcons.Settings,
        onClick = onSettings,
    )
    // A tab of its own now: sources added in Live TV meanwhile show up when it's opened again.
    LaunchedEffect(Unit) { viewModel.reloadSources() }
    Scaffold(
        topBar = {
            NextTopAppBar(
                title = stringResource(R.string.library_title),
                fontWeight = FontWeight.Bold,
                actions = {
                    IconButton(
                        onClick = onSettings,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            NextIcons.Settings,
                            contentDescription = stringResource(R.string.settings),
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { padding ->
        Column(Modifier.fillMaxSize().screenSheet(padding)) {
            if (state.sources.isEmpty()) {
                Text(
                    stringResource(R.string.library_no_source),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
                return@Column
            }
            if (state.sources.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        state.sources,
                        key = { it.id },
                    ) { source ->
                        FilterChip(
                            selected = source.id == state.sourceId,
                            onClick = {
                                viewModel.selectSource(source.id)
                            },
                            label = { Text(source.name) },
                        )
                    }
                }
            }
            ConnectedToggleGroup(
                options = listOf(
                    ToggleOption(
                        LibraryKind.MOVIES,
                        stringResource(R.string.library_movies),
                        Icons.Rounded.Movie,
                    ),
                    ToggleOption(
                        LibraryKind.SERIES,
                        stringResource(R.string.library_series),
                        Icons.Rounded.Tv,
                    ),
                ),
                selected = state.kind,
                onSelect = viewModel::selectKind,
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = 12.dp,
                    vertical = 4.dp,
                ),
            )
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::search,
                placeholder = {
                    Text(
                        stringResource(
                            if (state.kind ==
                                LibraryKind.MOVIES
                            ) {
                                R.string.library_search_movies
                            } else {
                                R.string.library_search_series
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
                                contentDescription = stringResource(R.string.live_tv_clear_search),
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = 12.dp,
                    vertical = 4.dp,
                ),
            )
            if (state.query.isBlank() && state.categories.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.trakt) {
                        item(key = LibraryViewModel.WATCHLIST) {
                            val selected = state.categoryId == LibraryViewModel.WATCHLIST
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) {
                                        viewModel.refreshWatchlist()
                                    } else {
                                        viewModel.selectCategory(LibraryViewModel.WATCHLIST)
                                    }
                                },
                                label = { Text(stringResource(R.string.trakt_watchlist)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.BookmarkBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }
                    item(key = LibraryViewModel.ALL_CATEGORIES) {
                        FilterChip(
                            selected = state.categoryId == LibraryViewModel.ALL_CATEGORIES,
                            onClick = {
                                viewModel.selectCategory(LibraryViewModel.ALL_CATEGORIES)
                            },
                            label = { Text(stringResource(R.string.library_all)) },
                        )
                    }
                    items(
                        state.categories,
                        key = { it.id },
                    ) { category ->
                        FilterChip(
                            selected = category.id == state.categoryId,
                            onClick = { viewModel.selectCategory(category.id) },
                            label = {
                                Text(
                                    category.name,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }
            if (state.loading) {
                LinearWavyProgressIndicator(
                    Modifier.fillMaxWidth().padding(
                        horizontal = 12.dp,
                        vertical = 4.dp,
                    ),
                )
            }
            state.error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )
            }
            val onWatchlist = state.categoryId == LibraryViewModel.WATCHLIST &&
                state.query.isBlank()
            if (onWatchlist && !state.loading && state.notInLibrary.isNotEmpty()) {
                Text(
                    stringResource(
                        R.string.trakt_not_in_library,
                        state.notInLibrary.joinToString(", "),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 4.dp,
                    ),
                )
            }
            if (!state.loading && state.error == null && state.items.isEmpty() &&
                (state.query.isNotBlank() || state.categoryId != null)
            ) {
                Text(
                    stringResource(
                        if (state.query.isNotBlank()) {
                            R.string.library_no_match
                        } else if (onWatchlist) {
                            R.string.trakt_watchlist_empty
                        } else {
                            R.string.library_empty_category
                        },
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 108.dp),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp,
                    bottom =
                        12.dp + bottomPadding,
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    state.items,
                    key = { "${it.kind}:${it.id}" },
                ) { item ->
                    PosterCard(item) {
                        state.sourceId?.let {
                            onOpen(
                                it,
                                item,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterCard(item: LibraryItem, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .pressScale(interaction)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(
                2f / 3f,
            ).clip(
                RoundedCornerShape(16.dp),
            ).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            item.poster?.let {
                AsyncImage(
                    model = it,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            item.rating?.let { rating ->
                Row(
                    Modifier.align(
                        Alignment.TopEnd,
                    ).padding(
                        6.dp,
                    ).clip(CircleShape).background(Color.Black.copy(alpha = 0.65f))
                        .padding(
                            horizontal = 6.dp,
                            vertical = 2.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        rating.take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }
            }
        }
        Text(
            item.name,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        item.year?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = 4.dp,
                    end = 4.dp,
                    bottom = 4.dp,
                ),
            )
        }
    }
}

/** A movie (Play) or a series (seasons and episodes). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitleDetailsScreen(
    viewModel: TitleDetailsViewModel,
    onBack: () -> Unit,
    onPlay: (List<PlayableItem>) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val item = state.item
    Scaffold(
        topBar = {
            NextTopAppBar(
                title = item.name,
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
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
        Column(
            Modifier
                .fillMaxSize()
                .screenSheet(padding)
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState()),
        ) {
            val backdrop =
                state.movie?.backdrop ?: state.series?.backdrop ?: item.backdrop ?: item.poster
            Box(
                Modifier.fillMaxWidth().aspectRatio(
                    16f / 9f,
                ).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                backdrop?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    Modifier.fillMaxWidth().height(72.dp).align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background,
                                ),
                            ),
                        ),
                )
            }
            Column(
                Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                )
                val facts = listOfNotNull(
                    item.year ?: state.movie?.releaseDate?.take(4)
                        ?: state.series?.releaseDate?.take(4),
                    item.rating?.let { "★ $it" },
                    state.movie?.duration,
                    state.movie?.genre ?: state.series?.genre,
                )
                if (facts.isNotEmpty()) {
                    Text(
                        facts.joinToString(" · "),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (item.kind == LibraryKind.MOVIES) {
                    // M3 Expressive medium button: squeezes when pressed.
                    Button(
                        onClick = { viewModel.movie()?.let { onPlay(listOf(it)) } },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.MediumContentPadding,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .heightIn(min = ButtonDefaults.MediumContainerHeight),
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.MediumIconSize),
                        )
                        Spacer(Modifier.size(ButtonDefaults.MediumIconSpacing))
                        Text(
                            stringResource(R.string.library_play),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                if (state.loading) LoadingIndicator(Modifier.padding(8.dp))
                state.error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                (state.movie?.plot ?: state.series?.plot)?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                (state.movie?.cast ?: state.series?.cast)?.let {
                    Text(
                        stringResource(
                            R.string.library_cast,
                            it,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.movie?.director?.let {
                    Text(
                        stringResource(
                            R.string.library_director,
                            it,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            state.series?.let { series ->
                val seasons = series.seasons
                if (seasons.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(
                            horizontal = 12.dp,
                            vertical = 8.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(seasons.size) { index ->
                            FilterChip(
                                selected = index == state.seasonIndex,
                                onClick = {
                                    viewModel.selectSeason(index)
                                },
                                label = { Text(seasons[index].name) },
                            )
                        }
                    }
                }
                val episodes = seasons.getOrNull(state.seasonIndex)?.episodes.orEmpty()
                Column(
                    Modifier.padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    episodes.forEachIndexed { index, episode ->
                        NextSegmentedListItem(
                            isFirstItem = index == 0,
                            isLastItem = index == episodes.lastIndex,
                            contentPadding = PaddingValues(8.dp),
                            onClick = { onPlay(viewModel.episodesFrom(episode)) },
                            leadingContent = {
                                Box(
                                    Modifier.size(
                                        width = 112.dp,
                                        height = 63.dp,
                                    ).clip(
                                        RoundedCornerShape(12.dp),
                                    ).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    episode.image?.let {
                                        AsyncImage(
                                            model = it,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            },
                            content = {
                                Text(
                                    "${episode.number}. ${episode.title.ifBlank {
                                        stringResource(
                                            R.string.library_episode,
                                            episode.number,
                                        )
                                    }}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            supportingContent = if (episode.duration != null ||
                                episode.plot != null
                            ) {
                                {
                                    Column {
                                        episode.duration?.let {
                                            Text(
                                                it,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                        episode.plot?.let {
                                            Text(
                                                it,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
            Box(Modifier.height(24.dp))
        }
    }
}
