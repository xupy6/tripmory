# 技术架构设计：途忆 Tripmory v0.1

| 项目 | 内容 |
| --- | --- |
| 文档版本 | v0.1（M1 基线） |
| 状态 | 已评审通过（2026-12-17） |
| 日期 | 2026-12-17 |
| 适用版本 | v0.1.0 |
| 关联文档 | [项目章程](./00-project-charter.md)、[PRD](./01-prd.md) |
| 架构决策 | [ADR-0001](./adr/0001-technology-stack.md)、[ADR-0002](./adr/0002-amap-integration.md)、[ADR-0003](./adr/0003-local-data-and-secrets.md) |

> 本文描述 v0.1.0 的实现结构。功能口径以 PRD 为准；实现细节可以调整，但涉及用户可见行为时要回到 PRD 评审。

## 1. 目标与约束

v0.1.0 的技术目标：

- 在 Android 上完成“扫描照片 → 自动识别行程 → 按天回看 → 生成九宫格和文案 → 保存/分享”的本地闭环；
- 算法可在不依赖 Android 的 JVM 上测试；
- 照片像素不离开设备；
- 高德和 LLM 使用用户自备 Key，不引入后端；
- 地图、相册读取、后台任务在 Android 权限和系统版本差异下可控降级；
- 为后续版本保留扩展点，但不提前实现印章册、OCR、云同步等功能。

基础决策见 [ADR-0001](./adr/0001-technology-stack.md)：Kotlin、Jetpack Compose、单 Gradle 模块、minSdk 26、不使用 Google Play 服务。

## 2. 架构总览

```mermaid
flowchart LR
    subgraph 应用进程
        UI["Compose UI"] --> VM["ViewModels"]
        VM --> DOMAIN["core/domain 纯逻辑"]
        VM --> REPO["Repositories"]
        REPO --> DB["Room 索引"]
        REPO --> PREFS["DataStore / SecretStore"]
        REPO --> MEDIA["MediaStore + ExifInterface"]
        REPO --> IMAGE["图片解码 / 渲染"]
        SCAN["ScanWorker"] --> MEDIA
        SCAN --> DOMAIN
        SCAN --> DB
        LOC["LocationWorker"] --> REPO
        MAP["MapView via AndroidView"] --> REPO
    end
    REPO --> AMAP["AMap Map + Search SDK"]
    REPO --> LLM["LLM HTTP 客户端"]
    REPO --> OUT["相册写入 / 系统分享"]
    AMAP --> AMAPSVC["高德服务"]
    LLM --> LLMSVC["用户配置的 LLM 服务"]
```

分层原则：

- `core/domain` 不依赖 Android、Room、高德或网络；
- `Repositories` 是界面和平台实现之间的边界；
- 外部服务（高德、LLM）都通过接口调用，测试可以替换为 fake；
- 应用没有自己的后端。

## 3. 代码组织

MVP 使用单个 Gradle 模块 `:app`，按功能与层组织包。示例结构：

```text
dev.tripmory
├── app/                 # Application、MainActivity、导航、Hilt 模块
├── core/
│   ├── domain/          # 纯 Kotlin：模型、行程识别、位置推断、选片、ID
│   ├── data/            # Room、DataStore、MediaStore、AMap、LLM、Repository
│   ├── ui/              # 主题、通用组件
│   └── common/          # 时间、日志、结果类型
└── feature/
    ├── onboarding/      # 隐私说明、权限
    ├── trips/           # 行程列表
    ├── tripdetail/      # 按天时间轴、地点分组、隐藏
    ├── map/             # 足迹地图
    ├── create/          # 九宫格、文案、保存/分享
    └── settings/        # Key、已隐藏行程、隐私、关于
```

约束：

- `core/domain` 不引用 Android API；
- `feature/*` 之间不直接依赖，共享能力放 `core`；
- 页面 ViewModel 通过用例或 Repository 获取数据；
- 外部服务调用不在 Compose 页面里直接发生。

## 4. 页面、导航与状态

导航路由暂定：

