package com.gnoemes.shikimori

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import com.gnoemes.shikimori.data.local.services.impl.PendingMuxDrainer
import com.gnoemes.shikimori.di.app.component.DaggerAppComponent
import dagger.android.*
import io.reactivex.exceptions.UndeliverableException
import io.reactivex.plugins.RxJavaPlugins
import net.danlew.android.joda.JodaTimeAndroid
import java.io.IOException
import javax.inject.Inject
import kotlin.concurrent.thread

class App : Application(), HasAndroidInjector {

    @Inject
    lateinit var androidInjector: DispatchingAndroidInjector<Any>

    override fun onCreate() {
        super.onCreate()
        RxJavaPlugins.setErrorHandler(::logUndeliverable)
        JodaTimeAndroid.init(this)
        AppCompatDelegate.setCompatVectorFromResourcesEnabled(true)
        DaggerAppComponent.builder().create(this).inject(this)
        thread(name = "pending-mux-drain") { PendingMuxDrainer.drain(this) }
    }

    override fun androidInjector(): AndroidInjector<Any> = androidInjector
}

/**
 * RxJava sends an error here when its subscriber is already gone. That happens routinely in
 * this app: `BaseNavigationPresenter.onDestroy` clears its `CompositeDisposable` while parses are
 * still in flight, so leaving a screen mid-parse orphans the error. With no handler installed
 * RxJava rethrows it on the scheduler thread and the **process dies** - which is why a
 * third-party site changing its html could take the whole app down.
 *
 * Nothing is rethrown here. That is a deliberate departure from RxJava's own recommended
 * handler, which rethrows `NullPointerException` as "likely a bug in the application": in this
 * app the commonest undeliverable NPE is a parser returning null into `map` because a site
 * changed, which is precisely the case this exists to survive.
 *
 * This only affects errors that could **not** be delivered. An error arriving while its screen
 * is alive still goes to `BaseNetworkPresenter.processErrors` and is shown to the user as
 * before - this changes nothing there.
 *
 * Runs on arbitrary threads, so it must only log: no ui, no navigation.
 */
internal fun logUndeliverable(error: Throwable) {
    when (val cause = (error as? UndeliverableException)?.cause ?: error) {
        //expected when a subscription is disposed mid-flight and the socket closes under it
        is IOException, is InterruptedException -> Log.d(TAG_RX, "dropped after dispose: $cause")
        //a parser giving up, or a real bug. Either way it must not kill the app - but be loud,
        //because with the crash gone this log line is the only trace left.
        else -> Log.e(TAG_RX, "undeliverable error, dropped", cause)
    }
}

private const val TAG_RX = "RxUndeliverable"
