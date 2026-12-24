package com.gnoemes.shikimori.ui.clubs

data class ClubItem(
    val id: Long,
    val image: String?,
    val name: String,
    val description: String,
    val isCensored: Boolean,
)