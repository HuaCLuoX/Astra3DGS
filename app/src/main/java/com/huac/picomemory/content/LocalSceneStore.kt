package com.huac.picomemory.content

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.CopyOption
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.UUID

class LocalSceneStore(sceneDirectory: File) {
    val sceneDir: File = sceneDirectory.canonicalFile

    private val selectionFile: File
        get() = File(sceneDir, SELECTED_FILE)

    init {
        if (!sceneDir.exists() && !sceneDir.mkdirs()) {
            throw IOException("无法创建场景目录：${sceneDir.absolutePath}")
        }
        if (!sceneDir.isDirectory) throw IOException("场景路径不是目录")
    }

    fun listScenes(): List<SceneEntry> {
        val files = sceneDir.listFiles() ?: throw IOException("无法读取场景目录")
        return files
            .asSequence()
            .filter { it.isFile && isValidSceneName(it.name) }
            .map { it.canonicalFile }
            .filter { it.parentFile == sceneDir }
            .map { SceneEntry(it.name, it) }
            .sortedWith(compareBy<SceneEntry> { it.name.lowercase(Locale.ROOT) }.thenBy { it.name })
            .toList()
    }

    fun selectedScene(scenes: List<SceneEntry> = listScenes()): SceneEntry? {
        if (!selectionFile.isFile) return null
        val name = selectionFile.readText().trim()
        if (!isValidSceneName(name)) return null
        return scenes.firstOrNull { it.name == name }
    }

    fun selectScene(scene: SceneEntry) {
        requireOwned(scene)
        val temp = File(sceneDir, ".selected-${UUID.randomUUID()}.tmp")
        try {
            FileOutputStream(temp).use { output ->
                output.write(scene.name.toByteArray(Charsets.UTF_8))
                output.fd.sync()
            }
            moveIntoPlace(temp, selectionFile, replaceExisting = true)
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    fun importScene(displayName: String, input: InputStream): SceneEntry {
        require(isValidSceneName(displayName)) { "仅支持不包含路径的 .spz 文件" }
        val destination = uniqueDestination(displayName)
        val temp = File(sceneDir, ".import-${UUID.randomUUID()}.tmp")
        try {
            val bytes = FileOutputStream(temp).use { output ->
                val copied = input.copyTo(output)
                output.fd.sync()
                copied
            }
            if (bytes == 0L) throw IOException("场景文件为空")
            moveIntoPlace(temp, destination, replaceExisting = false)
            return SceneEntry(destination.name, destination)
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    fun exportScene(scene: SceneEntry, output: OutputStream): Long {
        requireOwned(scene)
        val bytes = scene.file.inputStream().use { input -> input.copyTo(output) }
        output.flush()
        return bytes
    }

    private fun uniqueDestination(displayName: String): File {
        val extension = displayName.substring(displayName.length - 4)
        val stem = displayName.dropLast(4)
        var candidate = File(sceneDir, displayName)
        var index = 1
        while (candidate.exists()) {
            candidate = File(sceneDir, "$stem ($index)$extension")
            index++
        }
        return candidate
    }

    private fun requireOwned(scene: SceneEntry) {
        val file = scene.file.canonicalFile
        if (file.parentFile != sceneDir || scene.name != file.name ||
            !isValidSceneName(file.name) || !file.isFile
        ) {
            throw IOException("场景不在本地 scenes 目录中或已经不存在")
        }
    }

    private fun moveIntoPlace(temp: File, destination: File, replaceExisting: Boolean) {
        val atomicOptions = mutableListOf<CopyOption>(StandardCopyOption.ATOMIC_MOVE)
        if (replaceExisting) atomicOptions += StandardCopyOption.REPLACE_EXISTING
        try {
            Files.move(temp.toPath(), destination.toPath(), *atomicOptions.toTypedArray())
        } catch (_: AtomicMoveNotSupportedException) {
            val fallback = mutableListOf<CopyOption>()
            if (replaceExisting) fallback += StandardCopyOption.REPLACE_EXISTING
            Files.move(temp.toPath(), destination.toPath(), *fallback.toTypedArray())
        }
    }

    companion object {
        private const val SELECTED_FILE = "selected.txt"

        internal fun isValidSceneName(name: String): Boolean =
            name.isNotBlank() && name == name.trim() && name.length <= 200 &&
                name.length > 4 && name == File(name).name &&
                !name.contains('/') && !name.contains('\\') && !name.contains('\u0000') &&
                name != "." && name != ".." &&
                name.lowercase(Locale.ROOT).endsWith(".spz")
    }
}
