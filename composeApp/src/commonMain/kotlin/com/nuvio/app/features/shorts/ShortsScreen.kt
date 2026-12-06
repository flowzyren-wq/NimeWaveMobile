package com.nuvio.app.features.shorts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.NuvioInfoBadge
import com.nuvio.app.core.ui.NuvioModalBottomSheet
import com.nuvio.app.core.ui.NuvioPrimaryButton
import com.nuvio.app.core.ui.NuvioScreen
import com.nuvio.app.core.ui.NuvioScreenHeader
import com.nuvio.app.core.ui.NuvioTokens
import com.nuvio.app.core.ui.ScreenActivityEffect
import com.nuvio.app.core.ui.SkeletonPoster
import com.nuvio.app.core.ui.dismissNuvioBottomSheet
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioConsumePointerEvents
import com.nuvio.app.features.home.components.HomeEmptyStateCard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_ok
import nuvio.composeapp.generated.resources.action_retry
import nuvio.composeapp.generated.resources.compose_nav_shorts
import nuvio.composeapp.generated.resources.shorts_action_check_again
import nuvio.composeapp.generated.resources.shorts_action_refresh
import nuvio.composeapp.generated.resources.shorts_empty_message
import nuvio.composeapp.generated.resources.shorts_empty_title
import nuvio.composeapp.generated.resources.shorts_episode_count
import nuvio.composeapp.generated.resources.shorts_error_message
import nuvio.composeapp.generated.resources.shorts_error_title
import nuvio.composeapp.generated.resources.shorts_subtitle
import nuvio.composeapp.generated.resources.shorts_unavailable_message
import nuvio.composeapp.generated.resources.shorts_unavailable_title
import org.jetbrains.compose.resources.stringResource

