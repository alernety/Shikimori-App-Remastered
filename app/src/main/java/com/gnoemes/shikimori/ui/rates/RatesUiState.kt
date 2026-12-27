package com.gnoemes.shikimori.ui.rates

import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.RateSwipeAction
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.rates.presentation.RateCategory
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel

data class RatesUiState(
    val type: Type = Type.ANIME,
    val status: RateStatus? = null,
    val categories: List<RateCategory> = emptyList(),
    val rates: List<RateViewModel> = emptyList(),
    val sort: RateSort = RateSort.Id,
    val descending: Boolean = false,
    val sorts: List<Pair<RateSort, String>> = emptyList(),
    val query: String? = null,
    val contentVisible: Boolean = false,
    val needAuth: Boolean = false,
    val emptyRates: Boolean = false,
    val emptySearch: Boolean = false,
    val networkError: Boolean = false,
    val errorMessage: String? = null,
    val taskId: Int? = null,
    val rateId: Long? = null,
    val pinLimitMessage: Boolean = false,
    val pageLoading: Boolean = false,
    val refreshing: Boolean = false,
    val allLoading: Boolean = false,
    val hasMore: Boolean = true,
    val statusDialogRequest: StatusDialogRequest? = null,
    val editRateRequest: EditRateRequest? = null,
    val sortDialogOpen: Boolean = false,
    val drawerOpen: Boolean = false,
    val scrollToTopTick: Int = 0,
    val leftSwipeAction: RateSwipeAction = RateSwipeAction.INCREMENT,
    val rightSwipeAction: RateSwipeAction = RateSwipeAction.CHANGE
)

data class StatusDialogRequest(
    val id: Long,
    val title: String,
    val currentStatus: RateStatus,
    val isAnime: Boolean
)

data class EditRateRequest(
    val title: String,
    val isAnime: Boolean,
    val rate: UserRate
)