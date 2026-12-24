package com.gnoemes.shikimori.ui.components

import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException

sealed class DetailsError {

    data object Network : DetailsError()

    data object Generic : DetailsError()
}

fun Throwable.toDetailsError(): DetailsError = when ((this as? BaseException)?.tag) {
    NetworkException.TAG, ServiceCodeException.TAG -> DetailsError.Network
    else -> DetailsError.Generic
}