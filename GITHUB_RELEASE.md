# GitHub 发布步骤

## 1. 检查

```text
确认没有 app/picomemory-release.jks
确认没有 local.properties
确认没有 /Users/你的用户名
确认没有 192.168.x.x
```

## 2. 创建仓库

在 GitHub 新建空仓库，例如：

```text
astra-3dgs
```

不要勾选自动生成 README。

## 3. 本地提交

在本目录执行：

```bash
git init
git add .
git commit -m "Astra 3DGS 1.0"
git branch -M main
git remote add origin https://github.com/<你的用户名>/astra-3dgs.git
git push -u origin main
```

## 4. 发布 APK

网页方式：

```text
Releases → Draft a new release
Tag: v1.0
Title: Astra 3DGS — PICO Space Pro 1.0
上传 dist/Astra-3DGS-Pico-Space-Pro-1.0.apk 和 dist/Astra-3DGS-Mac-Pusher-1.0.zip
```

命令行方式：

```bash
gh release create v1.0 \
  dist/Astra-3DGS-Pico-Space-Pro-1.0.apk \
  dist/Astra-3DGS-Mac-Pusher-1.0.zip \
  --title "Astra 3DGS — PICO Space Pro 1.0" \
  --notes-file CLOSURE.md
```

## 5. Release 说明建议

```text
Prototype build for PICO Space Pro.
Requires macOS companion app for wireless scene push.
Not an official PICO app.
```

## 注意

```text
不要上传签名私钥
不要上传未授权的 .spz 场景
不要上传 VRChat 等其他应用的 APK
```
