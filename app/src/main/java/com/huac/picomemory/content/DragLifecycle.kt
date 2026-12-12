package com.huac.picomemory.content

internal class DragLifecycle(
    private val lostFrameLimit: Int = 8,
) {
    var isDragging = false
        private set

    private var lostFrames = 0

    fun start() {
        isDragging = true
        lostFrames = 0
    }

    fun onActiveFrame() {
        lostFrames = 0
    }

    fun release(): Boolean {
        if (!isDragging) return false
        clear()
        return true
    }

    fun onMissingFrame(): Boolean {
        if (!isDragging) return false
        lostFrames++
        if (lostFrames < lostFrameLimit) return false
        clear()
        return true
    }

    private fun clear() {
        isDragging = false
        lostFrames = 0
    }
}
