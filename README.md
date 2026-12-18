<div align="center">
  <img src="docs/assets/icon.png" width="112" alt="TripMory app icon" />
  <h1>TripMory</h1>
  <p><strong>把旅行，整理成可以回看的记忆。</strong></p>
  <p>
    <a href="README.en.md">English</a> ·
    <a href="https://github.com/xupy6/tripmory/releases/tag/v0.1.0-beta.1">下载 Public Beta</a> ·
    <a href="https://github.com/xupy6/tripmory/issues/new/choose">反馈问题</a> ·
    <a href="https://github.com/xupy6/tripmory/discussions">参与讨论</a>
  </p>
  <p>
    <a href="https://github.com/xupy6/tripmory/releases/tag/v0.1.0-beta.1"><img src="https://img.shields.io/github/v/release/xupy6/tripmory?include_prereleases&style=flat-square&label=release" alt="Release" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/xupy6/tripmory?style=flat-square" alt="License" /></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <a href="CONTRIBUTING.md"><img src="https://img.shields.io/badge/PRs-welcome-brightgreen?style=flat-square" alt="PRs welcome" /></a>
    <img src="https://img.shields.io/badge/status-public%20beta-orange?style=flat-square" alt="Public beta" />
  </p>
</div>

![TripMory 宣传主视觉](docs/assets/promo-hero.png)

## 这是什么

**TripMory** 是一个本地优先、开源的 Android 旅行照片整理应用。它从你的相册里自动识别一段段旅行，把照片按天、按地点重新组织，并用地图、内容合集、AI 文案和年度回顾，把散落的照片变回有上下文的回忆。

- **不用注册，不用建相册**：照片仍留在系统相册，TripMory 只读取索引与拍摄信息；
- **照片不上传**：核心整理、分类、地图与年度回顾都在本机完成；联网功能全部可选；
- **为回看而设计**：不是又一个图库，而是“旅行之后”的整理体验；
- **开放源代码**：MIT 许可，欢迎 PR、issue 与讨论。

> 当前是 **v0.1.0-beta.1 公开测试版**。应用界面目前为简体中文；英文界面在路线图中。应用图标与宣传图由项目作者提供/制作。

## 下载与安装

