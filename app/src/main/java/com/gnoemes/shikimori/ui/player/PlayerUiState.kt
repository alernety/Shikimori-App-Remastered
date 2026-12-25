package com.gnoemes.shikimori.ui.player

data class PlayerUiState(
    val title: String = "",
    val episodeNumber: Int = 0,
    val resolutions: List<String> = emptyList(),
    val selectedResolution: Int = 0,
    val speedIndex: Int = 2,
    val nextEnabled: Boolean = false,
    val prevEnabled: Boolean = false,
    val isPlaying: Boolean = false,
    val hasPip: Boolean = false,
    val forwardRewindLabel: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)