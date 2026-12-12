# 安装与配置

> Astra 3DGS 是一个原型，不是开箱即用的消费级应用。  
> 当前需要 PICO Space Pro + Mac + 自己的 `.spz` 场景。

## 需要什么

```text
PICO Space Pro
Mac（Apple Silicon 或 Intel）
Mac 与头显在同一 Wi-Fi
头显开启开发者模式 / 无线调试
Mac 安装 Android platform-tools（adb）
一个或多个 .spz 场景文件
```

不支持：

```text
Windows
手机推送
没有 Mac 的纯头显使用
```

## 1. 安装头显 APK

Mac 上：

```bash
adb devices
adb install -r dist/Astra-3DGS-Pico-Space-Pro-1.0.apk
```

装完后在头显应用库里打开 **Astra 3DGS**。

注意：不要用 `adb shell am start` 启动，PICO 的 VrGuardian 会拦截，必须从应用库点开。

## 2. 开启无线调试

头显：

```text
设置 → 开发者 → 无线调试 / USB 调试
```

第一次建议先用 USB 连 Mac，执行：

```bash
adb devices
adb tcpip 5555
adb connect <头显IP>:5555
adb devices
```

头显 IP 可以在 Wi-Fi 设置里看，常见是 `192.168.x.x`。

## 3. 准备场景目录

Mac 用户目录下创建：

```bash
mkdir -p ~/PicoMemoryScenes
```

把 `.spz` 文件放进去。

当前仓库不附带场景文件，因为高斯场景通常来自你自己的拍摄/重建，且可能有版权。

## 4. 打开 Mac 端

下载 Release 里的：

```text
Astra-3DGS-Mac-Pusher-1.0.zip
```

解压后打开 `Astra 3DGS Pusher.app`。

预编译包是 **Apple Silicon**；Intel Mac 请用源码自行编译。

首次打开如果被 macOS 拦截：

```text
右键 → 打开
```

或：

```bash
xattr -dr com.apple.quarantine "/path/to/Astra 3DGS Pusher.app"
```

这是未公证的本地构建，只做了 ad-hoc 签名。想自己编译，源码在 `companion/mac/main.swift`。

打开后：

```text
头显地址：填 adb devices 里的无线地址，例如 192.168.1.23:5555
场景目录：默认 ~/PicoMemoryScenes
```

点“立即推送”或直接打开应用，它会：

```text
连接头显
推送 ~/PicoMemoryScenes 里的 .spz
打开头显里的 Astra 3DGS
```

## 5. 头显里使用

```text
低头 → 打开控制面板
面板 → 选择场景 / 刷新 / 缩放 / 关闭
单手捏合 → 拖动
```

## 常见问题

### 头显里没有内容

```text
1. 确认 ~/PicoMemoryScenes 里有 .spz
2. 确认 Mac 端已推送
3. 面板点“刷新”
```

### Mac 连不上头显

```bash
adb devices
adb connect <头显IP>:5555
```

无线调试在头显重启后可能关闭，需要重新开。

### 应用点开黑屏/被拦截

从应用库打开，不要用 ADB 命令启动。  
PICO 会拦截 shell 启动的非 MR VR Activity。

### 没有 Mac 怎么办

当前版本不支持。  
后续可以做的方向：

```text
内置演示场景
Windows / 手机推送端
头显内文件导入
```

## 给发布者的提醒

如果要在 GitHub 发布，Release 里至少要有：

```text
APK
Mac 端可执行文件或明确的编译说明
SETUP.md
示例场景的来源说明
```

只发 APK，普通用户无法完成配置。
