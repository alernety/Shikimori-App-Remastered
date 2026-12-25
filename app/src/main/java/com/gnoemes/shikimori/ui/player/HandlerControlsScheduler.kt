package com.gnoemes.shikimori.ui.player

import android.os.Handler
import android.os.Looper
import android.os.SystemClock

class HandlerControlsScheduler : PlayerControlsScheduler {

    private val handler = Handler(Looper.getMainLooper())

    override fun now(): Long = SystemClock.uptimeMillis()

    override fun postDelayed(delayMs: Long, action: () -> Unit): Any {
        val runnable = Runnable { action() }
        handler.postDelayed(runnable, delayMs)
        return runnable
    }

    override fun removeCallbacks(handle: Any?) {
        (handle as? Runnable)?.let { handler.removeCallbacks(it) }
    }
}