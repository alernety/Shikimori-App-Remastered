package com.gnoemes.shikimori.ui.character

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterScreen(
        state: CharacterUiState,
        onBack: () -> Unit,
        onContentClicked: (ContentItem) -> KeyScreen?,
        onLinkClicked: (Type, Long) -> KeyScreen?,
        onOpenInBrowser: () -> KeyScreen?,
        onOpenSource: () -> KeyScreen?
) {
    var overflowExpanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
                title = {
                    Text(
                            text = stringResource(R.string.common_character),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = null
                        )
                    }
                },
                actions = {
                    IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier.testTag("overflow_menu")
                    ) {
                        Icon(
                                painter = painterResource(R.drawable.ic_three_dots),
                                contentDescription = null
                        )
                    }
                    DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false }
                    ) {
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_open_in_browser)) },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenInBrowser()
                                }
                        )
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_source)) },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenSource()
                                }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
        )
        Box(
                modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
        ) {
            when {
                state.loading -> DetailsLoading()
                state.error == DetailsError.Network -> DetailsNetworkError()
                state.error != null -> Unit
                else -> CharacterContent(state = state, onContentClicked = onContentClicked, onLinkClicked = onLinkClicked)
            }
        }
    }
}

@Composable
private fun CharacterContent(
        state: CharacterUiState,
        onContentClicked: (ContentItem) -> KeyScreen?,
        onLinkClicked: (Type, Long) -> KeyScreen?
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        DetailsHeadCard(
                image = state.image?.original,
                contentDescription = stringResource(R.string.description_character_image),
                pairs = listOf(
                        stringResource(R.string.on_ru) to state.nameRu,
                        stringResource(R.string.on_jp) to state.nameJp,
                        stringResource(R.string.others) to state.nameAlt
                ),
                job = null
        )
        DescriptionText(content = state.description, onLinkClicked = { type, id -> onLinkClicked(type, id) })
        state.sections.forEach { section ->
            ContentSection(type = section.type, items = section.items, onContentClicked = { onContentClicked(it) })
        }
        Spacer(Modifier.height(20.dp))
    }
}