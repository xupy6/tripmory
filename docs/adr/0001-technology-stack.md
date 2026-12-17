# ADR-0001：Android 技术栈与架构形态

- 状态：已接受（2026-12-17，M1 技术评审）
- 日期：2026-12-17
- 关联文档：[PRD](../01-prd.md)、[技术架构](../02-architecture.md)
- 决策范围：应用语言、UI 框架、架构模式、最低系统版本、主要库和构建形态

## 背景

途忆 Tripmory 的 v0.1.0 是 Android 原生应用，核心能力是本机照片扫描、行程识别、位置解析、九宫格生成和可选的 LLM 文案。项目同时要满足：

- 以本地处理为主，不能依赖自建后端；
- 核心算法可单测、可复现，不绑定 Android UI；
- 不使用 Google Play 服务；
- 开源后可由外部开发者构建和维护；
- MVP 阶段控制工程复杂度，避免为了架构而架构。

## 决策

### 语言与 UI

- 使用 **Kotlin**（实现时选最新稳定版）；
- 使用 **Jetpack Compose + Material 3** 构建界面；
- 使用 **Navigation Compose** 管理页面导航；
- 使用 **ViewModel + StateFlow** 的 UI 状态模型，界面遵循单向数据流（UDF）；
- 图片列表使用 **Coil** 加载缩略图（支持 `content://` URI）。

### 应用形态

- MVP 采用**单个 Gradle 模块 `:app`**，按功能包组织，而不是一开始拆成多个 Gradle 模块；
- 包内保持清晰边界：
  - `core/domain`：纯 Kotlin 的实体、值对象和算法；
  - `core/data`：Room、DataStore、MediaStore、密钥、AMap、LLM 等实现；
  - `core/ui`：主题和通用 Compose 组件；
  - `feature/*`：每个页面的 Compose 页面和 ViewModel；
  - `app`：Application、导航、依赖注入装配；
- 依赖方向：`feature` → `core`，`core/domain` 不依赖 Android 和外部框架；
- 后续如构建时间或团队规模需要，再把 `core/domain` 或数据层拆成独立模块。

### 依赖与库

| 领域 | 选择 |
| --- | --- |
| 依赖注入 | Hilt（含 WorkManager 集成） |
| 本地数据库 | Room（KSP） |
| 偏好设置 | Preferences DataStore |
| 后台任务 | WorkManager |
| 异步 | Kotlin Coroutines + Flow |
| HTTP / JSON | OkHttp + kotlinx.serialization |
| EXIF | AndroidX ExifInterface |
| 图片解码与导出 | 平台 `ImageDecoder`（API 28+）/ `BitmapFactory`（API 26–27）+ 自研裁剪工具 |
| 地图与逆地理编码 | 高德 Android SDK，见 [ADR-0002](./0002-amap-integration.md) |
| 秘密存储 | Android Keystore + 自研加密封装，见 [ADR-0003](./0003-local-data-and-secrets.md) |
| 日期时间 | `java.time`（minSdk 26 可直接使用） |

依赖版本在实现开始时统一写入 Gradle version catalog 并锁定；本 ADR 不冻结具体版本号。

### 架构模式

- 采用 **MVVM + UDF**，每个页面有 ViewModel 和不可变的 UI State；
- Repository 暴露 Flow，UI 订阅数据变化；
- 纯算法（行程识别、位置推断、九宫格选片、ID 计算）与 Android 框架解耦；
- 外部服务通过接口注入，便于测试：
  - `MediaGateway`；
  - `AmapGateway`；
  - `CaptionService`；
  - `SecretStore`；
  - `Clock` / `IdGenerator`。
- 长任务与可持久任务由 WorkManager 承担；交互式的九宫格渲染由页面级协程承担，并支持取消。

### 最低系统版本

- `minSdk = 26`（Android 8.0）；
- `compileSdk` / `targetSdk` 在实现时使用当时最新的稳定 Android API；
- 不使用 Google Play 服务；不依赖 Play Services 的推送、定位或 ML 组件。

### 测试基线

- 领域逻辑：JUnit 4 + Kotlin Coroutines Test + Turbine，必要时 MockK；
- Android 相关单元测试：Robolectric；
- Compose UI：Compose UI Test；
- WorkManager：WorkManager Testing；
- 仪器测试按 [测试计划](../04-test-plan.md) 在模拟器/真机运行。

## 备选方案

### Flutter / React Native

- 优点：跨平台、UI 开发快；
- 不选原因：用户明确选择 Android 原生；高德 Android SDK、MediaStore/EXIF、WorkManager 等能力的接入仍需要原生桥接，MVP 的维护面并不更小。

### XML Views + Fragment

- 优点：成熟、资料多；
- 不选原因：新项目采用 Compose 的声明式状态和测试能力更合适；MVP 的页面数量有限，学习成本可控。

### 从第一天拆分多模块

- 优点：边界强制、构建隔离；
- 不选原因：MVP 代码量和团队规模都不需要；过早拆分增加 Gradle 配置和版本管理成本。先用包边界保证可测试性，必要时再拆。

### 引入大而全的框架（例如带网络、数据库、后台任务的一体化框架）

- 不选原因：需要透明、可控的网络和存储行为，尤其是 API Key 与照片处理；使用清晰、熟悉的独立库更便于审查。

## 后果

### 正面

- Kotlin + Compose 与 Android 原生能力集成直接；
- 单模块降低初期开发与 CI 成本；
- 领域逻辑可脱离设备进行测试；
- WorkManager 和 Room 能支撑离线优先和可恢复任务。

### 代价与风险

- 单模块在规模变大后需要主动维护包边界；
- Compose 与高德 `MapView` 需要 `AndroidView` 互操作；
- 需同时处理 API 26–27 的图片解码/存储权限分支；
- Hilt/KSP/Room 会带来一定构建复杂度，需在 CI 中验证。

## 待验证事项

- 在 CI 中确认 Kotlin、AGP、Compose、Hilt/KSP 和 Android SDK 版本的兼容组合；
- 在 API 26 和当前最新 Android 版本上验证图片解码、媒体权限与保存路径分支；
- 以原型验证 `AndroidView` 内生命周期正确的 `MapView` 封装与性能。
