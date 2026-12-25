package com.gnoemes.shikimori.ui.search

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.FilterItem
import com.gnoemes.shikimori.entity.common.domain.Genre
import com.gnoemes.shikimori.entity.common.domain.SearchConstants
import com.gnoemes.shikimori.entity.search.domain.FilterType
import com.gnoemes.shikimori.entity.search.presentation.FilterCategory

private val MAIN_GENRES = listOf(
        Genre.SHOUNEN, Genre.SHOUNEN_AI, Genre.SEINEN, Genre.SHOUJO, Genre.SHOUJO_AI,
        Genre.JOSEI, Genre.COMEDY, Genre.ROMANCE, Genre.SCHOOL
)

@Composable
internal fun SearchFilterDialog(state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    when (state.nestedOpen) {
        NestedFilter.GENRES -> FilterDialogShell(
                title = state.dialogCategories.firstOrNull { it.filterType == FilterType.GENRE }?.categoryLocalized
                        ?: stringResource(R.string.filters_genres),
                onDismiss = { onEvent(SearchEvent.NestedClosed) },
                onApply = { onEvent(SearchEvent.FilterApplied) }
        ) {
            GenresFilterContent(state = state, onEvent = onEvent)
        }

        NestedFilter.SEASONS -> FilterDialogShell(
                title = state.dialogCategories.firstOrNull { it.filterType == FilterType.SEASON }?.categoryLocalized
                        ?: stringResource(R.string.filter_seasons),
                onDismiss = { onEvent(SearchEvent.NestedClosed) },
                onApply = { onEvent(SearchEvent.FilterApplied) }
        ) {
            SeasonsFilterContent(state = state, onEvent = onEvent)
        }

        null -> FilterDialogShell(
                title = stringResource(R.string.filters),
                onDismiss = { onEvent(SearchEvent.FilterDialogClosed) },
                onApply = { onEvent(SearchEvent.FilterApplied) }
        ) {
            MainFilterContent(state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun FilterDialogShell(title: String, onDismiss: () -> Unit, onApply: () -> Unit, content: @Composable () -> Unit) {
    AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    content()
                }
            },
            confirmButton = {
                TextButton(onClick = onApply) {
                    Text(stringResource(R.string.filter_select))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.common_close))
                }
            }
    )
}

@Composable
internal fun SortDialog(state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    AlertDialog(
            onDismissRequest = { onEvent(SearchEvent.SortDialogClosed) },
            title = { Text(stringResource(R.string.sort)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    state.dialogSorts.forEach { item ->
                        TextButton(onClick = { onEvent(SearchEvent.SortSelected(item)) }) {
                            Text(item.toString())
                        }
                    }
                }
            },
            confirmButton = {}
    )
}

