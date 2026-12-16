package com.gnoemes.shikimori.utils

import androidx.annotation.StyleRes
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Theme

object ThemeStyles {
    fun ascentStyleOf(index: Int): Int = when (index) {
        AscentTheme.RED.index -> R.style.AscentStyle_Red
        AscentTheme.ORANGE.index -> R.style.AscentStyle_Orange
        AscentTheme.YELLOW.index -> R.style.AscentStyle_Yellow
        AscentTheme.GREEN.index -> R.style.AscentStyle_Green
        AscentTheme.CYAN.index -> R.style.AscentStyle_Cyan
        AscentTheme.BLUE.index -> R.style.AscentStyle_Blue
        AscentTheme.PURPLE.index -> R.style.AscentStyle_Purple
        else -> R.style.AscentStyle_Auto
    }

    fun ascentIndexOf(@StyleRes ascentStyle: Int): Int = when (ascentStyle) {
        R.style.AscentStyle_Red, R.style.AscentStyle_Red_Light -> AscentTheme.RED.index
        R.style.AscentStyle_Orange, R.style.AscentStyle_Orange_Light -> AscentTheme.ORANGE.index
        R.style.AscentStyle_Yellow, R.style.AscentStyle_Yellow_Light -> AscentTheme.YELLOW.index
        R.style.AscentStyle_Green, R.style.AscentStyle_Green_Light -> AscentTheme.GREEN.index
        R.style.AscentStyle_Cyan, R.style.AscentStyle_Cyan_Light -> AscentTheme.CYAN.index
        R.style.AscentStyle_Blue, R.style.AscentStyle_Blue_Light -> AscentTheme.BLUE.index
        R.style.AscentStyle_Purple, R.style.AscentStyle_Purple_Light -> AscentTheme.PURPLE.index
        else -> AscentTheme.AUTO.index
    }

    fun ascentIdFromStyle(@StyleRes ascentStyle: Int): Int = when (ascentStyle) {
        R.style.AscentStyle_Auto -> R.id.autoView
        R.style.AscentStyle_Red, R.style.AscentStyle_Red_Light -> R.id.redView
        R.style.AscentStyle_Orange, R.style.AscentStyle_Orange_Light -> R.id.orangeView
        R.style.AscentStyle_Yellow, R.style.AscentStyle_Yellow_Light -> R.id.yellowView
        R.style.AscentStyle_Green, R.style.AscentStyle_Green_Light -> R.id.greenView
        R.style.AscentStyle_Cyan, R.style.AscentStyle_Cyan_Light -> R.id.cyanView
        R.style.AscentStyle_Blue, R.style.AscentStyle_Blue_Light -> R.id.blueView
        R.style.AscentStyle_Purple, R.style.AscentStyle_Purple_Light -> R.id.purpleView
        else -> 0
    }

    fun ascentStyleFromId(id: Int): Int = when (id) {
        R.id.autoView -> R.style.AscentStyle_Auto
        R.id.redView -> R.style.AscentStyle_Red
        R.id.orangeView -> R.style.AscentStyle_Orange
        R.id.yellowView -> R.style.AscentStyle_Yellow
        R.id.greenView -> R.style.AscentStyle_Green
        R.id.cyanView -> R.style.AscentStyle_Cyan
        R.id.blueView -> R.style.AscentStyle_Blue
        R.id.purpleView -> R.style.AscentStyle_Purple
        else -> 0
    }

    fun themeStyleOf(index: Int): Int = when (index) {
        Theme.DEFAULT.index -> R.style.ShikimoriAppTheme_Default
        Theme.DARK.index -> R.style.ShikimoriAppTheme_Dark
        Theme.AMOLED.index -> R.style.ShikimoriAppTheme_Amoled
        else -> R.style.ShikimoriAppTheme_Default
    }

    fun themeIndexOf(@StyleRes theme: Int): Int = when (theme) {
        R.style.ShikimoriAppTheme_Default -> Theme.DEFAULT.index
        R.style.ShikimoriAppTheme_Dark -> Theme.DARK.index
        R.style.ShikimoriAppTheme_Amoled -> Theme.AMOLED.index
        else -> -1
    }
}