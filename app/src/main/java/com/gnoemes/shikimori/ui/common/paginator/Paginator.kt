package com.gnoemes.shikimori.ui.common.paginator

interface Paginator {
    fun restart()
    fun refresh()
    fun loadNewPage()
    fun release()
}