@Composable
private fun MainFilterContent(state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onEvent(SearchEvent.SortClicked) }) {
                Text(state.dialogSelectedSort?.toString()?.ifEmpty { null } ?: stringResource(R.string.filter_not_selected))
            }
            Spacer(modifier = Modifier.weight(1f))
            if (state.filterResetEnabled) {
                TextButton(onClick = { onEvent(SearchEvent.FilterReset) }) {
                    Text(stringResource(R.string.filter_drop))
                }
            }
        }
        state.dialogCategories.forEach { category ->
            FilterCategorySection(category = category, state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun FilterCategorySection(category: FilterCategory, state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    val key = category.filterType.value
    Column(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
    ) {
        Text(category.categoryLocalized, style = MaterialTheme.typography.titleSmall)
        FlowRow(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            category.filters.forEach { item ->
                val selected = state.dialogFilters[key]?.any { it.value == item.value || it.value == "!${item.value}" } == true
                val onClick = {
                    when (category.filterType) {
                        FilterType.GENRE -> onEvent(SearchEvent.NestedOpened(NestedFilter.GENRES))
                        FilterType.SEASON -> onEvent(SearchEvent.NestedOpened(NestedFilter.SEASONS))
                        else -> onEvent(SearchEvent.FilterChipClicked(key, item))
                    }
                }
                FilterChip(selected = selected, onClick = onClick, onLongClick = {
                    onEvent(SearchEvent.FilterChipInverted(key, item))
                }) {
                    Text(item.toString())
                }
            }
        }
    }
}

@Composable
private fun GenresFilterContent(state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    val category = state.dialogCategories.firstOrNull { it.filterType == FilterType.GENRE }
    val mainIds = remember { MAIN_GENRES.flatMap { listOf(it.animeId, it.mangaId) }.toSet() }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.filter_genres_main), style = MaterialTheme.typography.titleSmall)
        FlowRow(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MAIN_GENRES.forEach { genre ->
                val selected = state.dialogFilters[SearchConstants.GENRE]
                        ?.any { it.value == genre.animeId || it.value == genre.mangaId } == true
                FilterChip(
                        selected = selected,
                        onClick = { onEvent(SearchEvent.FilterChipClicked(SearchConstants.GENRE, genreItem(genre))) }
                ) {
                    Text(genre.russianName)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(stringResource(R.string.filter_genres_other), style = MaterialTheme.typography.titleSmall)
        category?.filters.orEmpty()
                .filter { it.value !in mainIds }
                .sortedBy { it.localizedText }
                .groupBy { it.localizedText?.firstOrNull()?.uppercase() ?: "?" }
                .forEach { (_, items) ->
                    FlowRow(
                            modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items.forEach { item ->
                            val selected = state.dialogFilters[SearchConstants.GENRE]
                                    ?.any { it.value == item.value || it.value == "!${item.value}" } == true
                            FilterChip(
                                    selected = selected,
                                    onClick = { onEvent(SearchEvent.FilterChipClicked(SearchConstants.GENRE, item)) },
                                    onLongClick = { onEvent(SearchEvent.FilterChipInverted(SearchConstants.GENRE, item)) }
                            ) {
                                Text(item.toString())
                            }
                        }
                    }
                }
    }
}

private fun genreItem(genre: Genre) = FilterItem(SearchConstants.GENRE, genre.animeId, genre.russianName)

@Composable
private fun SeasonsFilterContent(state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    val category = state.dialogCategories.firstOrNull { it.filterType == FilterType.SEASON }
    var customValue by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.filter_seasons), style = MaterialTheme.typography.titleSmall)
        FlowRow(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            category?.filters.orEmpty().forEach { item ->
                val selected = state.dialogFilters[SearchConstants.SEASON]?.any { it.value == item.value } == true
                FilterChip(
                        selected = selected,
                        onClick = { onEvent(SearchEvent.FilterChipClicked(SearchConstants.SEASON, item)) },
                        onLongClick = { onEvent(SearchEvent.FilterChipInverted(SearchConstants.SEASON, item)) }
                ) {
                    Text(item.toString())
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(stringResource(R.string.filter_custom_seasons), style = MaterialTheme.typography.titleSmall)
        FlowRow(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            state.dialogFilters[SearchConstants.SEASON].orEmpty()
                    .filter { it.localizedText.isNullOrBlank() }
                    .forEach { item ->
                        FilterChip(
                                selected = true,
                                onClick = { onEvent(SearchEvent.CustomSeasonRemoved(item.value.orEmpty())) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.value.orEmpty())
                                Icon(
                                        painter = painterResource(R.drawable.ic_close),
                                        contentDescription = null,
                                        modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }
        }
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                    value = customValue,
                    onValueChange = { customValue = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = {
                        Text(
                                stringResource(R.string.filter_custom_input_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                        )
                    }
            )
            IconButton(onClick = {
                val value = customValue.replace(" ", "")
                if (value.isNotBlank()) {
                    onEvent(SearchEvent.CustomSeasonAdded(value))
                    customValue = ""
                }
            }) {
                Icon(painterResource(R.drawable.ic_plus), contentDescription = null)
            }
        }
    }
}

@Composable
private fun FilterChip(selected: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Surface(
            shape = MaterialTheme.shapes.small,
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .combinedClickable(
                            onClick = onClick,
                            onLongClick = onLongClick,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                    )
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            content()
        }
    }
}