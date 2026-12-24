package com.gnoemes.shikimori.ui.person

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.ui.components.ContentSection
import com.gnoemes.shikimori.ui.components.DescriptionText
import com.gnoemes.shikimori.ui.components.DetailsError
import com.gnoemes.shikimori.ui.components.DetailsHeadCard
import com.gnoemes.shikimori.ui.components.DetailsLoading
import com.gnoemes.shikimori.ui.components.DetailsNetworkError

@Composable
fun PersonScreen(
        state: PersonUiState,
        onContentClicked: (ContentItem) -> KeyScreen?,
        onLinkClicked: (Type, Long) -> KeyScreen?
) {
    when {
        state.loading -> DetailsLoading()
        state.error == DetailsError.Network -> DetailsNetworkError()
        state.error != null -> Unit
        else -> PersonContent(state = state, onContentClicked = onContentClicked, onLinkClicked = onLinkClicked)
    }
}

@Composable
private fun PersonContent(
        state: PersonUiState,
        onContentClicked: (ContentItem) -> KeyScreen?,
        onLinkClicked: (Type, Long) -> KeyScreen?
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        DetailsHeadCard(
                image = state.image?.original,
                contentDescription = stringResource(R.string.description_character_image),
                pairs = listOf(
                        stringResource(R.string.on_eng) to state.name,
                        stringResource(R.string.on_jp) to state.nameJp,
                        stringResource(R.string.person_birthday) to state.birthday
                ),
                job = state.jobTitle
        )
        DescriptionText(content = state.description, onLinkClicked = { type, id -> onLinkClicked(type, id) })
        state.sections.forEach { section ->
            ContentSection(type = section.type, items = section.items, onContentClicked = { onContentClicked(it) })
        }
        Spacer(Modifier.height(20.dp))
    }
}