package com.gnoemes.shikimori.ui.player

class PlayerControlsState(
    private val scheduler: PlayerControlsScheduler,
    private val onChange: () -> Unit = {},
) {

    companion object {
        const val CONTROLLER_HIDE_DELAY = 3500L
        const val UNLOCK_HIDE_DELAY = 2000L
        const val FORWARD_REWIND_HIDE_DELAY = 750L
        const val TAP_DEBOUNCE_MS = 500L
    }

    private var controlsVisible = false
    private var toolbarVisible = false
    private var inAction = false
    private var dragText: String? = null
    private var isLocked = false
    private var unlockVisible = false
    private var forwardVisible = false
    private var rewindVisible = false
    private var paramText: String? = null
    private var paramIcon = ParamIcon.NONE

    private var hideControlsHandle: Any? = null
    private var hideDragHandle: Any? = null
    private var hideUnlockHandle: Any? = null
    private var hideForwardHandle: Any? = null
    private var hideRewindHandle: Any? = null
    private var hideParamHandle: Any? = null
    private var lastTapMills = -TAP_DEBOUNCE_MS * 2
    private var scrubStartPosition = 0L

    fun onRawTap() {
        val now = scheduler.now()
        if (now - lastTapMills > TAP_DEBOUNCE_MS) {
            lastTapMills = now
            toggleControls()
        }
    }

    fun toggleControls() {
        if (controlsVisible && !inAction) hideControls() else if (!inAction) showControls()
    }

    fun showControls() {
        controlsVisible = true
        if (!inAction) {
            toolbarVisible = true
            scheduleHideControls()
        }
        onChange()
    }

    fun hideControls() {
        controlsVisible = false
        if (!inAction) toolbarVisible = false
        onChange()
    }

    fun beginAction() {
        inAction = true
        onChange()
    }

    fun endAction() {
        inAction = false
        scheduleHideControls()
        onChange()
    }

    fun onScrubStart(position: Long) {
        scrubStartPosition = position
        beginAction()
    }

    fun onScrubMove(position: Long) {
        dragText = dragTextFor(scrubStartPosition, position)
        scheduler.removeCallbacks(hideDragHandle)
        hideDragHandle = scheduler.postDelayed(CONTROLLER_HIDE_DELAY) {
            dragText = null
            onChange()
        }
        onChange()
    }

    fun onScrubStop() {
        endAction()
    }

    fun lock() {
        isLocked = true
        onLockedTouch()
    }

    fun unlock() {
        isLocked = false
        unlockVisible = false
        onChange()
    }

    fun onLockedTouch() {
        unlockVisible = true
        hideControls()
        scheduler.removeCallbacks(hideUnlockHandle)
        hideUnlockHandle = scheduler.postDelayed(UNLOCK_HIDE_DELAY) {
            unlockVisible = false
            onChange()
        }
    }

    fun showForward() {
        forwardVisible = true
        scheduler.removeCallbacks(hideForwardHandle)
        hideForwardHandle = scheduler.postDelayed(FORWARD_REWIND_HIDE_DELAY) {
            forwardVisible = false
            onChange()
        }
        onChange()
    }

    fun showRewind() {
        rewindVisible = true
        scheduler.removeCallbacks(hideRewindHandle)
        hideRewindHandle = scheduler.postDelayed(FORWARD_REWIND_HIDE_DELAY) {
            rewindVisible = false
            onChange()
        }
        onChange()
    }

    fun showParamChanges(text: String, icon: ParamIcon) {
        paramText = text
        paramIcon = icon
        onChange()
    }

    fun onScrollEnd() {
        scheduler.removeCallbacks(hideParamHandle)
        hideParamHandle = scheduler.postDelayed(UNLOCK_HIDE_DELAY) {
            paramText = null
            onChange()
        }
    }

    private fun scheduleHideControls() {
        scheduler.removeCallbacks(hideControlsHandle)
        hideControlsHandle = scheduler.postDelayed(CONTROLLER_HIDE_DELAY) {
            if (!inAction) hideControls()
        }
    }

    private fun dragTextFor(previous: Long, position: Long): String {
        val sign = if (previous < position) "+" else "-"
        val total = Math.abs(position - previous) / 1000
        return "$sign ${total / 60}:${(total % 60).toString().padStart(2, '0')}"
    }

    fun snapshot(): PlayerControlsUiState = PlayerControlsUiState(
        controlsVisible = controlsVisible,
        toolbarVisible = toolbarVisible,
        inAction = inAction,
        dragText = dragText,
        isLocked = isLocked,
        unlockVisible = unlockVisible,
        forwardVisible = forwardVisible,
        rewindVisible = rewindVisible,
        paramText = paramText,
        paramIcon = paramIcon,
    )
}