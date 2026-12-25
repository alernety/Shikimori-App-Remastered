package com.gnoemes.shikimori.ui.player.web

import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView

interface WebPlayerWindowCallback {
    fun onFullscreenMode()

    fun onNormalMode()
}

class VideoWebChromeClient(
    private val videoContainer: ViewGroup,
    private val windowCallback: WebPlayerWindowCallback,
) : WebChromeClient() {

    private var isVideoFullscreen = false
    private var videoView: View? = null
    private var customViewCallback: CustomViewCallback? = null

    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
        customViewCallback = callback
        videoView = view
        windowCallback.onFullscreenMode()
        videoContainer.addView(
            view,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        videoContainer.visibility = View.VISIBLE
        isVideoFullscreen = true
    }

    override fun onHideCustomView() {
        if (!isVideoFullscreen) return
        val view = videoView ?: return
        videoContainer.removeView(view)
        windowCallback.onNormalMode()
        videoView = null
        customViewCallback?.onCustomViewHidden()
        isVideoFullscreen = false
    }

    fun onBackPressed(): Boolean {
        val wasFullscreen = isVideoFullscreen
        onHideCustomView()
        return wasFullscreen
    }

    override fun onCloseWindow(window: WebView) {
        window.destroy()
        super.onCloseWindow(window)
    }
}