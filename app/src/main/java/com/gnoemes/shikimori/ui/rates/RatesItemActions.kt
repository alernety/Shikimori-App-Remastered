package com.gnoemes.shikimori.ui.rates

import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.Task
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.PinnedRate
import com.gnoemes.shikimori.entity.rates.domain.Rate
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.RateSwipeAction
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel
import com.gnoemes.shikimori.entity.series.domain.TranslationSetting
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.utils.nullIfEmpty
import io.reactivex.Completable
import io.reactivex.Single
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.functions.BiFunction

internal fun RatesStateHolder.onRateSwiped(rate: RateViewModel, toLeft: Boolean) {
    val action = if (toLeft) settingsSource.rateSwipeToLeftAction else settingsSource.rateSwipeToRightAction
    onRateSwipeAction(rate, action)
}

internal fun RatesStateHolder.onRateSwipeAction(rate: RateViewModel, action: RateSwipeAction) {
    val rateItem = items.find { it.id == rate.id }
    if (rateItem != null) {
        when (action) {
            RateSwipeAction.INCREMENT -> onIncrementRate(rateItem)
            RateSwipeAction.ON_HOLD -> onChangeRateStatus(rateItem.id, RateStatus.ON_HOLD)
            RateSwipeAction.DROP -> onChangeRateStatus(rateItem.id, RateStatus.DROPPED)
            RateSwipeAction.CHANGE -> onShowStatusDialog(rate)
            else -> Unit
        }
    }
}

internal fun RatesStateHolder.onShowStatusDialog(rate: RateViewModel) {
    setState { copy(statusDialogRequest = StatusDialogRequest(rate.id, rate.name, rate.rawRate.status, rate.type == Type.ANIME)) }
    localRefresh()
}

internal fun RatesStateHolder.onIncrementRate(rate: Rate) {
    ratesInteractor.increment(rate.id)
            .subscribe({ onRefresh() }, this::processErrors)
            .addToDisposables()
}

internal fun RatesStateHolder.onPinOrderChanged(rate: RateViewModel, newOrder: Int) {
    pinInteractor.addPinnedRate(PinnedRate(rate.contentId, rate.type, rateStatus!!, newOrder))
            .subscribe({}, this::processErrors)
            .addToDisposables()
}

internal fun RatesStateHolder.onPinRate(rate: RateViewModel) {
    if (rate.isPinned) pinInteractor.removePinnedRate(rate.contentId)
            .subscribe({ localRefresh() }, this::processErrors)
            .addToDisposables()
    else {
        if (pinnedRates >= Constants.MAX_PINNED_RATES) setState { copy(pinLimitMessage = true) }
        else pinInteractor.addPinnedRate(PinnedRate(rate.contentId, type, rateStatus!!, if (pinnedRates == 0) 0 else pinnedRates - 1))
                .subscribe({ localRefresh() }, this::processErrors)
                .addToDisposables()
    }
}

internal fun RatesStateHolder.onOpenRandom() {
    val item = items.shuffled().firstOrNull()
    if (item != null) {
        if (item.anime != null) navigator.openContent(Type.ANIME, item.anime.id)
        else if (item.manga != null) navigator.openContent(Type.MANGA, item.manga.id)
    } else setState { copy(errorMessage = resourceProvider.emptyMessage) }
}

internal fun RatesStateHolder.onEditRate(rate: RateViewModel) {
    val userRate = getUserRate(rate.rawRate)
    setState { copy(editRateRequest = EditRateRequest(rate.name, rate.type == Type.ANIME, userRate)) }
    navigator.logEvent(AnalyticEvent.RATE_DIALOG)
}

internal fun RatesStateHolder.getUserRate(rate: Rate?) = UserRate(
        id = rate?.id,
        targetId = rate?.anime?.id ?: rate?.manga?.id,
        targetType = type,
        score = rate?.score?.toDouble(),
        status = rateStatus,
        userId = userId,
        episodes = rate?.episodes,
        chapters = rate?.chapters,
        text = rate?.text
)

