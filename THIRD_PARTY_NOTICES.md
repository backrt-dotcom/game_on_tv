# Game on TV 第三方声明

本工程派生自仓库中的 MIT 许可代码。原始版权及许可保存在仓库 LICENSE；分发时同时保留该文件。

| 依赖 | 许可 | 使用位置 |
| --- | --- | --- |
| Mozilla GeckoView 128.0.20240725162350 | MPL 2.0 | 下载的 runtime 组件，未修改 Mozilla 源码 |
| GeckoView ExoPlayer / AndroidX / Google Play Services FIDO | Apache 2.0 | 下载的 runtime 组件 |
| ZXing Core 3.3.3 | Apache 2.0 | 局域网控制器二维码 |
| AndroidAutoSize 1.2.1 | Apache 2.0 | 主应用屏幕尺寸适配 |
| AndroidX ConstraintLayout 2.2.2 | Apache 2.0 | 游戏中心响应式布局 |
| SnakeYAML 2.2 | Apache 2.0 | Gecko 配置依赖 |
| Kotlin 标准库 | Apache 2.0 | Gecko 传递依赖 |

构建时保留依赖随附的 NOTICE 与 LICENSE。组件部署脚本同时附带仓库 LICENSE、
Mozilla-MPL-2.0.txt 与 Apache-2.0.txt。Mozilla 对应版本源码可从其官方 Maven 发布的
`org.mozilla.geckoview:geckoview:128.0.20240725162350:sources` 获取。

卡丁车由远程网站提供，本工程分发入口适配及控制器，不复制分发该网站的游戏画面或素材。