**最新公开测试版：v0.1.0-beta.1** → [GitHub Releases](https://github.com/xupy6/tripmory/releases/tag/v0.1.0-beta.1)

| 项目 | 说明 |
| --- | --- |
| 安装包 | `TripMory-v0.1.0-beta.1.apk`（约 124 MB） |
| 系统要求 | Android 8.0 及以上（API 26+） |
| 安装方式 | 允许浏览器/文件管理器“安装未知应用”后安装；或使用 `adb install` |
| 签名 | 公开测试版使用 **debug 签名**，现有测试用户可直接覆盖安装并保留数据 |
| SHA-256 | `7d7397a01fdf949d2d55c7a18714872edc4fa56ec50aca385bc62fbabaca6008` |

> **关于测试版**：这是面向体验与反馈的公开测试版，不是生产签名版本。正式签名将在 v1.0 之前引入，届时需要一次卸载重装；应用当前还没有数据导出/恢复功能，卸载会清除本机数据。请在升级前自行保留重要照片（原照片一直在系统相册，不会被删除）。

## 页面预览

> 以下为按当前界面制作的**高保真界面示意图**，使用示例数据与示例照片（Unsplash via Lorem Picsum），**不含真实用户信息**；不是实机截图。实机截图将在后续补充。

<div align="center">
  <a href="docs/assets/screens/01-home.jpg"><img src="docs/assets/screens/01-home.jpg" width="23%" alt="首页：行程卡片" /></a>
  <a href="docs/assets/screens/02-trip-day.jpg"><img src="docs/assets/screens/02-trip-day.jpg" width="23%" alt="行程详情：DAY 1 与地点照片" /></a>
  <a href="docs/assets/screens/03-photo-viewer.jpg"><img src="docs/assets/screens/03-photo-viewer.jpg" width="23%" alt="照片查看器：圆角、主题虚化背景、AI 配文" /></a>
  <a href="docs/assets/screens/04-collections.jpg"><img src="docs/assets/screens/04-collections.jpg" width="23%" alt="回忆合集：本地九类内容" /></a>
</div>
<div align="center">
  <a href="docs/assets/screens/05-summary.jpg"><img src="docs/assets/screens/05-summary.jpg" width="23%" alt="旅行总结：月度/年度与年度回顾入口" /></a>
  <a href="docs/assets/screens/06-moments-nine.jpg"><img src="docs/assets/screens/06-moments-nine.jpg" width="23%" alt="朋友圈九图：方角精选与保存分享" /></a>
  <a href="docs/assets/screens/07-year-review-cover.jpg"><img src="docs/assets/screens/07-year-review-cover.jpg" width="23%" alt="年度回顾：封面" /></a>
  <a href="docs/assets/screens/08-year-review-journey.jpg"><img src="docs/assets/screens/08-year-review-journey.jpg" width="23%" alt="年度回顾：旅程页" /></a>
</div>

*示例摄影素材来自 Unsplash（通过 Lorem Picsum 获取），仅用于界面预览；应用不内置这些图片，也不上传用户照片。*

## 功能

### 旅行，从相册里长出来
- 扫描选定时间范围的相册，按拍摄时间与 GPS 自动识别旅行；
- 行程卡片展示错落照片拼贴、天数与地点数；
- 行程详情按 **DAY 1 / DAY 2** 切换，地点分组、时间轴与照片网格；
- 设置中可隐藏误识别的行程并随时恢复。

### 照片地图
- 用真实 GPS 轨迹与照片地图回看旅程；可按年份筛选，问题地点可聚焦；
- 需要地图底图时，在设置中填入自己的高德 Android Key 并同意联网；没有 Key 时回退为本地足迹示意图，不伪造底图与地名；
- 地点名称默认使用免费的 BigDataCloud 反向地理编码，不强制高德 Key。

### 回忆合集
- 使用 ML Kit **离线**图片分类，将照片归入美食、海边和湖、雪景、夜景、城市、自然、花与植物、动物、人物等九类；
- 每张照片只取一个最可信类别，减少误分；分类在后台分批运行，可恢复；
- 无需联网、无需 Key。

### 朋友圈九图
- 行程详情右上角进入“朋友圈文案”；
- 自动精选最多九张：跳过截图，按分辨率、地点、GPS 等信息综合排序，并按天轮流取图；
- 提供温柔、简洁、日常三版自然文案，一键复制、系统分享；
- 配置 DeepSeek Key 后可用 AI 润色；
- 九宫格为方角，可**保存到相册** `Pictures/TripMory` 或**分享多张照片**，方便直接发朋友圈。

### AI 旅行总结与年度回顾
- 总结 Tab 按年度/月度汇总行程、照片、地点与内容分类；默认显示只基于真实数据的离线文案；
- 在设置中填入自己的 **DeepSeek API Key** 后，可用 AI 生成更自然的总结与朋友圈文案；
- 年度模式提供“播放年度回顾”：5 张全屏贺卡式分镜，照片、照片条与文字自动播放和滑动切换；
- 没有 DeepSeek Key 时仍可使用全部离线功能。

### 照片查看器
- 圆角照片、双指缩放与拖动；
- 背景为照片小图模糊 + 主题色兜底；
- AI 配文按钮固定在顶部，结果可一键复制；
- 时间与地点显示在照片下方，不再被屏幕裁切。

![TripMory 功能总览](docs/assets/promo-features.png)

## 隐私与权限

TripMory 的原则是：**能在本机完成的，就不联网；能不发照片的，就不发照片。**

- 不申请实时定位权限；只读取照片自带的 GPS 信息（可在首次扫描时选择拒绝，仍可按时间识别行程）；
- 不需要账号，不集成分析/广告 SDK；
- 照片与原始内容不会上传；地图、AI、地名解析所需的最小数据如下，且全部由用户主动触发：
  - **BigDataCloud**：反查城市/区/街道名称，发送地点坐标，无需 Key；
  - **高德（可选）**：地图瓦片、POI 地名；需要自备 Android Key 并同意联网；
  - **DeepSeek（可选）**：AI 总结/配文；需要自备 API Key；仅发送行程标题、天数、地点名称、照片数量或分类等文本，不上传照片原图；
- 高德与 DeepSeek 的 Key 通过 Android Keystore 加密保存在本机，不写入日志或仓库；
- 应用不提供云同步，也没有服务器端数据库。

各第三方服务受其自身条款与隐私政策约束。详见 [docs/adr/0009-deepseek-ai.md](docs/adr/0009-deepseek-ai.md) 与 [docs/02-architecture.md](docs/02-architecture.md)。

## 技术栈

- Kotlin 2.0 · Jetpack Compose · Material 3
- Hilt · Room（自动迁移）· WorkManager · Coil
- AMap Android SDK（可选地图）· ML Kit Image Labeling（离线分类）· AndroidX Palette
- 单模块 `:app`；compile/target SDK 35；minSdk 26；JDK 17
- GitHub Actions：lint、单元测试、debug 构建

## 从源码构建

要求 JDK 17、Android SDK Platform 35 与 Build-Tools 35.0.0。Gradle Wrapper 已随仓库提供。

```bash
git clone https://github.com/xupy6/tripmory.git
cd tripmory
./gradlew lintDebug testDebugUnitTest assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。本地 SDK 路径可通过 `ANDROID_HOME` 或未入库的 `local.properties` 指定；不要提交 API Key、签名文件或本地 SDK 路径。

```bash
# 仅运行单元测试
./gradlew testDebugUnitTest
```

> 在 ARM64 Linux 上若 AAPT2 不可用，可使用 `-Pandroid.aapt2FromMavenOverride=/path/to/aapt2` 覆盖。发布 APK 由维护者在本机使用调试密钥构建；仓库不包含生产签名密钥。

## 项目结构

```text
app/src/main/java/dev/tripmory/
├── core/            # 数据、扫描/行程算法、照片分类、AI、数据库、安全存储
├── feature/         # trips、map、collections、insights、moments、review、settings
├── ui/              # 主题、玻璃组件、导航与全局悬浮层
└── ...
app/src/main/res/    # 图标、文案与主题资源
design/              # 应用图标源文件与宣传图生成脚本
docs/                # 架构、算法、测试计划、ADR、发布文档
```

更多设计文档见 [docs/](docs/)：架构、算法、测试计划与 ADR。

## 路线图

- **v0.1.x（测试版）**：修 bug、提升真机兼容性、完善文档与测试；补充可访问性与英文界面；
- **v0.2**：九图手动选择/换一批、九宫格拼图导出、数据导出/恢复与备份；
- **v1.0**：正式发布签名、稳定数据迁移、完善发布流程与社区治理。

路线图会随反馈调整；功能建议请开 [Feature Request](https://github.com/xupy6/tripmory/issues/new/choose) 或到 [Discussions](https://github.com/xupy6/tripmory/discussions) 讨论。

## 贡献

欢迎所有形式的贡献：代码、翻译、设计、文档、测试与问题反馈。

- 提交 bug 前请先搜索已有 issue，并阅读 [CONTRIBUTING.md](CONTRIBUTING.md)；
- 代码改动请保持改动聚焦，附上测试或说明验证方式；
- 参与社区即表示同意遵守 [Code of Conduct](CODE_OF_CONDUCT.md)；
- 安全漏洞请按 [SECURITY.md](SECURITY.md) 私密报告，不要公开粘贴 Key、照片或私人位置信息；
- 功能建议与使用问题可到 [Discussions](https://github.com/xupy6/tripmory/discussions)。

## 致谢

感谢所有让 TripMory 成为可能的开源项目与数据提供方：Jetpack Compose、Hilt、Room、WorkManager、Coil、Haze、AndroidX Palette、ML Kit、AMap 与 DeepSeek。应用图标由项目作者提供；界面预览中的示例照片来自 Unsplash（via Lorem Picsum），仅用于展示。  
TripMory 是独立开源项目，与小红书、高德、DeepSeek、Google 无关联，也不代表其官方立场。

## 许可证

[MIT](LICENSE) © 2026 xupy6

如果 TripMory 帮你把一段旅行重新看了一遍，欢迎点一颗 Star，或把它分享给同样爱整理照片的人。
