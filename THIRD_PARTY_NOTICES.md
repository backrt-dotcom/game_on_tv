# Game on TV 第三方声明

本工程派生自仓库中的 MIT 许可代码。原始版权及许可保存在仓库 LICENSE；分发时同时保留该文件。

| 依赖 | 许可 | 使用位置 |
| --- | --- | --- |
| Mozilla GeckoView 128.0.20240725162350 | MPL 2.0 | 下载的 runtime 组件，未修改 Mozilla 源码 |
| GeckoView ExoPlayer / AndroidX / Google Play Services FIDO | Apache 2.0 | 下载的 runtime 组件 |
| ZXing Core 3.3.3 | Apache 2.0 | 局域网控制器二维码 |
| AndroidAutoSize 1.2.1 | Apache 2.0 | 主应用屏幕尺寸适配 |
| AndroidX ConstraintLayout 2.2.2 | Apache 2.0 | 游戏中心响应式布局 |
| AndroidX Leanback 1.0.0 / RecyclerView 1.3.2 | Apache 2.0 | 电视游戏列表与焦点导航 |
| SnakeYAML 2.2 | Apache 2.0 | Gecko 配置依赖 |
| Kotlin 标准库 | Apache 2.0 | Gecko 传递依赖 |
| OpenGames 网页游戏 | MIT | 贪吃蛇、迷宫、飞行挑战、方块、打地鼠的远程游戏页面 |
| GH Arcade 网页游戏与推广图 | MIT | 霓虹跑者、霓虹砖块、星际冲击、霓虹跃动、霓虹泡泡、霓虹高尔夫、霓虹弹珠 |
| LittleJS Arcade 网页游戏 | MIT | 20 款新增游戏的远程页面及其游戏画面 |
| Night Run 网页游戏与截图 | MIT | 霓虹夜赛入口及展示图 |
| Driftline 网页游戏与截图 | BSD 2-Clause | 漂移赛道入口及展示图 |
| Brushwild 网页游戏与截图 | MIT | 彩铅荒野入口及展示图 |
| Cinderwatch 网页游戏与截图 | MIT | 烽火守望入口及展示图 |

构建时保留依赖随附的 NOTICE 与 LICENSE。组件部署脚本同时附带仓库 LICENSE、
Mozilla-MPL-2.0.txt 与 Apache-2.0.txt。Mozilla 对应版本源码可从其官方 Maven 发布的
`org.mozilla.geckoview:geckoview:128.0.20240725162350:sources` 获取。

卡丁车由远程网站提供，本工程分发入口适配及控制器，不复制分发该网站的游戏画面或素材。

OpenGames 原始代码及素材版权归 OpenGames contributors 所有，许可文本见
`licenses/OpenGames-MIT.txt`。本工程提供相关游戏的入口与共用手机遥控器，游戏页面由
OpenGames 网站提供。

GH Arcade 原始代码与推广图版权归 TM Hospitality Strategies 所有，许可文本见
`licenses/GH-Arcade-MIT.txt`。本工程提供相关游戏的入口与同一手机遥控器，游戏页面由
GH Arcade 网站提供。

LittleJS Arcade 原始游戏代码及素材版权归 Frank Force 所有，许可文本见
`licenses/LittleJS-Arcade-MIT.txt`。本工程分发游戏入口及经许可的游戏截图，
游戏页面由 LittleJS Arcade 网站提供。该仓库另将 Twemoji 字体列为 CC BY 4.0；
本工程不复制分发该字体，远程游戏页面仍由原站提供并保留其原有声明。

Night Run、Driftline、Brushwild、Cinderwatch 的游戏页面分别由原作者网站提供。
本工程只分发入口、手机控制页面和原仓库截图；原始许可文本分别保存在
`licenses/NightRun-MIT.txt`、`licenses/Driftline-BSD-2-Clause.txt`、
`licenses/Brushwild-MIT.txt` 和 `licenses/Cinderwatch-MIT.txt`。
