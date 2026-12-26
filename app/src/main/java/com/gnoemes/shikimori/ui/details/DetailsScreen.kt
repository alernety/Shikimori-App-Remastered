package com.gnoemes.shikimori.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.anime.domain.AnimeVideo
import com.gnoemes.shikimori.entity.common.domain.Genre
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsAction
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentType
import com.gnoemes.shikimori.entity.common.presentation.FrameItem
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.ui.components.ContentSection
import com.gnoemes.shikimori.ui.components.DescriptionText
import com.gnoemes.shikimori.ui.components.DetailsError
import com.gnoemes.shikimori.ui.components.DetailsLoading
import com.gnoemes.shikimori.ui.components.DetailsNetworkError
import com.gnoemes.shikimori.ui.components.ShikimoriImage

private val detailsSectionOrder = listOf(
        DetailsContentType.RELATED,
        DetailsContentType.CHARACTERS,
        DetailsContentType.SCREENSHOTS,
        DetailsContentType.VIDEO
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
        state: DetailsUiState,
        onBack: () -> Unit,
        onEditRate: () -> Unit,
        onRateStatus: () -> Unit,
        onOpenInBrowser: () -> Unit,
        onAction: (DetailsAction) -> Unit,
        onContentClicked: (ContentItem) -> Unit,
        onStudioClicked: (Long) -> Unit,
        onGenreClicked: (Genre) -> Unit,
        onInfoClicked: (Type, Long) -> Unit,
        onLinkClicked: (Type, Long) -> Unit,
        onSearch: (String?) -> Unit,
        onDismissDialog: () -> Unit,
        onUpdateRate: (UserRate) -> Unit,
        onDeleteRate: (Long) -> Unit,
        onStatusChanged: (RateStatus) -> Unit
) {
    var overflowExpanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                    title = {
                        Text(
                                text = state.head?.name
                                        ?: stringResource(if (state.isAnime) R.string.common_anime else R.string.common_manga),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                    painter = painterResource(R.drawable.ic_arrow_back),
                                    contentDescription = null
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { overflowExpanded = true }) {
                            Icon(
                                    painter = painterResource(R.drawable.ic_three_dots),
                                    contentDescription = null
                            )
                        }
                        DropdownMenu(
                                expanded = overflowExpanded,
                                onDismissRequest = { overflowExpanded = false }
                        ) {
                            DropdownMenuItem(
                                    text = { Text(stringResource(R.string.rate_status)) },
                                    onClick = {
                                        overflowExpanded = false
                                        onRateStatus()
                                    }
                            )
                            DropdownMenuItem(
                                    text = { Text(stringResource(R.string.common_open_in_browser)) },
                                    onClick = {
                                        overflowExpanded = false
                                        onOpenInBrowser()
                                    }
                            )
                            DropdownMenuItem(
                                    text = { Text(stringResource(R.string.common_share)) },
                                    onClick = {
                                        overflowExpanded = false
                                        onAction(DetailsAction.Share)
                                    }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = MaterialTheme.colorScheme.onPrimary,
                            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
            )
            Box(
                    modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
            ) {
                when {
                    state.loading -> DetailsLoading()
                    state.error == DetailsError.Network -> DetailsNetworkError()
                    state.error != null -> Unit
                    else -> DetailsContent(
                            state = state,
                            onEditRate = onEditRate,
                            onRateStatus = onRateStatus,
                            onAction = onAction,
                            onContentClicked = onContentClicked,
                            onStudioClicked = onStudioClicked,
                            onGenreClicked = onGenreClicked,
                            onInfoClicked = onInfoClicked,
                            onLinkClicked = onLinkClicked,
                            onSearch = onSearch
                    )
                }
            }
        }
        if (state.isAnime) {
            FloatingActionButton(
                    onClick = { onAction(DetailsAction.WatchOnline()) },
                    modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
            ) {
                Icon(
                        painter = painterResource(R.drawable.ic_play_arrow_filled),
                        contentDescription = stringResource(R.string.details_watch_online)
                )
            }
        }
        state.dialog?.let { dialog ->
            DetailsDialogHost(
                    dialog = dialog,
                    onDismiss = onDismissDialog,
                    onAction = onAction,
                    onUpdateRate = onUpdateRate,
                    onDeleteRate = onDeleteRate,
                    onStatusChanged = onStatusChanged
            )
        }
    }
}

@Composable
private fun DetailsContent(
        state: DetailsUiState,
        onEditRate: () -> Unit,
        onRateStatus: () -> Unit,
        onAction: (DetailsAction) -> Unit,
        onContentClicked: (ContentItem) -> Unit,
        onStudioClicked: (Long) -> Unit,
        onGenreClicked: (Genre) -> Unit,
        onInfoClicked: (Type, Long) -> Unit,
        onLinkClicked: (Type, Long) -> Unit,
        onSearch: (String?) -> Unit
) {
    Box(
            modifier = Modifier.fillMaxSize()
    ) {
        state.head?.let { head ->
            ShikimoriImage(
                    url = head.image.original,
                    contentDescription = null,
                    blurred = true,
                    modifier = Modifier
                            .fillMaxWidth()
                            .height(517.dp)
            )
            Box(
                    modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .background(
                                    Brush.verticalGradient(
                                            listOf(Color.Transparent, MaterialTheme.colorScheme.surface)
                                    )
                            )
            )
        }
        Column(
                modifier = Modifier.fillMaxSize()
        ) {
            Spacer(Modifier.height(420.dp))
            Box(
                    modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surface)
            )
        }
        Column(
                modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
        ) {
            state.head?.let { DetailsHead(it, onEditRate, onRateStatus) }
            state.info?.let { DetailsInfo(it, onStudioClicked, onGenreClicked, onInfoClicked) }
            DetailsActions(state.actions, onAction)
            DescriptionText(state.description, onLinkClicked)
            detailsSectionOrder.forEach { type ->
                state.sections.firstOrNull { it.type == type }?.let { section ->
                    if (section.type == DetailsContentType.CHARACTERS) {
                        CharactersSection(section.items, onContentClicked, onSearch)
                    } else {
                        ContentSection(section.type, section.items, onContentClicked)
                    }
                }
                state.frameSections.firstOrNull { it.type == type }?.let {
                    FrameSection(it, onAction)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun FrameSection(section: DetailsFrameSection, onAction: (DetailsAction) -> Unit) {
    Column(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 8.dp)
    ) {
        Text(
                text = stringResource(frameLabel(section.type)),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 16.dp, end = 24.dp)
        )
        LazyRow(
                modifier = Modifier.padding(top = 16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(section.items) { index, item ->
                FrameCard(
                        item = item,
                        onClick = {
                            if (item.raw is AnimeVideo) {
                                onAction(DetailsAction.Video((item.raw as AnimeVideo).url))
                            } else {
                                onAction(DetailsAction.Screenshots(index))
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun FrameCard(item: FrameItem, onClick: () -> Unit) {
    Column(
            modifier = Modifier
                    .width(128.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .clickable(onClick = onClick)
    ) {
        ShikimoriImage(
                url = item.image.preview ?: item.image.original,
                contentDescription = stringResource(R.string.description_screenshot),
                cornerRadius = 0.dp,
                modifier = Modifier.size(width = 128.dp, height = 80.dp)
        )
        item.name?.let {
            Text(
                    text = it,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
            )
        }
        item.typeText?.let {
            Text(
                    text = it.toString(),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp)
            )
        }
    }
}

private fun frameLabel(type: DetailsContentType): Int = when (type) {
    DetailsContentType.VIDEO -> R.string.common_video
    else -> R.string.details_screenshots
}