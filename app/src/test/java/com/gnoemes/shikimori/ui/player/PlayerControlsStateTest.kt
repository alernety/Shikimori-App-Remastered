package com.gnoemes.shikimori.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControlsStateTest {

    @Test
    fun `second tap within 500ms is ignored`() {
        val scheduler = FakeControlsScheduler()
        val state = PlayerControlsState(scheduler)

        state.onRawTap()
        assertTrue(state.snapshot().controlsVisible)

        scheduler.advance(400)
        state.onRawTap()
        assertTrue(state.snapshot().controlsVisible)

        scheduler.advance(200)
        state.onRawTap()
        assertFalse(state.snapshot().controlsVisible)
    }

    @Test
    fun `controls hide automatically after 3500ms`() {
        val scheduler = FakeControlsScheduler()
        val state = PlayerControlsState(scheduler)

        state.onRawTap()
        assertTrue(state.snapshot().controlsVisible)

        scheduler.advance(3499)
        assertTrue(state.snapshot().controlsVisible)

        scheduler.advance(1)
        assertFalse(state.snapshot().controlsVisible)
    }

    @Test
    fun `scrubbing holds controls open and shows the drag offset`() {
        val scheduler = FakeControlsScheduler()
        val state = PlayerControlsState(scheduler)
        state.onRawTap()

        state.onScrubStart(10_000)
        state.onScrubMove(13_000)
        assertTrue(state.snapshot().inAction)
        assertEquals("+ 0:03", state.snapshot().dragText)

        scheduler.advance(3600)
        assertTrue(state.snapshot().controlsVisible)
        assertNull(state.snapshot().dragText)

        state.onScrubStop()
        assertFalse(state.snapshot().inAction)

        scheduler.advance(3500)
        assertFalse(state.snapshot().controlsVisible)
    }

    @Test
    fun `an open spinner holds controls and ignores taps until closed`() {
        val scheduler = FakeControlsScheduler()
        val state = PlayerControlsState(scheduler)
        state.onRawTap()

        state.beginAction()
        assertTrue(state.snapshot().inAction)

        scheduler.advance(4000)
        assertTrue(state.snapshot().controlsVisible)

        state.onRawTap()
        assertTrue(state.snapshot().controlsVisible)

        state.endAction()
        assertFalse(state.snapshot().inAction)

        scheduler.advance(3500)
        assertFalse(state.snapshot().controlsVisible)
    }

    @Test
    fun `lock hides controls and shows an unlock overlay for 2000ms`() {
        val scheduler = FakeControlsScheduler()
        val state = PlayerControlsState(scheduler)
        state.onRawTap()

        state.lock()
        assertTrue(state.snapshot().isLocked)
        assertTrue(state.snapshot().unlockVisible)
        assertFalse(state.snapshot().controlsVisible)

        scheduler.advance(2000)
        assertTrue(state.snapshot().isLocked)
        assertFalse(state.snapshot().unlockVisible)

        state.onLockedTouch()
        assertTrue(state.snapshot().unlockVisible)

        state.unlock()
        assertFalse(state.snapshot().isLocked)
        assertFalse(state.snapshot().unlockVisible)
    }

    @Test
    fun `forward and rewind flashes hide after 750ms`() {
        val scheduler = FakeControlsScheduler()
        val state = PlayerControlsState(scheduler)

        state.showForward()
        state.showRewind()
        assertTrue(state.snapshot().forwardVisible)
        assertTrue(state.snapshot().rewindVisible)

        scheduler.advance(750)
        assertFalse(state.snapshot().forwardVisible)
        assertFalse(state.snapshot().rewindVisible)
    }

    @Test
    fun `param changes hide 2000ms after the scroll ends`() {
        val scheduler = FakeControlsScheduler()
        val state = PlayerControlsState(scheduler)

        state.showParamChanges("50%", ParamIcon.BRIGHTNESS)
        assertEquals("50%", state.snapshot().paramText)
        assertEquals(ParamIcon.BRIGHTNESS, state.snapshot().paramIcon)

        state.onScrollEnd()
        scheduler.advance(1999)
        assertEquals("50%", state.snapshot().paramText)

        scheduler.advance(1)
        assertNull(state.snapshot().paramText)
    }
}

class FakeControlsScheduler : PlayerControlsScheduler {
    private var currentTime = 0L
    private var nextId = 0L
    private val pending = mutableListOf<ScheduledTask>()

    override fun now(): Long = currentTime

    override fun postDelayed(delayMs: Long, action: () -> Unit): Any {
        val id = ++nextId
        pending.add(ScheduledTask(id, currentTime + delayMs, action))
        return id
    }

    override fun removeCallbacks(handle: Any?) {
        (handle as? Long)?.let { id -> pending.removeAll { it.id == id } }
    }

    fun advance(ms: Long) {
        val target = currentTime + ms
        while (true) {
            val task = pending.filter { it.dueAt <= target }.minByOrNull { it.dueAt } ?: break
            pending.remove(task)
            currentTime = task.dueAt
            task.action()
        }
        currentTime = target
    }

    private data class ScheduledTask(val id: Long, val dueAt: Long, val action: () -> Unit)
}