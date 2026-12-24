package com.gnoemes.shikimori.ui.components

import io.reactivex.Single
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

fun <T : Any> Single<T>.asFlow(): Flow<T> = callbackFlow {
    val disposable = subscribe(
            { trySend(it) },
            { close(it) }
    )
    awaitClose { disposable.dispose() }
}