| 路由 | 页面 |
| --- | --- |
| `onboarding` | 首次隐私与权限说明 |
| `trips` | 行程列表（主导航） |
| `trip/{tripId}` | 行程详情 |
| `create/{tripId}` | 九宫格与文案创作 |
| `map` | 足迹地图（主导航） |
| `settings` | 设置（主导航；M2.3 暂将“已隐藏行程”列表并入本页） |

界面采用 iOS 风格的视觉语言（白底、系统蓝、大标题、圆角卡片、自绘底部 Tab），并保留系统暗色模式；不使用 Apple 商标或素材，见 [ADR-0004](./adr/0004-visual-language.md)。

状态约定：

- 每个页面一个 ViewModel，对外暴露不可变 `UiState`（StateFlow）；
- 一次性事件（导航、Snackbar）通过 `Channel`/`SharedFlow` 发送；
- 扫描状态由 WorkManager 的 `WorkInfo`/进度 + Room 数据驱动，不在 ViewModel 内另存一份；
- 页面离开后可恢复的 ID（tripId 等）放入 `SavedStateHandle`；
- 生成中的九宫格页面可以取消；离开页面不应留下未完成的导出文件。

关键页面状态：

- **行程列表**：未扫描、权限不足、扫描中（带进度/取消）、成功、空结果、错误、离线但已有结果；
- **行程详情**：加载中、正常、地点名未解析、文件不可用、隐藏结果；
- **地图**：未配置 Key、未同意高德说明、加载中、无 GPS、无网络、正常；
- **创作**：选择/分析中、选出不足 9 张、绑定/生成中、完成、保存/分享结果；
- **设置**：Key 配置状态、未验证/验证失败、隐私说明、清除索引确认。

## 5. 数据模型

### 5.1 实体关系

```mermaid
erDiagram
    PHOTO ||--o{ TRIP_PHOTO : "member"
    TRIP ||--o{ TRIP_PHOTO : "contains"
    TRIP ||--o{ PLACE_GROUP : "groups"
    PLACE_GROUP ||--o{ TRIP_PHOTO : "contains"
    TRIP ||--o| HIDDEN_TRIP : "may be hidden"
    PHOTO {
        long mediaId PK
        string contentUri
        long takenAtEpochMs
        string takenAtSource
        double latitude
        double longitude
        boolean hasGps
        boolean isScreenshot
    }
    TRIP {
        string id PK
        long startAt
        long endAt
        int photoCount
        int dayCount
        string title
        long coverPhotoId
        string primaryPlaceGroupId
    }
    TRIP_PHOTO {
        string tripId PK
        long mediaId PK
        int sortOrder
        string dayKey
        string placeGroupId
        string locationSource
    }
    PLACE_GROUP {
        string id PK
        string tripId
        string dayKey
        long startAt
        long endAt
        double representativeLat
        double representativeLng
        string cacheKey
        string label
        string city
        string labelStatus
    }
    HIDDEN_TRIP {
        string tripId PK
        long startAt
        long endAt
        string titleSnapshot
        long hiddenAt
    }
    LOCATION_CACHE {
        string cacheKey PK
        string label
        string city
        string district
        long fetchedAt
    }
    SCAN_META {
        int id PK
        long rangeStartMs
        long rangeEndMs
        long completedAtMs
        int scannedCount
        int skippedCount
    }
```

### 5.2 实体说明

**PhotoEntity / `photos`**

- 主键：MediaStore 媒体 ID；另存 `contentUri`；
- 保存从照片读取的元数据：拍摄时间、时间来源、WGS84 坐标、是否带 GPS、宽高、方向、MIME、文件大小、是否疑似截图；
- 不保存照片 BLOB；不写入应用私有目录的副本；
- 索引按拍摄时间、媒体 ID、是否带 GPS 建索引，支持扫描范围查询和地图数据读取；
- 照片被系统删除后，读取失败要能被识别并从结果中排除。

**TripEntity / `trips`**

- 主键 `id` 由行程照片成员集合计算（见算法文档）；
- 保存起止时间、照片数、天数、封面照片、主地点簇 ID、可空的标题；
- **只保存最近一次成功扫描的结果**；成功扫描完成后在事务中替换，扫描失败/取消时保留旧结果；
- 标题在位置解析成功后更新；未解析时由 UI 按日期回退显示。

