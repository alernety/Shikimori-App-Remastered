package com.gnoemes.shikimori.ui.character

import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.ui.components.DetailsError
import com.gnoemes.shikimori.ui.components.DetailsSection

data class CharacterUiState(
        val loading: Boolean = true,
        val image: Image? = null,
        val nameRu: String? = null,
        val nameJp: String? = null,
        val nameAlt: String? = null,
        val description: String? = null,
        val descriptionSource: String? = null,
        val sections: List<DetailsSection> = emptyList(),
        val url: String? = null,
        val error: DetailsError? = null
)