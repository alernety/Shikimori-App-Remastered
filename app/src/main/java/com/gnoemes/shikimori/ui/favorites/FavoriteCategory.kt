package com.gnoemes.shikimori.ui.favorites

import com.gnoemes.shikimori.entity.user.domain.FavoriteType

data class FavoriteCategoryItem(
    val id: Long,
    val image: String?,
)

data class FavoriteCategory(
    val type: FavoriteType,
    val items: List<FavoriteCategoryItem>,
)