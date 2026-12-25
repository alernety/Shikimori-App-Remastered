package com.gnoemes.shikimori.ui.player

interface PlayerCommands {
    fun togglePlayPause()
    fun loadNextEpisode()
    fun loadPrevEpisode()
    fun lock()
    fun unlock()
    fun enterPip()
    fun toggleOrientation()
    fun changePlaySpeed(index: Int)
    fun selectResolution(quality: String)
}

interface PlayerGestureEvents {
    fun onSingleTap()
    fun onDoubleTap(xFraction: Float)
    fun onLongPress(xFraction: Float)
    fun onDragStart()
    fun onVerticalDrag(deltaY: Float, xFraction: Float)
    fun onHorizontalDrag(deltaX: Float, xFraction: Float)
    fun onDragEnd()
}