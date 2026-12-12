package com.huac.picomemory.content

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.AttachmentPanelComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.GaussianSplattingComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.DataProvider
import com.pico.spatial.tracking.hand.HandPinch
import com.pico.spatial.tracking.hand.HandTrackingProvider
import com.pico.spatial.tracking.hmd.HMDTrackingProvider
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.panelSize
import java.io.File
import java.io.IOException
import kotlin.math.exp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val VIEWER_TAG = "PicoMemory"
private const val HAND_PERMISSION = "com.picovr.permission.HAND_TRACKING"
private const val PANEL_ID = "control-panel"
private const val PINCH_START = 0.92f
private const val PINCH_RELEASE = 0.75f
private const val MOVE_GAIN = 50.0f
private const val MIN_SCALE = 0.05f
private const val MAX_SCALE = 20f

private enum class HandSide { NONE, LEFT, RIGHT }

private class ViewerRuntime(var savedPosition: Vector3?) {
    var entity: Entity? = null
    var handSide = HandSide.NONE
    var handStart = Vector3.ZERO
    var dragSceneStart = Vector3.ZERO
    var lastMoveAt = 0L
    var loadedPath: String? = null
    var loadingPath: String? = null
    val drag = DragLifecycle()
}

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember {
        val root = context.getExternalFilesDir(null) ?: context.filesDir
        LocalSceneStore(File(root, "scenes"))
    }
    val poseStore = remember { PoseStore(context) }
    val runtime = remember { ViewerRuntime(poseStore.load()) }
    val hand = remember { HandTrackingProvider() }
    val hmd = remember { HMDTrackingProvider() }
    var headPosition by remember { mutableStateOf<Vector3?>(null) }
    val contentRef = remember { mutableStateOf<SpatialViewContent?>(null) }
    val panelEntity = remember { mutableStateOf<Entity?>(null) }

    var scenes by remember { mutableStateOf<List<SceneEntry>>(emptyList()) }
    var selected by remember { mutableStateOf<SceneEntry?>(null) }
    var status by remember { mutableStateOf("等待本地场景") }
    var panelVisible by remember { mutableStateOf(false) }
    var refreshToken by remember { mutableIntStateOf(0) }
    var transferring by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<SceneEntry?>(null) }
    var viewGeneration by remember { mutableIntStateOf(0) }

    fun persistPosition() {
        val position = runtime.entity?.components?.get(TransformComponent::class.java)?.position ?: return
        val saved = Vector3(position.x, position.y, position.z)
        runtime.savedPosition = saved
        poseStore.save(saved)
    }

    fun setPanelVisible(visible: Boolean) {
        panelVisible = visible
        val position = if (visible) {
            Vector3(0f, 1.5f, -1.5f)
        } else {
            Vector3(0f, 0.75f, -0.65f)
        }
        panelEntity.value?.components?.get(TransformComponent::class.java)?.setPosition(position)
    }

    fun scaleScene(factor: Float) {
        val transform = runtime.entity?.components?.get(TransformComponent::class.java) ?: return
        val scale = (transform.scaleVector.x * factor).coerceIn(MIN_SCALE, MAX_SCALE)
        transform.setScaleVector(Vector3(scale, scale, scale))
    }

    fun startHandTracking() {
        try {
            val result = hand.start()
            if (result != DataProvider.StartResult.SUCCESS) {
                status = "手部追踪暂不可用，仍可使用控制面板"
            }
        } catch (error: Throwable) {
            Log.e(VIEWER_TAG, "Hand tracking start failed", error)
            status = "手部追踪启动失败，仍可使用控制面板"
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            hand.stop()
            startHandTracking()
            status = "手部追踪已授权"
        } else {
            status = "手部追踪被拒绝，仍可使用控制面板"
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            transferring = true
            try {
                val imported = withContext(Dispatchers.IO) {
                    val displayName = readDisplayName(context, uri)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        store.importScene(displayName, input)
                    } ?: throw IOException("无法打开所选文件")
                }
                scenes = withContext(Dispatchers.IO) { store.listScenes() }
                selected = imported
                runCatching {
                    withContext(Dispatchers.IO) { store.selectScene(imported) }
                }.onFailure { Log.w(VIEWER_TAG, "Could not persist imported selection", it) }
                status = "正在加载 ${imported.name}"
                setPanelVisible(false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                status = "导入失败：${error.message ?: "未知错误"}"
            } finally {
                transferring = false
                viewGeneration++
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val scene = pendingExport
        pendingExport = null
        if (uri == null || scene == null) return@rememberLauncherForActivityResult
        scope.launch {
            transferring = true
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "rwt")?.use { output ->
                        store.exportScene(scene, output)
                    } ?: throw IOException("无法创建导出文件")
                }
                status = "已导出 ${scene.name}"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                status = "导出失败：${error.message ?: "目标文件可能不完整"}"
            } finally {
                transferring = false
                viewGeneration++
            }
        }
    }

    fun selectScene(scene: SceneEntry) {
        selected = scene
        status = "正在加载 ${scene.name}"
        setPanelVisible(false)
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { store.selectScene(scene) }
            }.onFailure { Log.w(VIEWER_TAG, "Could not persist scene selection", it) }
        }
    }

    LaunchedEffect(refreshToken) {
        var lastSelectionStamp = -1L
        while (true) {
            try {
                val (list, stored) = withContext(Dispatchers.IO) {
                    val list = store.listScenes()
                    list to store.selectedScene(list)
                }
                scenes = list
                val stamp = File(store.sceneDir, "selected.txt").lastModified()
                if (stamp > 0L && stamp != lastSelectionStamp) {
                    lastSelectionStamp = stamp
                    selected = stored
                } else if (selected == null) {
                    selected = stored ?: list.firstOrNull()
                } else if (list.none { it.name == selected?.name }) {
                    selected = stored ?: list.firstOrNull()
                }
                if (selected == null) {
                    status = if (list.isEmpty()) {
                        "还没有 .spz，请导入或推送到本地目录"
                    } else {
                        "等待本地场景"
                    }
                }
            } catch (error: Exception) {
                Log.e(VIEWER_TAG, "Scene scan failed", error)
                status = "读取场景目录失败：${error.message ?: "未知错误"}"
            }
            delay(2000)
        }
    }

    LaunchedEffect(selected?.file, contentRef.value) {
        val target = selected
        val content = contentRef.value
        if (target == null) {
            runtime.entity?.let { old ->
                content?.removeEntity(old)
                old.destroy(true)
            }
            runtime.entity = null
            runtime.loadedPath = null
            runtime.loadingPath = null
            runtime.drag.release()
            return@LaunchedEffect
        }
        if (content == null) return@LaunchedEffect
        val targetPath = target.file.absolutePath
        if (runtime.loadingPath == targetPath ||
            (runtime.loadedPath == targetPath && runtime.entity != null)
        ) return@LaunchedEffect
        runtime.loadingPath = targetPath
        if (runtime.drag.isDragging) persistPosition()
        runtime.drag.release()
        runtime.handSide = HandSide.NONE

        status = "正在加载 ${target.name}"
        var loaded: Entity? = null
        var attached = false
        try {
            val newEntity = withContext(Dispatchers.IO) { Entity.load(target.file) }.also { loaded = it }
            newEntity.components[GaussianSplattingComponent::class.java]?.enablePerformanceMode = false
            if (!isActive) {
                newEntity.destroy(true)
                return@LaunchedEffect
            }
            runtime.savedPosition?.let { saved ->
                newEntity.components[TransformComponent::class.java]?.setPosition(saved)
            }
            content.addEntity(newEntity)
            attached = true
            val old = runtime.entity
            runtime.entity = newEntity
            old?.let {
                content.removeEntity(it)
                it.destroy(true)
            }
            runtime.loadedPath = targetPath
            status = "已加载 ${target.name}"
        } catch (cancelled: CancellationException) {
            if (!attached) loaded?.destroy(true)
            throw cancelled
        } catch (error: Throwable) {
            if (!attached) loaded?.destroy(true)
            runtime.loadedPath = null
            Log.e(VIEWER_TAG, "Scene load failed", error)
            status = "加载失败：${error.message ?: "未知错误"}"
        } finally {
            if (runtime.loadingPath == targetPath) runtime.loadingPath = null
        }
    }

    LaunchedEffect(hmd) {
        hmd.dataFlow.collect { data -> headPosition = data.hmdPose.position }
    }

    LaunchedEffect(hand) {
        hand.dataFlow.collect { data ->
            processHandFrame(
                runtime = runtime,
                left = data.leftPinch,
                right = data.rightPinch,
                head = headPosition,
                now = System.currentTimeMillis(),
                onGestureFinished = ::persistPosition,
            )
        }
    }

    DisposableEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, HAND_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startHandTracking() else permissionLauncher.launch(HAND_PERMISSION)
        hmd.start()
        onDispose {
            persistPosition()
            hand.stop()
            hmd.stop()
            runtime.entity?.destroy(true)
            runtime.entity = null
            contentRef.value = null
            panelEntity.value = null
        }
    }

    val panelSize = panelSize(760.dp, 620.dp)
    key(viewGeneration) {
    SpatialView(
        modifier = Modifier.fillMaxSize(),
        initial = { content, attachments ->
            contentRef.value = content
            attachments.entity(PANEL_ID)?.let { panel ->
                panel.components[TransformComponent::class.java]?.setPosition(
                    if (panelVisible) {
                        Vector3(0f, 1.5f, -1.5f)
                    } else {
                        Vector3(0f, 0.75f, -0.65f)
                    }
                )
                content.addEntity(panel)
                panelEntity.value = panel
            }
        },
        attachments = {
            AttachmentPanel(
                id = PANEL_ID,
                size = panelSize,
                alignment = AttachmentPanelComponent.Alignment.CENTER,
            ) {
                ControlPanel(
                    scenes = scenes,
                    selectedName = selected?.name,
                    status = status,
                    visible = panelVisible,
                    transferring = transferring,
                    onOpen = { setPanelVisible(true) },
                    onClose = { setPanelVisible(false) },
                    onRefresh = { refreshToken++ },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onExport = {
                        selected?.let {
                            pendingExport = it
                            exportLauncher.launch(it.name)
                        }
                    },
                    onScale = ::scaleScene,
                    onSelect = ::selectScene,
                )
            }
        },
    )
    }
}

