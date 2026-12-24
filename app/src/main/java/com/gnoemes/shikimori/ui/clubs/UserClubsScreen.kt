package com.gnoemes.shikimori.ui.clubs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.ui.common.ListUiState
import com.gnoemes.shikimori.ui.components.NetworkErrorContent
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserClubsScreen(viewModel: UserClubsViewModel, onClubClick: (Long) -> Unit) {
    val state by viewModel.state.collectAsState()
    PullToRefreshBox(
        isRefreshing = state is ListUiState.Loading,
        onRefresh = viewModel::refresh,
    ) {
        LazyColumn {
            when (val current = state) {
                is ListUiState.Loading -> Unit
                is ListUiState.Content -> current.items.forEachIndexed { index, item ->
                    if (index > 0) item { HorizontalDivider() }
                    item { ClubRow(item = item, onClick = { onClubClick(item.id) }) }
                }
                is ListUiState.Failure -> item {
                    if (current.showNetworkView) NetworkErrorContent()
                }
            }
        }
    }
}

@Composable
private fun ClubRow(item: ClubItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShikimoriImage(
            url = item.image,
            modifier = Modifier
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp)
                .size(48.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            blurred = item.isCensored,
            placeholder = painterResource(R.drawable.ic_avatar_placeholder),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = item.description,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
        }
    }
}