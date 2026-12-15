package com.gnoemes.shikimori.utils.images

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.gnoemes.shikimori.data.graphql.AnimeListQuery
import com.gnoemes.shikimori.data.graphql.CharacterListQuery
import com.gnoemes.shikimori.data.graphql.MangaListQuery
import com.gnoemes.shikimori.data.graphql.PersonListQuery
import com.gnoemes.shikimori.data.graphql.rxQuery
import com.gnoemes.shikimori.utils.appendHostIfNeed
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.schedulers.Schedulers
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageQueryBatcher @Inject constructor(
    private val apolloClient: ApolloClient
) {

    private val TAG = "ImageQueryBatcher"

    private val cache = HashMap<Pair<String, Long>, String?>()

    private val failedItems = mutableMapOf<String, MutableMap<Long, MutableList<(String?) -> Unit>>>()

    private val retryDelays = mutableMapOf<String, Long>()

    private val retryScheduled = mutableMapOf<String, Boolean>()

    private val INITIAL_RETRY_DELAY = 2_000L
    private val MAX_RETRY_DELAY = 60_000L

    private val pending = mutableMapOf<String, MutableMap<Long, MutableList<(String?) -> Unit>>>()

    private val handler = Handler(Looper.getMainLooper())

    private var batchScheduled: Boolean = false

    private val disposables = CompositeDisposable()

    fun resolve(entityType: String, entityId: Long, onComplete: (String?) -> Unit) {
        val key = Pair(entityType, entityId)
        if (cache.containsKey(key)) {
            val cached = cache[key]
            onComplete(cached)
            return
        }

        pending
            .getOrPut(entityType) { mutableMapOf() }
            .getOrPut(entityId) { mutableListOf() }
            .add(onComplete)

        scheduleBatch()
    }

    fun dispose() {
        disposables.clear()
        batchScheduled = false
        for ((_, idMap) in pending) {
            for ((_, callbacks) in idMap) {
                for (cb in callbacks) cb(null)
            }
        }
        pending.clear()
        failedItems.clear()
        retryScheduled.clear()
        retryDelays.clear()
    }

    private fun scheduleBatch() {
        if (!batchScheduled) {
            batchScheduled = true
            handler.postDelayed({
                batchScheduled = false
                fireBatches()
            }, 16L)
        }
    }

    private fun fireBatches() {
        for ((entityType, idMap) in failedItems) {
            val target = pending.getOrPut(entityType) { mutableMapOf() }
            for ((entityId, callbacks) in idMap) {
                target.getOrPut(entityId) { mutableListOf() }.addAll(callbacks)
            }
        }
        failedItems.clear()

        val snapshot = pending.toMap()
        pending.clear()

        for ((entityType, idMap) in snapshot) {
            when (entityType) {
                "anime" -> fireAnimeBatch(idMap)
                "manga" -> fireMangaBatch(idMap)
                "character" -> fireCharacterBatch(idMap)
                "person" -> firePersonBatch(idMap)
            }
        }
    }

    private fun scheduleRetry(
        entityType: String,
        idMap: Map<Long, MutableList<(String?) -> Unit>>
    ) {
        val target = failedItems.getOrPut(entityType) { mutableMapOf() }
        for ((entityId, callbacks) in idMap) {
            target.getOrPut(entityId) { mutableListOf() }.addAll(callbacks)
        }

        if (retryScheduled[entityType] != true) {
            retryScheduled[entityType] = true
            val delay = retryDelays.getOrDefault(entityType, INITIAL_RETRY_DELAY)
            retryDelays[entityType] = minOf(delay * 2, MAX_RETRY_DELAY)

            handler.postDelayed({
                retryScheduled[entityType] = false
                fireBatches()
            }, delay)
        }
    }

    private fun fireAnimeBatch(idMap: Map<Long, MutableList<(String?) -> Unit>>) {
        val ids = idMap.keys.joinToString(",")
        val disposable = apolloClient.rxQuery(
            AnimeListQuery(
                ids = Optional.presentIfNotNull(ids),
                limit = Optional.presentIfNotNull(50)
            )
        )
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { data ->
                    retryDelays.remove("anime")
                    for ((entityId, callbacks) in idMap) {
                        val targetId = entityId.toString()
                        val url = data.animes
                            .firstOrNull { it.id == targetId }
                            ?.poster?.mainUrl?.appendHostIfNeed()
                        cache[Pair("anime", entityId)] = url
                        for (cb in callbacks) cb(url)
                    }
                },
                { throwable ->
                    Log.e(TAG, "Failed to resolve anime batch (ids=$ids)", throwable)
                    scheduleRetry("anime", idMap)
                    for ((_, callbacks) in idMap) {
                        for (cb in callbacks) cb(null)
                    }
                }
            )
        disposables.add(disposable)
    }

    private fun fireMangaBatch(idMap: Map<Long, MutableList<(String?) -> Unit>>) {
        val ids = idMap.keys.joinToString(",")
        val disposable = apolloClient.rxQuery(
            MangaListQuery(
                ids = Optional.presentIfNotNull(ids),
                limit = Optional.presentIfNotNull(50)
            )
        )
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { data ->
                    retryDelays.remove("manga")
                    for ((entityId, callbacks) in idMap) {
                        val targetId = entityId.toString()
                        val url = data.mangas
                            .firstOrNull { it.id == targetId }
                            ?.poster?.mainUrl?.appendHostIfNeed()
                        cache[Pair("manga", entityId)] = url
                        for (cb in callbacks) cb(url)
                    }
                },
                { throwable ->
                    Log.e(TAG, "Failed to resolve manga batch (ids=$ids)", throwable)
                    scheduleRetry("manga", idMap)
                    for ((_, callbacks) in idMap) {
                        for (cb in callbacks) cb(null)
                    }
                }
            )
        disposables.add(disposable)
    }

    private fun fireCharacterBatch(idMap: Map<Long, MutableList<(String?) -> Unit>>) {
        val ids = idMap.keys.joinToString(",")
        val disposable = apolloClient.rxQuery(
            CharacterListQuery(
                ids = Optional.presentIfNotNull(ids),
                limit = Optional.presentIfNotNull(50)
            )
        )
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { data ->
                    retryDelays.remove("character")
                    for ((entityId, callbacks) in idMap) {
                        val targetId = entityId.toString()
                        val url = data.characters
                            .firstOrNull { it.id == targetId }
                            ?.poster?.mainUrl?.appendHostIfNeed()
                        cache[Pair("character", entityId)] = url
                        for (cb in callbacks) cb(url)
                    }
                },
                { throwable ->
                    Log.e(TAG, "Failed to resolve character batch (ids=$ids)", throwable)
                    scheduleRetry("character", idMap)
                    for ((_, callbacks) in idMap) {
                        for (cb in callbacks) cb(null)
                    }
                }
            )
        disposables.add(disposable)
    }

    private fun firePersonBatch(idMap: Map<Long, MutableList<(String?) -> Unit>>) {
        val ids = idMap.keys.map { it.toString() }
        val disposable = apolloClient.rxQuery(
            PersonListQuery(
                ids = Optional.presentIfNotNull(ids),
                limit = Optional.presentIfNotNull(50)
            )
        )
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { data ->
                    retryDelays.remove("person")
                    for ((entityId, callbacks) in idMap) {
                        val targetId = entityId.toString()
                        val url = data.people
                            .firstOrNull { it.id == targetId }
                            ?.poster?.mainUrl?.appendHostIfNeed()
                        cache[Pair("person", entityId)] = url
                        for (cb in callbacks) cb(url)
                    }
                },
                { throwable ->
                    Log.e(TAG, "Failed to resolve person batch (ids=$ids)", throwable)
                    scheduleRetry("person", idMap)
                    for ((_, callbacks) in idMap) {
                        for (cb in callbacks) cb(null)
                    }
                }
            )
        disposables.add(disposable)
    }
}
