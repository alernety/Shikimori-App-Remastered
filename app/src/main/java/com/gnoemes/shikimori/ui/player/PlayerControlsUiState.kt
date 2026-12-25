package com.gnoemes.shikimori.ui.player

data class PlayerControlsUiState(
    val controlsVisible: Boolean = false,
    val toolbarVisible: Boolean = false,
    val inAction: Boolean = false,
    val dragText: String? = null,
    val isLocked: Boolean = false,
    val unlockVisible: Boolean = false,
    val forwardVisible: Boolean = false,
    val rewindVisible: Boolean = false,
    val paramText: String? = null,
    val paramIcon: ParamIcon = ParamIcon.NONE,
)

enum class ParamIcon { NONE, BRIGHTNESS, VOLUME }