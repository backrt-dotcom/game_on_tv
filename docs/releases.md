# GitHub 发布步骤

Game on TV 的应用与组件更新使用本仓库 GitHub Release 和 `update-manifest` 分支。源码推送不会自动上传 APK 或发布更新清单。

## 1. 正式构建

根目录、JDK 17、SDK 34：

```powershell
./gradlew.bat --no-daemon :app:assembleRelease :runtime:assembleRelease :kart:assembleRelease :arcade:assembleRelease
```

签名默认读取本地忽略的 `keys/signing.properties`，也可用 `-PgameontvSigningProperties` 指定。
所有 APK 必须同一证书，不接受 Debug 组件搭配正式主包。

## 2. 主应用更新

```powershell
python tools/package_app_update.py --sdk $env:ANDROID_HOME --out work/gameontv/github
```

脚本从实际 APK 提取包名、版本、minSdk、证书，计算实际大小、SHA-256；拒绝错误包名与 Debug 包。
输出：

- `work/gameontv/github/update-manifest/gameontv/config.json`
- `work/gameontv/github/release-assets/gameontv-v<版本>/gameontv-<版本>.apk`

将 APK 暂存到一次性的 `codex/app-upload/gameontv-v<版本>` 分支的 `app-upload/`，并提供包含 SHA-256 的 `asset.json`。推送对应标签后，`publish-app.yml` 验证哈希并创建 GitHub Release。确认附件公开可下载后，删除暂存分支；主分支不保存 APK。最后把配置上传 `update-manifest` 分支的 `gameontv/config.json`。
应用请求：`https://raw.githubusercontent.com/backrt-dotcom/game_on_tv/update-manifest/gameontv/config.json`。
不要复用其他应用的包名、版本号或签名证书。

配置字段保持原更新格式：versionCode、versionName、packageName、url、sha256、signingCertificateSha256、minSdk、sizeBytes、forceUpdate、minSupportedVersionCode。
只有更新版本会开放下载；大小、hash、版本和签名验证完成后，才会把只读 content URI 交给系统安装器。
forceUpdate/minSupportedVersionCode 会被校验兼容，但本游戏版本不以它们锁住用户或禁止返回。

## 3. 免安装组件更新

```powershell
python tools/package_components.py --sdk $env:ANDROID_HOME --variant release --base-url https://raw.githubusercontent.com/backrt-dotcom/game_on_tv/update-manifest/gameontv/game-runtime/ --asset-base-url https://github.com/backrt-dotcom/game_on_tv/releases/download/gameontv-components-v1.0.12/ --kart-apk work/gameontv/previous-game_kart.apk --arcade-apk work/gameontv/previous-game_arcade.apk --out work/gameontv/components-github
```

将输出的四个已签名 APK 暂存到一次性的 `codex/component-upload/<发布标签>` 分支的 `component-upload/`，
并提供包含四个 SHA-256 的 `assets.json`。推送对应标签后，`publish-components.yml` 会验证文件哈希并创建 GitHub Release。
确认四个附件公开可下载且哈希一致后，删除暂存分支；主分支不保存 APK。

随后将 `catalog.json`、`runtime/`、`games/`、`licenses/` 与 `THIRD_PARTY_NOTICES.md` 上传至
`update-manifest` 分支的 `gameontv/game-runtime/`。manifest 里的 URL 直接指向 Release 附件。
版本号及兼容范围来自真实组件；需要变更兼容契约时同步修改打包脚本。
如果游戏插件源码和版本均未改变，发布时复用上一版 Release 的同一 APK，并按该文件重新核对清单大小与 SHA-256，避免同版本出现不同二进制。上例的 `previous-game_kart.apk` 和 `previous-game_arcade.apk` 分别对应上一版 Release 的两个游戏附件；脚本会校验其身份、签名和已发布哈希。

基础组件用 `-PgameVersionCode` / `-PgameVersionName`，赛车插件用 `-PkartVersionCode` / `-PkartVersionName`，
街机插件用 `-ParcadeVersionCode` / `-ParcadeVersionName`，
主包用 `-PgameontvVersionCode` / `-PgameontvVersionName`。不可用同一版本号覆盖不同内容。
新增游戏还需在目录、模块及脚本中明确注册。街机的十二个游戏入口共用同一 APK，各自仍有独立清单。

## 4. 发布后验收

确认两个 GitHub raw 配置可公开获取、附件下载完成后的 SHA-256 一致，再验证应用检查、下载和系统升级。
组件需另测首次真实下载和独立升级，组件始终不走系统安装。
不要仅以本地打包成功宣称线上可用。ARM64 与较新 Android 系统仍需实机兼容测试。
