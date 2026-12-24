package com.gnoemes.shikimori.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.gnoemes.shikimori.R

@Composable
fun ShikimoriImage(
        url: String?,
        contentDescription: String? = null,
        modifier: Modifier = Modifier,
        contentScale: ContentScale = ContentScale.Crop,
        circle: Boolean = false,
        cornerRadius: Dp = 4.dp,
        blurred: Boolean = false,
        placeholder: Painter? = null,
) {
    val context = LocalContext.current
    val request = remember(context, url, blurred) {
        ImageRequest.Builder(context)
                .data(url)
                .apply { if (blurred) transformations(BlurTransformation()) }
                .build()
    }
    val shape: Shape = if (circle) CircleShape else RoundedCornerShape(cornerRadius)
    val missing = painterResource(R.drawable.missing_original)

    AsyncImage(
            model = request,
            contentDescription = contentDescription,
            imageLoader = Coil.imageLoader(context),
            placeholder = placeholder ?: missing,
            fallback = missing,
            error = missing,
            contentScale = contentScale,
            modifier = modifier.clip(shape)
    )
}
