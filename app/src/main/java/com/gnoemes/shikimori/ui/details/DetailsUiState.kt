package com.gnoemes.shikimori.ui.details

import com.gnoemes.shikimori.entity.common.presentation.DetailsActionType
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentType
import com.gnoemes.shikimori.entity.common.presentation.DetailsHeadItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsInfoItem
import com.gnoemes.shikimori.entity.common.presentation.FrameItem
import com.gnoemes.shikimori.ui.components.DetailsError
import com.gnoemes.shikimori.ui.components.DetailsSection

data class DetailsUiState(
        val loading: Boolean = true,
        val head: DetailsHeadItem? = null,
        val info: DetailsInfoItem? = null,
        val actions: List<DetailsActionType> = emptyList(),
        val description: String? = null,
        val sections: List<DetailsSection> = emptyList(),
        val frameSections: List<DetailsFrameSection> = emptyList(),
        val error: DetailsError? = null,
        val dialog: DetailsDialog? = null,
        val isAnime: Boolean = true
)

data class DetailsFrameSection(
        val type: DetailsContentType,
        val items: List<FrameItem>
)