private const val SHORTS_POSTER_ASPECT_RATIO = 2f / 3f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortsScreen(
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    scrollToTopRequests: Flow<Unit> = emptyFlow(),
) {
    val uiState by ShortsRepository.uiState.collectAsStateWithLifecycle()
    var selectedItem by remember { mutableStateOf<ShortDramaItem?>(null) }

    ScreenActivityEffect(listState) { screenActive ->
        if (!screenActive) {
            listState.stopScroll()
        }
    }

    ScreenActivityEffect(scrollToTopRequests) { screenActive ->
        if (!screenActive) return@ScreenActivityEffect
        scrollToTopRequests.collect {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(Unit) {
        ShortsRepository.ensureLoaded()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPadding = if (maxWidth >= NuvioTokens.Breakpoint.tablet) 24.dp else 16.dp
        val columns = shortsGridColumnsForWidth(maxWidth)

        NuvioScreen(
            horizontalPadding = 0.dp,
            listState = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            stickyHeader {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(MaterialTheme.nuvio.colors.background)
                            .nuvioConsumePointerEvents(),
                    )
                    NuvioScreenHeader(
                        title = stringResource(Res.string.compose_nav_shorts),
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        actions = {
                            NuvioInfoBadge(
                                text = stringResource(Res.string.shorts_subtitle),
                            )
                        },
                    )
                }
            }

            when {
                uiState.isLoading -> {
                    items(3) {
                        ShortsSkeletonGridRow(
                            columns = columns,
                            modifier = Modifier.padding(horizontal = horizontalPadding),
                        )
                    }
                }

                uiState.providerUnavailable -> {
                    item(key = "shorts_provider_unavailable") {
                        HomeEmptyStateCard(
                            title = stringResource(Res.string.shorts_unavailable_title),
                            message = stringResource(Res.string.shorts_unavailable_message),
                            actionLabel = stringResource(Res.string.shorts_action_check_again),
                            onActionClick = { ShortsRepository.refresh(force = true) },
                            modifier = Modifier.padding(horizontal = horizontalPadding),
                        )
                    }
                }

                uiState.errorMessage != null -> {
                    item(key = "shorts_error") {
                        HomeEmptyStateCard(
                            title = stringResource(Res.string.shorts_error_title),
                            message = uiState.errorMessage
                                ?: stringResource(Res.string.shorts_error_message),
                            actionLabel = stringResource(Res.string.action_retry),
                            onActionClick = { ShortsRepository.refresh(force = true) },
                            modifier = Modifier.padding(horizontal = horizontalPadding),
                        )
                    }
                }

                uiState.items.isEmpty() -> {
                    item(key = "shorts_empty") {
                        HomeEmptyStateCard(
                            title = stringResource(Res.string.shorts_empty_title),
                            message = stringResource(Res.string.shorts_empty_message),
                            actionLabel = stringResource(Res.string.shorts_action_refresh),
                            onActionClick = { ShortsRepository.refresh(force = true) },
                            modifier = Modifier.padding(horizontal = horizontalPadding),
                        )
                    }
                }

                else -> {
                    val rowCount = (uiState.items.size + columns - 1) / columns
                    items(
                        count = rowCount,
                        key = { rowIndex -> "shorts_row_$rowIndex" },
                    ) { rowIndex ->
                        val startIndex = rowIndex * columns
                        val rowItems = uiState.items.subList(
                            startIndex,
                            minOf(startIndex + columns, uiState.items.size),
                        )
                        ShortsGridRow(
                            items = rowItems,
                            columns = columns,
                            onItemClick = { item -> selectedItem = item },
                            modifier = Modifier.padding(horizontal = horizontalPadding),
                        )
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val coroutineScope = rememberCoroutineScope()
        NuvioModalBottomSheet(
            onDismissRequest = { selectedItem = null },
            sheetState = sheetState,
        ) {
            ShortsDetailSheetContent(
                item = item,
                onClose = {
                    coroutineScope.launch {
                        dismissNuvioBottomSheet(
                            sheetState = sheetState,
                            onDismiss = { selectedItem = null },
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun ShortsGridRow(
    items: List<ShortDramaItem>,
    columns: Int,
    onItemClick: (ShortDramaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEach { item ->
            ShortsPosterCard(
                item = item,
                onClick = { onItemClick(item) },
                modifier = Modifier.weight(1f),
            )
        }
        repeat((columns - items.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShortsPosterCard(
    item: ShortDramaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    val posterShape = RoundedCornerShape(tokens.components.posterRadius)
    val metadataLine = buildShortsMetadataLine(item)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(SHORTS_POSTER_ASPECT_RATIO)
                .clip(posterShape)
                .background(tokens.colors.surface)
                .border(tokens.borders.hairline, tokens.colors.borderSubtle, posterShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    text = item.title,
                    modifier = Modifier.padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            item.status?.takeIf { it.isNotBlank() }?.let { statusText ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.colors.floatingBadgeBg)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (item.episodeCount != null && item.episodeCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    tokens.colors.scrimBottomColor.copy(alpha = 0.88f),
                                ),
                            ),
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.shorts_episode_count, item.episodeCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (!metadataLine.isNullOrBlank()) {
            Text(
                text = metadataLine,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShortsSkeletonGridRow(
    columns: Int,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(columns) {
            SkeletonPoster(
                modifier = Modifier.weight(1f),
                aspectRatio = SHORTS_POSTER_ASPECT_RATIO,
                cornerRadius = tokens.components.posterRadius,
                showLabels = true,
                showDetail = true,
            )
        }
    }
}

@Composable
private fun ShortsDetailSheetContent(
    item: ShortDramaItem,
    onClose: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    val posterShape = RoundedCornerShape(tokens.components.posterRadius)
    val metadataLine = buildShortsMetadataLine(item)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(SHORTS_POSTER_ASPECT_RATIO)
                    .clip(posterShape)
                    .background(tokens.colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (!item.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.posterUrl,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!metadataLine.isNullOrBlank()) {
                    Text(
                        text = metadataLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.colors.textMuted,
                    )
                }
                item.status?.takeIf { it.isNotBlank() }?.let { statusText ->
                    NuvioInfoBadge(text = statusText)
                }
            }
        }

        item.synopsis?.takeIf { it.isNotBlank() }?.let { synopsis ->
            Text(
                text = synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        NuvioPrimaryButton(
            text = stringResource(Res.string.action_ok),
            onClick = onClose,
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun buildShortsMetadataLine(item: ShortDramaItem): String? {
    val parts = buildList {
        item.theme?.takeIf { it.isNotBlank() }?.let(::add)
        if (item.episodeCount != null && item.episodeCount > 0) {
            add(stringResource(Res.string.shorts_episode_count, item.episodeCount))
        }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(separator = " • ")
}

internal fun shortsGridColumnsForWidth(width: Dp): Int = when {
    width >= NuvioTokens.Breakpoint.desktop -> 5
    width >= NuvioTokens.Breakpoint.tablet -> 4
    width >= NuvioTokens.Breakpoint.largePhone -> 3
    else -> 2
}
