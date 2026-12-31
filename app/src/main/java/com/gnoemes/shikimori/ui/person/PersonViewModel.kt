package com.gnoemes.shikimori.ui.person

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.roles.PersonInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.ui.common.ActivityRequest
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentType
import com.gnoemes.shikimori.entity.roles.domain.PersonDetails
import com.gnoemes.shikimori.presentation.presenter.common.converter.DetailsContentViewModelConverter
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.contentEvent
import com.gnoemes.shikimori.ui.components.DetailsSection
import com.gnoemes.shikimori.ui.components.asFlow
import com.gnoemes.shikimori.ui.components.toDetailsError
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import org.joda.time.DateTime
import org.joda.time.Years
import javax.inject.Inject

@HiltViewModel
class PersonViewModel @Inject constructor(
        private val interactor: PersonInteractor,
        private val contentConverter: DetailsContentViewModelConverter,
        private val dateTimeConverter: DateTimeConverter,
        private val analyticInteractor: AnalyticInteractor
) : ViewModel() {

    private val _state = MutableStateFlow(PersonUiState())
    val state: StateFlow<PersonUiState> = _state.asStateFlow()

    private val _events = Channel<NavigationEvent>(Channel.UNLIMITED)
    val events: Channel<NavigationEvent> = _events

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

    private fun render(t: PersonDetails) {
        _state.update {
            it.copy(
                    loading = false,
                    image = t.image,
                    name = t.name,
                    nameJp = t.nameJp,
                    birthday = convertBirthDay(t.birthDay),
                    jobTitle = t.jobTitle,
                    description = convertRoles(t.roles),
                    url = t.url,
                    sections = listOf(
                            section(DetailsContentType.CHARACTERS, contentConverter.apply(t.characters)),
                            section(DetailsContentType.WORKS, contentConverter.apply(t.works))
                    ),
                    error = null
            )
        }
    }

    private fun section(type: DetailsContentType, content: DetailsContentItem) =
            DetailsSection(type, content.items.filterIsInstance<ContentItem>())

    private fun convertRoles(roles: List<List<String?>?>): String? {
        if (roles.isEmpty()) return null

        val builder = StringBuilder()
        roles.forEach { role ->
            var first = true
            role?.forEach {
                if (!it.isNullOrBlank()) {
                    builder.append(it)
                    if (first) builder.append(": ") else builder.append("<br>")
                    first = false
                }
            }
        }

        return builder.toString()
    }

    private fun convertBirthDay(birthDay: DateTime?): String? {
        val date = dateTimeConverter.convertToFullHumanDateString(birthDay) ?: return null
        val years = Years.yearsBetween(birthDay, DateTime.now()).years
        return "$date ($years)"
    }

    fun onContentClicked(item: ContentItem) {
        navigate(contentEvent(item.entityType, item.entityId))
    }

    fun onContentClicked(type: Type, id: Long) {
        navigate(contentEvent(type, id))
    }

    fun onOpenInBrowser() {
        val url = _state.value.url ?: return
        analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_WEB)
        _events.trySend(NavigationEvent.OpenActivity(ActivityRequest.Web(url)))
    }

    private fun navigate(navigation: Pair<AnalyticEvent, NavigationEvent>?) {
        navigation ?: return
        analyticInteractor.logEvent(navigation.first)
        _events.trySend(navigation.second)
    }
}