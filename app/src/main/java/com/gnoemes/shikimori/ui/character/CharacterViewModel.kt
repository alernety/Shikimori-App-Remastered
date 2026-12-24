package com.gnoemes.shikimori.ui.character

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.roles.CharacterInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentType
import com.gnoemes.shikimori.entity.roles.domain.CharacterDetails
import com.gnoemes.shikimori.presentation.presenter.common.converter.BBCodesTextProcessor
import com.gnoemes.shikimori.presentation.presenter.common.converter.DetailsContentViewModelConverter
import com.gnoemes.shikimori.ui.components.DetailsNavigation
import com.gnoemes.shikimori.ui.components.DetailsSection
import com.gnoemes.shikimori.ui.components.asFlow
import com.gnoemes.shikimori.ui.components.toDetailsError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class CharacterViewModel @Inject constructor(
        private val interactor: CharacterInteractor,
        private val contentConverter: DetailsContentViewModelConverter,
        private val textProcessor: BBCodesTextProcessor,
        private val analyticInteractor: AnalyticInteractor
) : ViewModel() {

    private val _state = MutableStateFlow(CharacterUiState())
    val state: StateFlow<CharacterUiState> = _state.asStateFlow()

    private var started = false

    fun start(id: Long) {
        if (started) return
        started = true

        interactor.getDetails(id)
                .asFlow()
                .catch { throwable ->
                    _state.update { it.copy(loading = false, error = throwable.toDetailsError()) }
                }
                .onEach { render(it) }
                .launchIn(viewModelScope)
    }

    private fun render(t: CharacterDetails) {
        _state.update {
            it.copy(
                    loading = false,
                    image = t.image,
                    nameRu = t.nameRu,
                    nameJp = t.nameJp,
                    nameAlt = t.nameAlt,
                    description = t.description?.let { textProcessor.process(it) },
                    descriptionSource = t.descriptionSource,
                    url = t.url,
                    sections = listOf(
                            section(DetailsContentType.SEYUS, contentConverter.apply(t.seyu)),
                            section(DetailsContentType.ANIMES, contentConverter.apply(t.animes)),
                            section(DetailsContentType.MANGAS, contentConverter.apply(t.mangas))
                    ),
                    error = null
            )
        }
    }

    private fun section(type: DetailsContentType, content: DetailsContentItem) =
            DetailsSection(type, content.items.filterIsInstance<ContentItem>())

    fun onContentClicked(item: ContentItem): KeyScreen? =
            navigate(DetailsNavigation.contentNavigation(item))

    fun onContentClicked(type: Type, id: Long): KeyScreen? =
            navigate(DetailsNavigation.contentNavigation(type, id))

    fun onOpenInBrowser(): KeyScreen? {
        val url = _state.value.url ?: return null
        return navigate(DetailsNavigation.webNavigation(url))
    }

    fun onOpenSource(): KeyScreen? {
        val source = _state.value.descriptionSource?.takeIf { it.isNotBlank() } ?: return null
        return navigate(DetailsNavigation.webNavigation(source))
    }

    private fun navigate(navigation: Pair<AnalyticEvent, KeyScreen>?): KeyScreen? {
        navigation ?: return null
        analyticInteractor.logEvent(navigation.first)
        return navigation.second
    }
}