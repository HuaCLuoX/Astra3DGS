package com.huac.picomemory.content

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalSceneStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun store(): LocalSceneStore =
        LocalSceneStore(File(temporaryFolder.root, "scenes"))

    @Test
    fun listsOnlySafeSpzFilesSortedByName() {
        val store = store()
        File(store.sceneDir, "b.spz").writeText("b")
        File(store.sceneDir, "A.SPZ").writeText("a")
        File(store.sceneDir, "notes.txt").writeText("no")
        File(store.sceneDir, "selected.txt").writeText("A.SPZ")

        assertEquals(listOf("A.SPZ", "b.spz"), store.listScenes().map { it.name })
        assertEquals("A.SPZ", store.selectedScene()?.name)
    }

    @Test
    fun duplicateImportNeverOverwritesOriginal() {
        val store = store()
        val first = store.importScene("memory.spz", ByteArrayInputStream(byteArrayOf(1, 2)))
        val second = store.importScene("memory.spz", ByteArrayInputStream(byteArrayOf(3, 4)))

        assertEquals("memory.spz", first.name)
        assertEquals("memory (1).spz", second.name)
        assertArrayEquals(byteArrayOf(1, 2), first.file.readBytes())
        assertArrayEquals(byteArrayOf(3, 4), second.file.readBytes())
    }

    @Test
    fun selectionRestoresByFileNameOnly() {
        val store = store()
        val scene = store.importScene("memory.spz", ByteArrayInputStream(byteArrayOf(1)))
        store.selectScene(scene)

        assertEquals(scene.name, store.selectedScene()?.name)

        val second = store.importScene("second.spz", ByteArrayInputStream(byteArrayOf(2)))
        store.selectScene(second)
        assertEquals(second.name, store.selectedScene()?.name)

        File(store.sceneDir, "selected.txt").writeText("../outside.spz")
        assertNull(store.selectedScene())
    }

    @Test
    fun rejectsUnsafeOrNonSpzNames() {
        val store = store()
        val invalid = listOf("../escape.spz", "folder/a.spz", "scene.txt", ".spz", " scene.spz")

        invalid.forEach { name ->
            assertThrows(IllegalArgumentException::class.java) {
                store.importScene(name, ByteArrayInputStream(byteArrayOf(1)))
            }
        }
        assertTrue(store.listScenes().isEmpty())
    }

    @Test
    fun failedImportLeavesNoTemporaryFile() {
        val store = store()

        assertThrows(IOException::class.java) {
            store.importScene("empty.spz", ByteArrayInputStream(ByteArray(0)))
        }

        assertTrue(store.listScenes().isEmpty())
        assertTrue(store.sceneDir.listFiles().orEmpty().none { it.name.startsWith(".import-") })
    }

    @Test
    fun exportCopiesExactBytes() {
        val store = store()
        val content = byteArrayOf(5, 4, 3, 2, 1)
        val scene = store.importScene("memory.spz", ByteArrayInputStream(content))
        val output = ByteArrayOutputStream()

        assertEquals(content.size.toLong(), store.exportScene(scene, output))
        assertArrayEquals(content, output.toByteArray())
    }
}
