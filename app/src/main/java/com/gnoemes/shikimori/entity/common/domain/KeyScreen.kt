package com.gnoemes.shikimori.entity.common.domain

import ru.terrakok.cicerone.Screen

class KeyScreen(key: String, val transitionData: Any? = null) : Screen() {
    init {
        screenKey = key
    }
}