private fun processHandFrame(
    runtime: ViewerRuntime,
    left: HandPinch?,
    right: HandPinch?,
    head: Vector3?,
    now: Long,
    onGestureFinished: () -> Unit,
) {
    val transform = runtime.entity?.components?.get(TransformComponent::class.java) ?: return
    if (runtime.drag.isDragging) {
        val active = when (runtime.handSide) {
            HandSide.LEFT -> left
            HandSide.RIGHT -> right
            HandSide.NONE -> null
        }
        if (active == null || !active.isReady) {
            if (runtime.drag.onMissingFrame()) {
                runtime.handSide = HandSide.NONE
                onGestureFinished()
            }
            return
        }
        runtime.drag.onActiveFrame()
        if (active.pinchValue <= PINCH_RELEASE) {
            if (runtime.drag.release()) {
                runtime.handSide = HandSide.NONE
                onGestureFinished()
            }
            return
        }

        val position = active.pinchPose.position
        fun deadzone(v: Float): Float =
            if (kotlin.math.abs(v) < 0.001f) 0f else v
        val dx = deadzone(position.x - runtime.handStart.x)
        val dy = deadzone(position.y - runtime.handStart.y)
        val dz = deadzone(position.z - runtime.handStart.z)
        var target = Vector3(
            runtime.dragSceneStart.x + dx * MOVE_GAIN,
            runtime.dragSceneStart.y + dy * MOVE_GAIN,
            runtime.dragSceneStart.z + dz * MOVE_GAIN,
        )
        if (head != null) {
            val minDistance = 1.2f * maxOf(1f, transform.scaleVector.x)
            val ox = target.x - head.x
            val oy = target.y - head.y
            val oz = target.z - head.z
            val d = kotlin.math.sqrt(ox * ox + oy * oy + oz * oz)
            if (d < minDistance) {
                val k = if (d < 0.001f) 0f else minDistance / d
                target = Vector3(
                    head.x + ox * k,
                    head.y + oy * k,
                    head.z + oz * k,
                )
            }
        }
        val dt = ((now - runtime.lastMoveAt).coerceIn(1L, 50L)) / 1000f
        runtime.lastMoveAt = now
        val alpha = (1f - kotlin.math.exp(-65f * dt)).coerceIn(0.25f, 0.9f)
        val current = transform.position
        transform.setPosition(
            Vector3(
                current.x + (target.x - current.x) * alpha,
                current.y + (target.y - current.y) * alpha,
                current.z + (target.z - current.z) * alpha,
            )
        )
        return
    }

    val candidates = listOfNotNull(left, right).filter {
        it.isReady && it.pinchValue > PINCH_START
    }
    val selected = candidates.maxByOrNull { it.pinchValue } ?: return
    runtime.handSide = if (selected === left) HandSide.LEFT else HandSide.RIGHT
    runtime.handStart = selected.pinchPose.position
    runtime.dragSceneStart = transform.position
    runtime.lastMoveAt = now
    runtime.drag.start()
}

private fun readDisplayName(context: Context, uri: Uri): String {
    val name = context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        if (!cursor.moveToFirst()) return@use null
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0) cursor.getString(index) else null
    }
    return name ?: throw IOException("无法读取所选文件的名称")
}
