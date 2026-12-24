package com.gnoemes.shikimori.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.compose.AsyncImage
import com.gnoemes.shikimori.R

@Composable
fun ShikimoriImage(
        url: String?,
        contentDescription: String?,
        modifier: Modifier = Modifier,
        circle: Boolean = false,
        cornerRadius: Dp = 4.dp
) {
    val shape: Shape = if (circle) CircleShape else RoundedCornerShape(cornerRadius)
    val missing = painterResource(R.drawable.missing_original)

    AsyncImage(
            model = url,
            contentDescription = contentDescription,
            imageLoader = Coil.imageLoader(LocalContext.current),
            placeholder = missing,
            fallback = missing,
            error = missing,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape)
    )
}