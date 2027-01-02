package com.gnoemes.shikimori.ui.favorites

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.user.domain.FavoriteType
import com.gnoemes.shikimori.ui.common.ListUiState
import com.gnoemes.shikimori.ui.components.NetworkErrorContent
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@Composable
fun FavoritesScreen(viewModel: FavoritesViewModel, onContentClick: (Type, Long) -> Unit) {
    val state by viewModel.state.collectAsState()
    when (val current = state) {
        is ListUiState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        is ListUiState.Failure -> if (current.showNetworkView) NetworkErrorContent()
        is ListUiState.Content -> BoxWithConstraintsGrid(categories = current.items, onContentClick = onContentClick)
    }
}

@Composable
private fun BoxWithConstraintsGrid(categories: List<FavoriteCategory>, onContentClick: (Type, Long) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val spanCount = (maxWidth / 104.dp).toInt().coerceAtLeast(1)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            categories.filter { it.items.isNotEmpty() }.forEach { category ->
                Text(
                    text = stringResource(categoryTitle(category.type)),
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
                category.items.chunked(spanCount).forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 16.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            FavoriteCard(
                                item = item,
                                modifier = Modifier.weight(1f),
                                onClick = { onContentClick(contentType(category.type), item.id) },
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FavoriteCard(item: FavoriteCategoryItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .height(142.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        ShikimoriImage(
            url = item.image,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@StringRes
private fun categoryTitle(type: FavoriteType): Int = when (type) {
    FavoriteType.ANIME -> R.string.common_anime
    FavoriteType.MANGA -> R.string.common_manga
    FavoriteType.RANOBE -> R.string.common_ranobe
    FavoriteType.CHARACTERS -> R.string.common_characters
    FavoriteType.SEYU -> R.string.common_seyu
    FavoriteType.PRODUCERS -> R.string.favorites_producers
    FavoriteType.MANGAKAS -> R.string.favorites_mangakas
    FavoriteType.PEOPLE -> R.string.favorites_other_people
}

private fun contentType(type: FavoriteType): Type = when (type) {
    FavoriteType.ANIME -> Type.ANIME
    FavoriteType.MANGA -> Type.MANGA
    FavoriteType.RANOBE -> Type.RANOBE
    FavoriteType.CHARACTERS -> Type.CHARACTER
    else -> Type.PERSON
}