**TripPhotoEntity / `trip_photos`**

- 记录行程成员、顺序、所属日期和地点簇、照片位置来源（精确/推测/未知）；
- 支撑时间轴查询和九宫格候选集。

**PlaceGroupEntity / `place_groups`**

- 由同一天的 GPS 点按连续空间聚类得到；
- 保存代表点、缓存键、标签、城市、解析状态；
- 标签解析不会改变地点簇的成员关系（除非后续版本显式允许合并）。

**HiddenTripEntity / `hidden_trips`**

- 按稳定 `tripId` 保存隐藏记录和快照；
- 不随行程表替换而删除；用户恢复时显式删除；
- 隐藏记录不参与列表/地图查询；
- 不保留照片引用，不删除照片。

**LocationCacheEntity / `location_cache`**

- 按坐标缓存键缓存高德逆地理编码结果；
- 与照片、行程解耦，可复用，也随“清除本地索引/缓存”一起清除。

**ScanMetaEntity / `scan_meta`**

- 单行记录最近一次成功扫描的范围、完成时间和扫描/跳过数量；
- 行程识别和列表据此知道当前结果对应的范围，扫描失败/取消时不更新；
- 由 M2.2 实现补充；照片索引跨范围累积，行程派生表只保留当前成功扫描。

### 5.3 扫描范围语义（设计决定）

- 一次扫描选择一个日期范围；最近一次**成功**的扫描结果构成行程列表与地图的“当前结果”，其范围与计数记录在 `scan_meta`；
- 扫描范围支持最近 1 / 3 / 6 个月、最近 1 年和自定义起止日期；自定义结束日包含全天，开始日不得晚于结束日，由 `ScanRangeSelection` + `ScanDateRanges` 转成半开区间后传给 Worker；
- 扫描失败或取消时，当前结果保持为上一次成功结果；
- 照片元数据索引可累积多个扫描范围，用于后续扫描复用；但行程、地点簇等派生表只保留当前成功扫描；
- 隐藏记录跨扫描保留，并与稳定行程 ID 匹配；
- 这一语义对应 PRD 中的“当前扫描结果”。如果产品希望列表累积多个范围，需要另开需求评审。

## 6. 关键流程

### 6.1 扫描

```mermaid
sequenceDiagram
    actor U as 用户
    participant UI as UI
    participant WM as WorkManager
    participant W as ScanWorker
    participant MS as MediaStore
    participant E as ExifInterface
    participant DB as Room
    participant D as core/domain

    U->>UI: 选择范围并开始扫描
    UI->>UI: 检查/请求照片与媒体位置权限
    UI->>WM: 以 Replace 策略入队唯一任务 scan
    WM->>W: 运行
    W->>MS: 查询范围内图片（分页）
    W->>E: 读取所需 EXIF
    W->>DB: 分批 upsert 照片元数据、写入进度
    W->>D: 行程识别、地点分组
    D-->>W: 行程与成员结果
    W->>DB: 事务替换 trips/trip_photos/place_groups，更新当前范围
    W->>WM: 如已配置高德 Key 且已同意，入队 LocationWorker
    W-->>UI: 进度/完成
```

- UI 在入队前检查权限；Worker 内部再次验证权限和输入，避免竞态；
- 扫描分页读取，例如每批 100–200 张，批次大小在实现时压测；
- 进度可以按“已读取/总候选数”报告；
- 读取和 EXIF 解析失败按单张跳过，并累计数量；
- **只有完整成功后才替换派生结果**；取消/异常不破坏旧结果；
- 如扫描过程中存储权限被撤销，Worker 失败并保留旧结果；
- 触发“清除本地索引”会取消正在运行的扫描/位置任务。

### 6.2 地点解析

- 触发条件：扫描成功且高德 Key 已配置、已同意联网说明；或用户在设置中完成配置；
- 启动 `LocationWorker`，读取当前未解析的 `PlaceGroup` 和行程主地点；
- 以地点簇为单位调用 `GeocodeSearch`，而不是照片级调用；
- 结果写回 `LocationCache` 和 `PlaceGroup`，行程标题/地点数随之更新；
- 失败、无网络、无 Key、配额错误时保留未解析状态，不阻塞其他功能；UI 提供重试入口；
- 高德 SDK 初始化和 Key 设置见 [ADR-0002](./adr/0002-amap-integration.md)。

