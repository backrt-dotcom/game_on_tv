# 新项目验证状态

Game on TV 从独立游戏源码初始化。旧项目的实机、宿主联动和发布记录不代表本项目已通过相同验证。

## 已完成

- 压缩包结构与敏感文件检查。
- `python tools/check_project.py` 与四项 Python 工具单元测试。
- JDK 17、Android SDK 34 环境下的主应用、API 与运行组件单元测试，主应用、运行组件和卡丁车插件的 Debug Lint 与 Debug 构建。
- 主应用、运行组件和卡丁车插件的 Release 构建；四个 Release APK 的签名证书 SHA-256 均为 `f1fdefbecd440a9a197f23e5632b0cb4769878d5adb99c0a2f4c09c1c1dbc0ac`。
- 2026-12-04：在用户指定的 Google TV Streamer（Android 34，`armeabi-v7a`）上安装正式签名主 APK 并启动 `MainActivity`；活动处于前台。未安装运行组件或游戏插件 APK。
- 同日清单发布前，设备读取组件清单返回 HTTP 404；发布后再次测试，通过正式清单与 Release URL 下载并加载 ARMv7 运行组件，随后下载卡丁车插件，进入 `Play · Kart` 游戏网页。系统安装列表仍只有主应用。
- `gameontv-components-v1.0.2` Release 的三个附件均为公开 `uploaded` 状态；三个下载 URL 返回 HTTP 200，附件大小与本地打包结果一致。打包清单中的三个 SHA-256 与暂存 APK 逐一核对一致。
- 2026-12-04：新版主应用（versionCode 2）在同一台电视上覆盖安装成功，启动直接进入原有游戏中心；选择卡丁车后，系统 WebView 显示竞速模式选择画面，无需先下载增强内核。系统安装列表仍只有主应用。
- 新结构下，`game-core`、主应用、运行组件的相关单元测试与 Debug Lint 均通过，三个 Release 模块构建成功；Python 工程检查和四项工具测试通过。

## 发布前待验证

- 在 Android TV 实机上验证 GHCP 1 授权与游戏实际对局。
- 验证运行组件与游戏插件的独立升级，以及 ARM64 设备上的首次下载。
- 发布主应用更新包后，验证应用自更新流程。
- 新版可选增强内核发布后，验证独立下载、启动和返回游戏中心。

已完成的首次组件下载不代表独立升级、ARM64 或应用自更新也已通过。
