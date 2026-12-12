# Astra 3DGS — PICO Space Pro 1.0

PICO Space Pro 上的原生空间高斯泼溅（3D Gaussian Splatting）场景浏览器，配套 Mac 端无线推送工具。

> 独立原型项目，与 PICO 官方无关联。PICO 是其所有者的商标。

## 版本

```text
应用名：Astra 3DGS
包名：com.huac.picomemory
versionName：1.0
versionCode：10
APK：dist/Astra-3DGS-Pico-Space-Pro-1.0.apk
```

## 安装

完整配置步骤见 [SETUP.zh-CN.md](SETUP.zh-CN.md)。

Release 提供：

```text
Astra-3DGS-Pico-Space-Pro-1.0.apk
Astra-3DGS-Mac-Pusher-1.0.zip（Apple Silicon）
```

当前需要 PICO Space Pro、Mac、Mac 推送端，以及自己的 `.spz` 场景。

## 它能做什么

```text
在 PICO Space Pro 里浏览本地 .spz 高斯场景
头显面板选择场景
单手捏合拖动场景
按钮放大 / 缩小
保存并恢复场景位置
Mac 端通过 Wi-Fi ADB 推送场景
Mac 端点播放后头显自动切换场景
```

## 交互

```text
低头 → 打开控制面板
面板 → 选择场景 / 刷新 / 缩放 / 关闭
单手捏合 → 拖动
捏合阈值：0.92 开始，0.75 释放
拖动增益：50x（手 0.1 米 → 场景 5 米）
缩放：0.8x / 1.75x
```

## 架构

```text
PICO 端
  Kotlin + Jetpack Compose
  PICO Spatial SDK 6.3.4
  GaussianSplattingComponent
  HandTrackingProvider
  AttachmentPanel 空间面板

Mac 端
  SwiftUI
  Wi-Fi ADB
  推送场景到 app 私有目录
  写入 selected.txt
  启动头显应用
```

场景目录：

```text
/sdcard/Android/data/com.huac.picomemory/files/scenes/
```

## 构建

环境：

```text
JDK 21
Android SDK 35
Gradle 8.13（wrapper）
PICO Spatial SDK 6.3.4
```

准备 `local.properties`：

```properties
sdk.dir=/path/to/Android/sdk
```

发布构建需要自己的签名文件；仓库不包含 `jks` 或密码。

构建：

```bash
./gradlew :app:assembleRelease
```

单元测试：

```bash
./gradlew :app:testReleaseUnitTest
```

## Mac 端

源码在 `companion/mac/main.swift`。

使用前：

```text
Mac 和头显连同一 Wi-Fi
头显开启无线调试
Mac 安装 Android platform-tools
```

Mac 端打开后会自动：

```text
连接头显
推送 ~/PicoMemoryScenes 里的 .spz
打开头显应用
```

首次使用请在 Mac 用户目录创建：

```text
~/PicoMemoryScenes
```

## 已知限制

```text
需要 Mac 端推送场景
没有 Windows / 手机推送端
没有头显内系统文件导入（PICO 会销毁空间容器）
没有双手缩放
没有内置演示场景
没有上架 PICO 商店
```

## 目录

```text
app/            PICO 端 Android 工程
companion/mac/  Mac 端 SwiftUI 源码
dist/           最终 APK
```

## 说明

这是一个可运行的原型，不是商店发行版。  
`app/picomemory-release.jks` 是签名文件，不要公开或上传到公开仓库。

## License

Apache License 2.0. See `LICENSE` and `NOTICE`.

PICO Spatial SDK and other third-party dependencies remain under their own licenses.

## 致谢

PICO Spatial SDK、Kotlin、Jetpack Compose、SwiftUI。
