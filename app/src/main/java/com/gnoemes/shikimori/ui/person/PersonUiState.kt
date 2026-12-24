package com.gnoemes.shikimori.ui.person

import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.ui.components.DetailsError
import com.gnoemes.shikimori.ui.components.DetailsSection

data class PersonUiState(
        val loading: Boolean = true,
        val image: Image? = null,
        val name: String? = null,
        val nameJp: String? = null,
        val birthday: String? = null,
        val jobTitle: String? = null,
        val description: String? = null,
        val sections: List<DetailsSection> = emptyList(),
        val url: String? = null,
        val error: DetailsError? = null
)