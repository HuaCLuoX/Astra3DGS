# 项目收尾记录 — Astra 3DGS 1.0

日期：2026-12-13

## 完成

```text
PICO 原生空间高斯场景浏览
本地 .spz 场景库
Wi-Fi ADB 推送
Mac 端点播放切换场景
空间控制面板
场景列表独立滚动
单手捏合拖动（50x）
按钮缩放（0.8x / 1.75x）
位姿保持
重复场景加载保护
高质量高斯渲染模式
头显最近距离约束
```

## 已移除

```text
头显内系统文件导入 / 导出
原因：打开系统文件选择器时 PICO 会销毁空间容器和 App 进程
```

## 未完成

```text
内置演示场景
Windows / 手机推送端
头显内文件导入
双手缩放
PICO 商店上架材料
软件著作权
```

## 当前验证状态

```text
编译：通过
单元测试：通过
APK 签名：通过
静态包信息：通过
真机安装：最终 1.0 包未在最后一轮验证（头显未连接）
```

## 最终产物

```text
dist/Astra-3DGS-Pico-Space-Pro-1.0.apk
```

SHA-256：

```text
036a819e3b6ce9f7f056497a96edebd6c267f9603c984b3266e3407785ba5f78
```

## 后续如果继续

```text
1. 内置一个 6MB 演示 .spz，首次启动自动导入
2. 做 Windows / 手机推送端
3. 申请软著
4. 再准备商店素材与审核
```

## 交接说明

```text
源码可直接用 Android Studio 打开 app/
local.properties 和签名文件不在公开范围
Mac 端源码在 companion/mac/main.swift
```
