package com.gnoemes.shikimori.ui.userhistory

import com.gnoemes.shikimori.entity.user.presentation.UserHistoryViewModel

sealed interface UserHistoryUiState {

    data object Loading : UserHistoryUiState

    data class Content(val rows: List<HistoryRow>, val loadingMore: Boolean = false) : UserHistoryUiState

    data object Empty : UserHistoryUiState

    data class Failure(val message: String, val showNetworkView: Boolean) : UserHistoryUiState
}

sealed interface HistoryRow {

    data class Header(val date: String) : HistoryRow

    data class Entry(val item: UserHistoryViewModel) : HistoryRow
}