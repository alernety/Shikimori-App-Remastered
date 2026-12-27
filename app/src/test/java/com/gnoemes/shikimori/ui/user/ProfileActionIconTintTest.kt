package com.gnoemes.shikimori.ui.user

import android.content.Context
import android.view.ContextThemeWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileActionIconTintTest {

    @Test
    fun profileActionIconsRenderWithThemeTint() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(
                "tinted control renders no theme-tinted pixels — test mechanism is broken",
                rendersInThemeTint(context, R.drawable.ic_history)
        )
        listOf(
                R.drawable.ic_global,
                R.drawable.ic_message_outline,
                R.drawable.ic_delete_person,
                R.drawable.ic_add_person,
                R.drawable.ic_ignore
        ).forEach { id ->
            assertTrue(
                    "icon renders in intrinsic black instead of theme tint: $id",
                    rendersInThemeTint(context, id)
            )
        }
    }

    private fun rendersInThemeTint(context: Context, id: Int): Boolean {
        val themed = ContextThemeWrapper(context, R.style.ShikimoriAppTheme_Default)
        val drawable = themed.resources.getDrawable(id, themed.theme)
        drawable.setBounds(0, 0, drawable.intrinsicWidth, drawable.intrinsicHeight)
        val bitmap = Bitmap.createBitmap(
                drawable.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888
        )
        drawable.draw(Canvas(bitmap))
        var colored = 0
        for (x in 0 until bitmap.width) {
            for (y in 0 until bitmap.height) {
                val pixel = bitmap.getPixel(x, y)
                if (Color.alpha(pixel) != 0 && pixel and 0x00FFFFFF != 0) colored++
            }
        }
        return colored > 0
    }
}