### 6.3 九宫格生成

1. 用户从行程详情进入创作页；
2. ViewModel 读取当前行程照片、地点簇和文案模板数据；
3. 在 IO 线程选出候选、分析图片特征、选出 9 张；
4. UI 先显示 9 张缩略图预览；
5. 用户触发保存/分享时，再生成 9 张独立图片和拼图文件；
6. 写文件成功后提供分享；失败可重试。

选片与渲染规则见 [算法设计](./03-algorithm-design.md)。九宫格生成不经过 WorkManager 持久化，页面退出即取消；已经保存的文件不受影响。

### 6.4 文案

- 本地模板先立即可用；
- 如 LLM 已开启、Key 已配置、已同意联网说明，则异步生成候选文案；返回后替换未编辑的初始模板；
- 生成期间用户已经手动编辑时，不自动覆盖用户内容；
- 失败、超时、无 Key、关闭 LLM 时保留模板/已编辑内容；
- 请求只包含行程文本元数据，不包含照片或精确 GPS；
- 具体接口和提示词见 [算法设计](./03-algorithm-design.md) 与后续实现 issue。

### 6.5 地图

- `MapScreen` 通过 `AndroidView` 创建 `MapView`，并把 Activity 的 resume/pause/destroy 转发给 `MapView`；
- 地图数据只来自当前扫描结果中的已识别行程：`MapDao` 连接 `trip_photos`、`trips`、`photos`，排除 `hidden_trips`、`hasGps = 0`、坐标为空或 `(0,0)` 占位值；无 GPS、推断位置、非行程照片不进入地图；
- 地图数据准备（年份筛选、行程分组）是纯逻辑，JVM 测试；展示层用 `Wgs84ToGcj02` 转成 GCJ-02，数据库中的坐标仍保持 WGS84；
- 使用 `MultiPointOverlay` 展示点位、`Polyline` 展示每条行程的连线；单点用 `newLatLngZoom`，多点用 `LatLngBounds` 适配视野；
- Key 缺失或未同意高德说明时，不初始化高德组件、不创建 `MapView`，显示“去设置”引导；无 GPS 时显示空状态；无网络时在地图上显示提示条；SDK 初始化失败/更换 Key 需重启时显示对应错误；地图页禁用我的位置按钮与实时定位；
- 切换年份只更新叠加层和相机，不重建整个应用状态；
- 地图页的 Key 与隐私同意复用 M2.5 的设置与初始化器；地图初始化必须先设隐私同意并调用 `MapsInitializer.initialize(context)`，再 `setApiKey`，否则 Key 不会写入、MapView 会空白；详细实现约束见 [ADR-0002](./adr/0002-amap-integration.md)；
- 地名解析默认使用无需 Key 的免费 BigDataCloud 反向地理编码（城市/区/街道）；高德 Key 可选，已配置且同意联网时优先高德获取更精细 POI，失败回退免费 API；只需联网同意，不需要保存 Key；
- 照片 GPS 的读取、行程识别、地点分组、行程卡地点数与未解析地点的 GPS 坐标展示不依赖任何外部 API；无 Key 时足迹页显示本地足迹示意图；
- 行程详情的 GPS 地点组可点击进入足迹页：`placeGroupId` 随路由参数传入 `MapViewModel`，地图保留全部点位并以蓝色高亮点聚焦该地点组；`清理聚焦`恢复全览；
- 无 Key/未联网/地图不可用时，足迹页用 `LocalFootprintMap` 在本地 Canvas 上按经纬度投影绘制真实 GPS 点位与行程连线（不显示底图），并支持聚焦高亮；高德 API 仅用于真实地图底图和更精细的中国 POI 地名；默认地名来自免费 BigDataCloud API，需用户同意联网；
- 视觉采用 Haze 1.0.0 的悬浮圆角玻璃底栏（`Modifier.haze` / `hazeChild`），页面通过 `GlassTabBarDefaults.contentClearance` 避让；极简界面移除了可见诊断/调试信息；见 [ADR-0005](./adr/0005-liquid-glass.md)；
- AI 旅行总结（M3.1）：`TravelSummaryRepository` 汇总未隐藏行程 + 照片分类；`TravelSummaryCopy` 生成只基于真实数据的离线总结与提示词；`DeepSeekTextService` 在设置页配置 DeepSeek API Key 后调用 DeepSeek Chat Completions（Key 加密存本机），失败或无 Key 保留离线文案；见 [ADR-0008](./adr/0008-ai-summaries.md)、[ADR-0009](./adr/0009-deepseek-ai.md)；
- 照片查看器（M3.7）：`TripPhotoViewer` 以单张 1600px AsyncImage 为主图，`transformable` 支持 1–5 倍缩放/拖动；同时用 96px 小图 + Palette 提取主题色作为背景渐变；`PhotoCaptionViewModel` 调用 DeepSeek 生成单图配文；各入口注入同一路由下的配文 ViewModel；
- 年度回顾（M3.7）：`YearReviewViewModel` 从年度汇总读取旅程、照片预览、地点/分类，生成 5 页 `YearReviewPage`；`YearReviewScreen` 用 HorizontalPager 实现贺卡式全屏分镜、自动播放/滑动、分页圆点和重播；入口在总结页年度模式；
- 朋友圈文案（M3.5）：行程详情右上角入口 → `moments/{tripId}`；`MomentsViewModel` 从 TripDetail 取标题/天数/地点/照片，按 9 张均匀抽样；`MomentsCopy` 生成三版离线文案与 DeepSeek 提示词，解析 `---` 分隔的三条结果；复制用系统剪贴板、分享用系统分享面板；AI 复用设置页 DeepSeek Key；
- 回忆合集（M3.0）：Room v5 新增 `photo_categories`（mediaId + categoryId + confidence），通过外键随照片删除级联；`PhotoClassificationWorker` 用捆绑模型的 ML Kit Image Labeling 离线识别当前行程照片（无需 Key/网络），分批处理、可恢复、WorkManager 重试；`MemoryCategoryMatcher` 纯函数把英文标签 + 平均亮度映射到美食/海边和湖/雪景/夜景（最多 2 类），未命中写哨兵类别避免重复识别；`MemoryCollectionsRepository` 提供合集计数/封面/详情流；见 [ADR-0007](./adr/0007-memory-collections.md)；

