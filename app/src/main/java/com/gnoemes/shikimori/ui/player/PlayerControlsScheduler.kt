package com.gnoemes.shikimori.ui.player

interface PlayerControlsScheduler {
    fun now(): Long

    fun postDelayed(delayMs: Long, action: () -> Unit): Any

    fun removeCallbacks(handle: Any?)
}