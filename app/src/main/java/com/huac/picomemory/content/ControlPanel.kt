package com.huac.picomemory.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text

@Composable
fun ControlPanel(
    scenes: List<SceneEntry>,
    selectedName: String?,
    status: String,
    visible: Boolean,
    transferring: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onRefresh: () -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onScale: (Float) -> Unit,
    onSelect: (SceneEntry) -> Unit,
) {
    if (!visible) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Button(onClick = onOpen) { Text("打开控制面板") }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
            .background(Color(0xF00E1624))
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("PicoMemory 本地场景", fontSize = 28.sp)
        Text("通过电脑 Wi-Fi ADB 推送到 files/scenes", fontSize = 14.sp)
        Text(status, fontSize = 16.sp)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { if (!transferring) onRefresh() }) { Text("刷新") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onScale(0.8f) }) { Text("缩小") }
            Button(onClick = { onScale(1.75f) }) { Text("放大") }
            Button(onClick = onClose) { Text("关闭") }
        }

        Text("我的场景 · ${scenes.size} 个场景", fontSize = 22.sp)
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (scenes.isEmpty()) {
                Text("还没有 .spz，点“导入场景”，或推送到本地目录后点刷新")
            } else {
                scenes.forEach { scene ->
                    Button(
                        onClick = { if (!transferring) onSelect(scene) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            (if (scene.name == selectedName) "✓ " else "") + scene.name,
                            fontSize = 16.sp,
                        )
                    }
                }
            }
        }
        Text("操作：单手捏住拖动；位置在拖动结束后自动保存。", fontSize = 14.sp)
    }
}
