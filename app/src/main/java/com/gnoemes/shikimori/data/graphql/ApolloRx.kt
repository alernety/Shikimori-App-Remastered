package com.gnoemes.shikimori.data.graphql

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Mutation
import com.apollographql.apollo.api.Query
import io.reactivex.Completable
import io.reactivex.Single
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch


fun <D : Query.Data> ApolloClient.rxQuery(query: Query<D>): Single<D> {
    return Single.create { emitter ->
        val job = CoroutineScope(Dispatchers.IO).launch {
            try {
                val response: ApolloResponse<D> = this@rxQuery.query(query).execute()
                val data = response.data
                if (data != null) {
                    emitter.onSuccess(data)
                } else {
                    emitter.onError(NoSuchElementException("No data was found"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!emitter.isDisposed) {
                    emitter.onError(e)
                }
            }
        }

        emitter.setDisposable(
            object : Disposable {
                override fun dispose() {
                    job.cancel()
                }

                override fun isDisposed(): Boolean = job.isCancelled
            }
        )
    }
}

fun ApolloClient.rxMutation(mutation: Mutation<*>): Completable {
    return Completable.create { emitter ->
        val job = CoroutineScope(Dispatchers.IO).launch {
            try {
                this@rxMutation.mutation(mutation).execute()
                emitter.onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!emitter.isDisposed) {
                    emitter.onError(e)
                }
            }
        }

        emitter.setDisposable(
            object : Disposable {
                override fun dispose() {
                    job.cancel()
                }

                override fun isDisposed(): Boolean = job.isCancelled
            }
        )
    }
}
