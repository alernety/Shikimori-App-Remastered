package com.gnoemes.shikimori.ui.components

import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentType

data class DetailsSection(
        val type: DetailsContentType,
        val items: List<ContentItem>
)