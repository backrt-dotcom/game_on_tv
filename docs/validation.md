# 新项目验证状态

Game on TV 从独立游戏源码初始化。旧项目的实机、宿主联动和发布记录不代表本项目已通过相同验证。

## 已完成

- 压缩包结构与敏感文件检查。
- `python tools/check_project.py` 与四项 Python 工具单元测试。
- JDK 17、Android SDK 34 环境下的主应用、API 与运行组件单元测试，主应用、运行组件和卡丁车插件的 Debug Lint 与 Debug 构建。
- 主应用、运行组件和卡丁车插件的 Release 构建；四个 Release APK 的签名证书 SHA-256 均为 `f1fdefbecd440a9a197f23e5632b0cb4769878d5adb99c0a2f4c09c1c1dbc0ac`。
- 2026-12-04：在用户指定的 Google TV Streamer（Android 34，`armeabi-v7a`）上安装正式签名主 APK 并启动 `MainActivity`；活动处于前台。未安装运行组件或游戏插件 APK。
- 同日设备尝试读取组件清单时收到 HTTP 404，符合当前 GitHub 清单尚未发布的状态；组件下载与游戏启动未通过。

## 发布前待验证

- 上传 Release 附件与更新清单后，检查公开 URL 和附件 SHA-256。
- 在 Android TV 实机上验证 GHCP 1 授权、组件真实下载与游戏启动。

本地构建成功不表示线上资源已发布或实机验证完成。
