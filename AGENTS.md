# Game on TV 开发说明

应用 ID 为 `com.backrt.gameontv`。本仓库包含 `app`、`api`、`game-core`、`runtime`、`content-api` 和 `kart`。Android 8–13 在进入游戏时按需加载 `runtime` 浏览器内核；Android 14 起使用系统 WebView；Android 5–7 使用系统 WebView。游戏插件仍在应用私有目录加载。

- 使用 JDK 17、Android SDK 34 和 build-tools 34.0.0。修改后执行相关 Gradle 单元测试、Lint、构建、`python tools/check_project.py`、`python -m unittest discover -s tools -p 'test_*.py'` 与 `git diff --check`。
- 主应用、运行组件和游戏插件的身份、版本范围、签名证书、文件大小与 SHA-256 必须验证。应用更新仅使用本仓库独立的 GitHub 清单。
- 保持 GHCP 1 的 `com.gentv.tv.home.*` 固定协议字段。应用自身使用 Game on TV、`com.backrt.gameontv` 和 `game_base_` / `game_<id>_` 资源前缀。
- 简单游戏可共用手机网页遥控器；操作复杂的游戏可单独适配一对一的手机网页虚拟操作页面，仍通过电视显示的二维码扫码连接。
- 保留 `LICENSE`、`licenses/` 和 `THIRD_PARTY_NOTICES.md` 的原始版权与许可声明。
- 私钥与签名口令仅保存在本地忽略的 `keys/`；不要提交密钥、APK、构建产物、设备地址或配对码。
- 实机安装前确认目标设备；签名或版本冲突时停止覆盖。分别验证安装和启动，不修改默认 Home、不清除数据、不卸载其他应用。
- 使用原生 PowerShell 文件操作。递归删除或移动前确认目标绝对路径位于工作区；保留 `.git` 与本地签名。
- 未经请求不要提交、推送或发布 Release。
