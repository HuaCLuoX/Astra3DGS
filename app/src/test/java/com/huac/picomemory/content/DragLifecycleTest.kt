package com.huac.picomemory.content

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DragLifecycleTest {
    @Test
    fun releasePersistsOnlyOnce() {
        val drag = DragLifecycle()
        assertFalse(drag.release())

        drag.start()
        drag.onActiveFrame()
        assertTrue(drag.release())
        assertFalse(drag.isDragging)
        assertFalse(drag.release())
    }

    @Test
    fun lostHandPersistsOnlyAtThreshold() {
        val drag = DragLifecycle(lostFrameLimit = 3)
        drag.start()

        assertFalse(drag.onMissingFrame())
        assertFalse(drag.onMissingFrame())
        assertTrue(drag.onMissingFrame())
        assertFalse(drag.onMissingFrame())
    }

    @Test
    fun activeFrameResetsLostCounter() {
        val drag = DragLifecycle(lostFrameLimit = 2)
        drag.start()

        assertFalse(drag.onMissingFrame())
        drag.onActiveFrame()
        assertFalse(drag.onMissingFrame())
        assertTrue(drag.onMissingFrame())
    }
}
