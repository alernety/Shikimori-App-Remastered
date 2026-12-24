package com.gnoemes.shikimori.ui.common

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun ShikimoriImage(
        url: String?,
        contentDescription: String?,
        modifier: Modifier = Modifier,
        shape: Shape = RoundedCornerShape(0.dp),
        contentScale: ContentScale = ContentScale.Crop
) {
    AsyncImage(
            model = url,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier.clip(shape)
    )
}