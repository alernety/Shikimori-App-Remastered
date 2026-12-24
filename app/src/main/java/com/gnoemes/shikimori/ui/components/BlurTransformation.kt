package com.gnoemes.shikimori.ui.components

import android.graphics.Bitmap
import coil.size.Size
import coil.transform.Transformation
import com.gnoemes.shikimori.utils.images.blur.FastBlur

class BlurTransformation(private val radius: Int = 25) : Transformation {

    override val cacheKey: String = "BlurTransformation(radius=$radius)"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap =
        FastBlur.blur(input, radius, true)
}