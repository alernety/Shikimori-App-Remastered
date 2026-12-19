package com.gnoemes.shikimori.utils

import com.gnoemes.shikimori.presentation.view.base.activity.BaseView
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("appendLoadingLogic")
class AppendLoadingLogicTest {

    private val view: BaseView = mockk(relaxed = true)

    @BeforeEach
    fun setUp() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setNewThreadSchedulerHandler { Schedulers.trampoline() }
    }

    @AfterEach
    fun tearDown() {
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    fun `a failed request restores content instead of leaving the screen blank`() {
        Single.error<Int>(IllegalStateException("boom")).appendLoadingLogic(view).test()

        verifyOrder {
            view.showContent(false)
            view.showContent(true)
        }
    }

    @Test
    fun `a successful request keeps content visible`() {
        Single.just(1).appendLoadingLogic(view).test()

        verify(exactly = 1) { view.showContent(true) }
        verify(exactly = 1) { view.showContent(false) }
    }
}