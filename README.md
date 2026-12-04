# Game on TV

Game on TV 是独立的 Android TV 游戏应用，应用 ID 为 `com.backrt.gameontv`。启动后直接显示游戏中心。Android 8–13 自动下载并使用增强浏览器内核；Android 14 起使用系统 WebView。单款游戏插件仍按原有方式下载到应用私有目录并校验，无需单独安装。

## 项目结构

| 目录 | 用途 |
| --- | --- |
| `app` | 主界面、系统 WebView、更新检查与 GHCP 内容服务 |
| `api`、`content-api` | 主包、运行组件和游戏插件之间的契约 |
| `game-core` | 游戏中心、目录、单款游戏插件加载与局域网控制器 |
| `runtime` | 按系统版本下载的 GeckoView 浏览器内核 |
| `kart` | 卡丁车插件及手机控制页面 |
| `tools` | 工程检查、更新清单与组件打包工具 |
| `docs` | 协议、发布与验证说明 |

主包支持 Android 5.0（API 21）起；增强浏览器内核需要 Android 8.0（API 26）起。Android 5–7 使用系统 WebView。界面按 960×540 dp 的电视设计尺寸使用 AndroidAutoSize 缩放，并用 AndroidX ConstraintLayout 处理控件约束与遥控焦点。游戏画面及素材从远程游戏网站加载。

## 构建与检查

需要 JDK 17、Android SDK 34 和 build-tools 34.0.0。在仓库根目录执行：

```powershell
./gradlew.bat --no-daemon :app:testDebugUnitTest :api:testDebugUnitTest :game-core:testDebugUnitTest :app:lintDebug :game-core:lintDebug :runtime:lintDebug :kart:lintDebug :app:assembleDebug :runtime:assembleDebug :kart:assembleDebug
python tools/check_project.py
python -m unittest discover -s tools -p 'test_*.py'
```

Debug 主包输出在 `app/build/outputs/apk/debug/app-debug.apk`。Linux/macOS 使用 `bash ./gradlew`。

## 更新与发布

主应用更新清单：`https://raw.githubusercontent.com/backrt-dotcom/game_on_tv/update-manifest/gameontv/config.json`。
组件目录：`https://raw.githubusercontent.com/backrt-dotcom/game_on_tv/update-manifest/gameontv/game-runtime/`。

主应用仅接受本仓库 GitHub Release 的 `gameontv-v<版本>/gameontv-<版本>.apk`，并校验包名、版本、最低系统版本、证书、文件大小与 SHA-256。当前源码推送不会自动发布 APK 或更新清单；发布步骤见 [docs/releases.md](docs/releases.md)。

主包版本通过 `-PgameontvVersionCode` / `-PgameontvVersionName` 设置；运行组件和卡丁车插件分别使用 `gameVersionCode` / `gameVersionName` 与 `kartVersionCode` / `kartVersionName`。新增游戏需注册模块、目录和打包脚本，并使用 `com.backrt.gameontv.<id>.plugin` 包名。

## GHCP 1

应用可在兼容宿主中提供公开游戏卡片。`com.gentv.tv.home.*` 是 GHCP 1 协议固定字段，不属于本项目品牌。协议见 [docs/ghcp-1.md](docs/ghcp-1.md)。新项目的测试状态见 [docs/validation.md](docs/validation.md)。

版权声明见 [LICENSE](LICENSE)、[licenses](licenses) 与 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