## 7. 后台任务与并发

- **ScanWorker**：
  - 唯一工作名 `scan`，使用 `ExistingWorkPolicy.REPLACE`；
  - Worker 输入只包含日期范围和请求标识，不包含 Key；
  - 使用 `setProgress` 或可观察的 Room 状态报告进度；
  - 结果提交是事务性的；
  - 用户取消调用 `cancelUniqueWork`。
- **LocationWorker**：
  - 唯一工作名 `location-enrichment`；
  - 有网络约束；
  - 与当前扫描结果的标识绑定，避免旧结果已经替换后旧任务还写入；
  - 对高德错误区分永久（Key 无效/权限）和临时（网络/超时）；永久错误不无限重试。
- 图片选片和九宫格生成在 ViewModel/用例层用协程执行，使用可取消的 IO 调度；
- 所有耗时操作必须可取消；主线程禁止解码全尺寸图片、数据库大批量读写和网络请求；
- 使用 Hilt 注入 `CoroutineDispatcher`、`Clock`、`TransactionRunner`、Repository 接口，方便测试。

## 8. Android 集成

### 8.1 权限

根据 Android 版本使用不同权限模型：

| 用途 | 权限 | 版本/说明 |
| --- | --- | --- |
| 读取照片 | `READ_MEDIA_IMAGES` | Android 13+ |
| 部分照片访问 | `READ_MEDIA_VISUAL_USER_SELECTED` | Android 14+；与照片权限一起声明、请求，支持“仅选择部分照片” |
| 读取照片 | `READ_EXTERNAL_STORAGE` | Android 12 及以下，`maxSdkVersion=32` |
| 读取照片内 GPS | `ACCESS_MEDIA_LOCATION` | Android 10+；**不是实时定位**，只读取照片共享集合中的地理位置元数据 |
| 保存导出图片 | `WRITE_EXTERNAL_STORAGE` | Android 9 及以下，`maxSdkVersion=28` |
| 网络 | `INTERNET` | 必需 |
| 网络状态 | `ACCESS_NETWORK_STATE` | 供网络/地图/WorkManager 使用 |

