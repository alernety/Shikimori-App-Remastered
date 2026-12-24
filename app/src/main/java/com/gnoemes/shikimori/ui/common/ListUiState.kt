package com.gnoemes.shikimori.ui.common

import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException

sealed interface ListUiState<out T> {

    data object Loading : ListUiState<Nothing>

    data class Content<T>(val items: List<T>) : ListUiState<T>

    data class Failure(val message: String, val showNetworkView: Boolean) : ListUiState<Nothing>
}

fun Throwable.toListFailure(): ListUiState.Failure = when ((this as? BaseException)?.tag) {
    NetworkException.TAG -> ListUiState.Failure(message.orEmpty(), showNetworkView = true)
    ServiceCodeException.TAG -> ListUiState.Failure(
        "HTTP error ${(this as ServiceCodeException).serviceCode}",
        showNetworkView = true,
    )
    else -> ListUiState.Failure("Something went wrong", showNetworkView = false)
}