internal fun RatesStateHolder.onWatchOnline(rateId: Long) {
    val rateItem = items.find { it.id == rateId }
    rateItem?.let { rate ->
        val animeId = rate.anime?.id ?: return
        Single.zip(
                seriesInteractor.getWatchedEpisodesCount(animeId),
                seriesInteractor.getFirstNotWatchedEpisodeIndex(animeId),
                BiFunction { watched: Int, index: Int -> Pair(watched, index) }
        ).map { info ->
            if (info.second <= rate.episodes!!)
                if (info.first < rate.episodes)
                    if (rate.anime.episodesAired != 0 && (rate.episodes + 1 > rate.anime.episodesAired && rate.episodes + 1 > rate.anime.episodes)) rate.anime.episodes
                    else rate.episodes + 1
                else info.second
            else if (info.second > rate.anime.episodes && rate.anime.episodes != 0) rate.anime.episodes
            else if (info.first > rate.episodes) rate.episodes + 1
            else info.second
        }
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe({ checkRateWatchProgress(rate, it) }, this::processErrors)
                .addToDisposables()
    }
}

internal fun RatesStateHolder.checkRateWatchProgress(rate: Rate, progress: Int) {
    val animeId = rate.anime?.id ?: return
    seriesInteractor.getTranslationSettings(animeId)
            .flatMap { ratesInteractor.getRate(rate.id).ignoreElement().andThen(Single.just(it)) }
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe({ watchOnlineOrOpenList(rate, it, progress) }, this::processErrors)
            .addToDisposables()
}

internal fun RatesStateHolder.watchOnlineOrOpenList(rate: Rate, settings: TranslationSetting, progress: Int) {
    val anime = rate.anime ?: return
    val name =
            if (settingsSource.isRussianNaming) anime.nameRu.nullIfEmpty() ?: anime.name
            else anime.name
    val episodesAired = if (anime.status == Status.RELEASED) anime.episodes else anime.episodesAired
    val navigationData = SeriesNavigationData(settings.animeId, anime.image, name, anime.name, rate.id, episodesAired, progress)
    navigator.openSeries(navigationData)
}

internal fun RatesStateHolder.onChangeRateStatus(id: Long, newStatus: RateStatus) {
    val item = items.find { it.id == id }
    if (item != null) {
        if (item.status == newStatus) {
            localRefresh()
            return
        }

        val task = Task {
            subscribeAndRefresh(ratesInteractor.changeRateStatus(id, newStatus), id)
            navigator.logEvent(AnalyticEvent.RATE_DROP_MENU)
        }
        taskInteractor.newTask(task)
                .observeOn(AndroidSchedulers.mainThread())
                .doOnNext { setState { copy(errorMessage = rateResourceProvider.getChangeRateStatusMessage(item.type, newStatus), taskId = it, rateId = item.id) } }
                .subscribe({ removeFromListAndRefresh(item) }, this::processErrors)
                .addToDisposables()
    }
}

internal fun RatesStateHolder.onDeleteRate(id: Long) {
    val item = items.find { it.id == id }
    if (item != null) {
        val task = Task {
            subscribeAndRefresh(ratesInteractor.deleteRate(id), id)
        }
        taskInteractor.newTask(task)
                .observeOn(AndroidSchedulers.mainThread())
                .doOnNext { setState { copy(errorMessage = rateResourceProvider.getDeleteRateMessage(item.type), taskId = it, rateId = item.id) } }
                .subscribe({ removeFromListAndRefresh(item) }, this::processErrors)
                .addToDisposables()
    }
}

internal fun RatesStateHolder.onUpdateRate(rate: UserRate) {
    subscribeAndRefresh(ratesInteractor.updateRate(rate), rate.id!!)
}

internal fun RatesStateHolder.onTaskCanceled(taskId: Int, rateId: Long) {
    localRemovedItems.remove(rateId)

    taskInteractor.cancelTask(taskId)
            .subscribe(this::onRefresh, this::processErrors)
            .addToDisposables()
}

internal fun RatesStateHolder.subscribeAndRefresh(completable: Completable, id: Long) {
    completable.andThen(changesInteractor.sendRateChanges(id))
            .observeOn(AndroidSchedulers.mainThread())
            .doOnComplete { loadUserOrCategories() }
            .subscribe(this::onRefresh, this::processErrors)
            .addToDisposables()
}