`ACCESS_MEDIA_LOCATION` 的 [Android 官方定义](https://developer.android.com/reference/android/Manifest.permission#ACCESS_MEDIA_LOCATION)是“允许应用访问用户共享集合中保存的地理位置”，保护级别为 dangerous；它不授予获取当前实时位置的能力。

不使用：`ACCESS_FINE_LOCATION`、`ACCESS_COARSE_LOCATION`、相机、通讯录。应用不获取当前实时位置。

> 技术评审发现：Android 10+ 读取照片中已有 GPS 需要 `ACCESS_MEDIA_LOCATION`（dangerous）。PRD 的 FR-01 已补充说明：该权限只用于照片内的位置元数据，不用于实时定位；拒绝后仍可完成不依赖 GPS 的功能。

权限流程：

- 首次扫描前说明“读取照片”和“读取照片中的位置信息”的区别；不在启动时直接弹权限；
- 在 Android 14+ 同时请求部分照片访问权限，能够识别“仅部分照片”状态；
- 用户拒绝或撤销权限后，界面显示当前可读范围/引导，不虚报扫描了全部照片；
- 保存导出图片在旧版本上请求写权限，且只在用户触发保存时请求。

### 8.2 MediaStore 与 EXIF

- 通过 `ContentResolver`/`MediaStore` 分页查询图片元数据；
- GPS 和时间优先读取 MediaStore 可用字段，再按需用 `ExifInterface` 读取 `DateTimeOriginal` 等 EXIF 字段；
- 读取照片位置依赖 `ACCESS_MEDIA_LOCATION`；权限被拒绝时视为无 GPS，不影响时间维度流程；
- Android 10+ 即使已授予 `ACCESS_MEDIA_LOCATION`，默认打开的照片流仍可能脱敏位置元数据；读取 EXIF 中的 GPS 时必须通过 `MediaStore.setRequireOriginal` 请求原始照片流；
- MediaStore 的 `LATITUDE`/`LONGITUDE` 为 `(0,0)` 时是占位值，与缺失或越界坐标一样视为无 GPS，不能当作“常驻地点”或旅行地点；
- MediaStore 不接受投影 `COUNT(*)`；进度不预先查询总数，按已读取张数显示不确定进度；
- 以 `takenAt` 的本地日历时间划分日期；v0.1 面向中国大陆，暂不做跨时区时间推断；
- 不依赖 Google 相册或 Play 服务；
- debug 构建在扫描成功后显示诊断：带定位照片数、是否推断出常驻地点、常驻地点 50 公里外的 GPS 照片数、识别出的旅行数，便于真机核验扫描与行程识别。

### 8.3 保存与分享

- Android 10+：通过 `MediaStore` 写入 `Pictures/Tripmory`；
- Android 8–9：在获得写权限后写入公共 Pictures 目录并触发媒体扫描；
- 分享：用 `FileProvider` 暴露应用生成的临时文件，通过系统分享面板发送图片和可选文本；
- 任何情况下都不做直接发布到社交平台的动作。

### 8.4 高德与 LLM

- 高德：见 [ADR-0002](./adr/0002-amap-integration.md)；M2.6 起地图与搜索共用用户自备的 Android 平台 Key，聚合包内含定位组件但应用不申请定位权限、不调用定位功能；
- LLM：使用 OkHttp 调用用户配置的 OpenAI 兼容 `chat/completions` 接口，使用 HTTPS，解析 `choices[0].message.content`；设置页可关闭 LLM。默认开启但只在 Key 已配置、已同意联网说明时发起请求；
- 不引入特定厂商 SDK；不对模型输出做未经用户确认的持久化。

## 9. 隐私与安全实现

- Key 通过 `SecretStore` 加密保存；禁止出现在日志、WorkManager 输入、崩溃信息、版本库；
- 应用关闭系统云备份；卸载/清除数据时删除本地索引与 Key；
- 严格限制网络调用：高德（地图瓦片、逆地理编码）和用户配置的 LLM；不接入广告、分析、崩溃上报 SDK；
- 首次使用高德或 LLM 前展示数据发送说明并记录同意状态；高德的说明同时覆盖地图瓦片与地点解析，并披露地图/搜索 SDK 提供方与用途；
- 聚合包含 Location SDK，但应用不声明精确定位/粗略定位权限、不请求实时定位；只读取照片内 GPS。`AMapUtilCoreApi.setCollectInfoEnable(false)` 作为最小化采集的尽力设置，实际效果未通过抓包验证，因此不宣称关闭了全部采集；
- 照片像素、缩略图、文件路径不离开设备；
- 使用 `android:usesCleartextTraffic="false"`，只允许 HTTPS 的 LLM 端点（开发调试如需 localhost HTTP，必须走 debug 配置）；
- 发布构建关闭调试日志或确保不记录敏感信息。

## 10. 性能与缓存

- 扫描分页处理，照片元数据读写批量提交；
- 九宫格选片先做廉价预筛选，再分析有限候选（见算法文档），不默认对所有照片做全尺寸解码；
- 位置按地点簇请求并缓存；同一缓存键不重复请求；
- 地图使用海量点图层，按年份筛选后批量更新图层；
- Room 查询按当前扫描、日期、行程建索引；
- 列表缩略图用 Coil 的磁盘/内存缓存，不把缩略图持久化进数据库；
- 所有与时间有关的目标在 [测试计划](./04-test-plan.md) 中测量。

## 11. 实施切片

以下切片用于 M2/M3 拆分 Issue；顺序可按风险调整，但每个切片都应保持可运行。

| 切片 | 产出 | 主要风险验证 |
| --- | --- | --- |
| S0 工程骨架 | 可构建的 Compose 应用、CI、基础导航、设置壳 | 工具链/依赖兼容 |
| S1 技术验证 | AMap 运行时 Key + 隐私接口；媒体位置权限读 GPS；WorkManager 取消 | 关键平台风险 |
| S2 扫描与索引 | 权限、MediaStore 扫描、Room 照片索引、进度/取消 | 大相册性能、部分授权 |
| S3 行程识别与列表 | 行程识别算法、行程卡片、空状态、隐藏/恢复 | 日常照片误判 |
| S4 时间轴与地点 | 地点分组、位置推断、AMap 反查、时间轴 | 网络/配额、推测标注 |
| S5 九宫格 | 选片、预览、导出、保存、分享 | 质量与内存 |
| S6 地图 | 海量点、连线、年份筛选、Key 引导 | 高德渲染与性能 |
| S7 文案与设置 | 模板、LLM、Key/开关、隐私页、清除索引 | 隐私与降级 |
| S8 收尾 | 验收、性能、发布文档、许可证/README | 发布评审 |

M2 的“可运行骨架”至少覆盖 S0–S5 的最小路径；具体里程碑在 M1 评审通过后细化。

## 12. 已采用的设计决定与 M2 验证项

以下决定在 M1 评审中采用；需要实测的部分在 M2 技术 spike 中完成。

1. **`ACCESS_MEDIA_LOCATION` 权限**：为读取 Android 10+ 照片内 GPS，采用该权限并向用户单独说明/请求；只读取照片内位置元数据，不获取实时位置。拒绝时仍可完成不依赖 GPS 的流程。
2. **AMap 运行时 Key 的可行性**：采用动态 Key 方案，不内置公共 Key；M2 需要用真实测试 Key 验证“无 manifest Key + 同一个 Key 用于地图和搜索”以及隐私合规接口顺序。验证失败时按 [ADR-0002](./adr/0002-amap-integration.md) 回退。项目所有者需为 M2 提供测试 Key。
3. **扫描范围语义**：采用“最新成功扫描的范围决定列表和地图”；隐藏记录跨扫描保留。
4. **常驻地点推断与时间阈值**：采用自动推断，不提供手动“常驻城市”覆盖；时间断层默认 **24 小时**（不是初稿的 12 小时，理由是避免夜间不拍照把一次旅行拆开）。当扫描范围不覆盖足够的日常照片时可能退化为时间切分；这是 v0.1 的已知限制。
