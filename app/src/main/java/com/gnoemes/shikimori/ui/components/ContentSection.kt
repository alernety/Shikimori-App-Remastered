package com.gnoemes.shikimori.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentType
import com.gnoemes.shikimori.entity.roles.domain.Character

@Composable
fun ContentSection(
        type: DetailsContentType,
        items: List<ContentItem>,
        onContentClicked: (ContentItem) -> Unit,
        modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    Column(
            modifier = modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(top = 24.dp, bottom = 8.dp)
    ) {
        Text(
                text = stringResource(contentLabel(type)),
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
            items(items) { item ->
                ContentItemCard(item = item, onClick = { onContentClicked(item) })
            }
        }
    }
}

@Composable
private fun ContentItemCard(item: ContentItem, onClick: () -> Unit) {
    val circle = item.raw is Character
    val description = item.description?.takeIf { it.isNotEmpty() }

    Column(
            modifier = Modifier
                    .width(if (circle) 80.dp else 128.dp)
                    .clickable(onClick = onClick)
    ) {
        if (circle) {
            ShikimoriImage(
                    url = item.image.original,
                    contentDescription = stringResource(R.string.description_character_image),
                    circle = true,
                    modifier = Modifier
                            .size(80.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
        } else {
            ShikimoriImage(
                    url = item.image.original,
                    contentDescription = stringResource(R.string.description_character_image),
                    cornerRadius = 8.dp,
                    modifier = Modifier
                            .size(width = 128.dp, height = 160.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            )
        }
        Text(
                text = item.name,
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
        if (description != null) {
            Text(
                    text = description.toString(),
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

private fun contentLabel(type: DetailsContentType): Int = when (type) {
    DetailsContentType.CHARACTERS -> R.string.common_characters
    DetailsContentType.RELATED -> R.string.common_related
    DetailsContentType.SIMILAR -> R.string.common_similar
    DetailsContentType.VIDEO -> R.string.common_video
    DetailsContentType.MANGAS -> R.string.common_manga
    DetailsContentType.ANIMES -> R.string.common_anime
    DetailsContentType.SEYUS -> R.string.common_seyu
    DetailsContentType.WORKS -> R.string.person_best_works
    DetailsContentType.ROLES -> R.string.person_best_roles
    DetailsContentType.SCREENSHOTS -> R.string.details_screenshots
}