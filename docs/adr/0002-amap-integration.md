# ADR-0002：高德地图与逆地理编码接入

- 状态：已接受；M2.5 的 Search 逆地理编码已实现，M2.6 地图已按“地图/搜索/定位聚合包”方案实现（2026-12-18）
- 日期：2026-12-17
- 关联文档：[PRD](../01-prd.md)、[技术架构](../02-architecture.md)、[ADR-0001](./0001-technology-stack.md)
- 决策范围：地图 SDK、逆地理编码、运行时 Key、隐私合规、坐标转换和地图渲染方式

## 背景

v0.1.0 需要在 Android 原生应用内提供：

- 足迹地图：展示已识别行程中带 GPS 的照片点位和按时间顺序的连线；
- 按年份筛选；
- 对地点簇进行逆地理编码，显示可读地点名；
- 兼容“用户自备高德 Key、代码中不内置公共 Key”的产品要求；
- 不申请实时定位权限，只读取照片中的位置元数据；
- 高德 SDK 的隐私合规要求；
- 只保证中国大陆的地图/地名能力。

初步方向是使用高德 Android SDK，而不是 WebView/JS API。本 ADR 记录该选择的理由、运行时 Key 的方式和验证项。

## 决策

### SDK 与依赖

- 地图、搜索与定位组件使用高德官方聚合包 `com.amap.api:3dmap-location-search:11.3.100_loc11.3.101_sea9.8.1`（地图 11.3.100、定位 11.3.101、搜索 9.8.1），替代 M2.5 单独使用的 `search:9.7.1`；
- 选用聚合包的原因：单独的 `3dmap:10.0.600` 与 `search:9.7.1` 同时依赖会产生 `AMapUtilCoreApi` / `NetProxy` 等同名类冲突；高德官方对同时使用地图与搜索推荐聚合包；
- **聚合包会带入 Location SDK**，因此修订 M1 时“不引入定位 SDK”的初始假设。应用仍不声明 `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`，不申请实时定位，不创建 `AMapLocationClient` 或调用定位查询；定位组件仅作为聚合包内的依赖存在；
- 版本：实现时选择 Maven Central 上的最新稳定聚合包；升级前复核地图/搜索 API、隐私接口与 APK 体积。M2.6 选用的聚合包会在 debug APK 中带入地图与定位原生库，APK 体积明显增加。

### Key 与初始化

- 用户自行申请**Android 平台 SDK Key**，在设置页输入；
- 应用不在代码或构建产物中写入项目方的公共 Key；
- 使用高德官方运行时接口：
  - `MapsInitializer.updatePrivacyShow/Agree` 与 `MapsInitializer.setApiKey(key)`；
  - `ServiceSettings.updatePrivacyShow/Agree` 与 `ServiceSettings.getInstance().setApiKey(key)`；
- 同一个 Android 平台 Key 目标上同时用于地图和搜索；M2.6 已实现同一 Key 的代码路径，真机验证仍待完成。若聚合包或当前版本不支持同一 Key，则退回“两个 Key”的配置，或改用 Web 服务逆地理编码，并记录新 ADR；
- Key 注册依赖“应用包名 + 签名证书 SHA1”。设置页展示当前安装包的包名和签名 SHA1，帮助用户向高德控制台注册 Key；
- 用户必须在高德控制台把 Key 绑定到当前应用；更换签名证书或包名后需要重新申请 Key；
- 修改 Key 后，如果高德 SDK 无法在进程内可靠重初始化，应用提示用户重启；具体行为在 spike 中验证；
- Key 通过 `SecretStore` 加密保存（见 [ADR-0003](./0003-local-data-and-secrets.md)）。

### 隐私合规与初始化时序

在任何高德组件初始化前：

1. 用户已在应用内阅读并同意包含高德地图、搜索 SDK 的联网说明；
2. 调用地图的 `MapsInitializer.updatePrivacyShow(...)` 和 `MapsInitializer.updatePrivacyAgree(...)`；
3. 调用搜索的 `ServiceSettings.updatePrivacyShow(...)` 和 `ServiceSettings.updatePrivacyAgree(...)`；
4. 识别用户 Key 是否已配置；未配置时不初始化高德组件，UI 显示配置引导；
5. 设置地图与搜索的 API Key（`MapsInitializer.setApiKey`、`ServiceSettings.setApiKey`）；
6. 再创建 `MapView` 或 `GeocodeSearch`。

如果用户未同意、没有 Key、没有网络，应用不能自动调用高德；地图和地点名显示降级状态。高德 SDK 自身的数据处理以其隐私政策为准，应用必须在隐私说明中披露。M2.6 在初始化中调用 `AMapUtilCoreApi.setCollectInfoEnable(false)` 作为最小化采集的尽力设置；其实际效果仍需真机抓包/厂商确认，不能据此宣称关闭了全部高德数据采集。

### 地图页面

- 使用 `AndroidView` 承载高德 `MapView`，并正确转发 Activity/Fragment 生命周期；
- 使用高德 **海量点图层**（`MultiPointOverlay` / `MultiPointItem`）显示照片点位，以避免大量 Marker 造成性能问题；
- 每条行程按时间顺序连接照片坐标，使用 `Polyline` 绘制路线；
- 年份筛选通过重新设置海量点和路线数据实现；
- 初始视野自动覆盖当前筛选数据的范围；
- 点位点击详情（缩略图/时间）是 P1 候选，不在 v0.1 验收范围；点击能力后续可通过海量点的点击回调实现；
- 地图页不显示“推测位置”点位。

### 逆地理编码

- 使用 `GeocodeSearch.getFromLocation(...)`；其同步版本可在后台任务中调用；
- 查询使用 `GeocodeSearch.GPS` 坐标类型，或统一转换为高德坐标后使用 `GeocodeSearch.AMAP`；实现时选择一种并保持测试覆盖；
- 以“地点簇代表点”为单位请求，而不是每张照片请求；
- 请求前先查本地 `LocationCache`，同一缓存键不重复请求；
- 标签优先级：附近 AOI/POI 名称（在可靠半径内）→ 街道/乡镇 → 区县 → 城市；具体返回字段和半径在 spike 中确认；
- 请求失败、无 Key、未同意或配额不足时，地点保持“位置未解析”，不阻塞时间轴、九宫格等其他功能；
- 请求限频、串行或小并发，避免高德配额突发消耗；
- v0.1 不添加针对境外的地名/地图适配；坐标会按现有能力传给高德，失败时降级。只保证中国大陆的验收与文案。

### 坐标

- EXIF GPS 保存为 WGS84（设备的原始 GPS）；
- 高德地图的 `LatLng` 在境内需要 GCJ-02，地图边界层使用自研 `Wgs84ToGcj02` 转换；
- 逆地理编码使用 SDK 的 GPS 坐标类型或显式转换，只能选一种实现并统一测试；
- 坐标转换只用于地图展示/请求，不修改照片中的原始 GPS，也不改变本地索引中的 WGS84 值；
- 为坐标转换提供纯 Kotlin 单元测试（境内典型点、边界和无 GPS 情况）。

## 备选方案

### WebView + 高德 JS API

- 优点：运行时 Key 方便、无需 Native Map SDK；
- 不选原因：地图交互、性能、Compose 集成和 JS 安全密钥配置更复杂；v0.1 选择原生地图。若运行时 Key spike 无法通过，可作为回退方案。

### Android SDK + 构建期 Key

- 优点：初始化简单、符合官方常见示例；
- 不选原因：与“用户自备 Key”和开源 APK 的目标冲突；用户下载安装包后无法直接配置。只有在运行时 Key 不可行时才考虑，并需要明确改产品要求。

### Web 服务逆地理编码 + 原生地图

- 优点：逆地理编码接口简单，容易缓存；
- 代价：用户需要同时提供 Android SDK Key 和 Web 服务 Key，配置门槛更高；v0.1 优先使用 Search SDK，避免双 Key。

## 后果

### 正面

- 地图和逆地理编码在一个原生 SDK 体系内完成；
- 运行时 Key 符合开源和隐私要求；
- 海量点图层能承载大量 GPS 点；
- 不引入运行时定位和定位权限；M2.6 起聚合包内含 Location SDK，但不创建定位客户端、不请求定位。

### 代价与风险

- Key 注册依赖包名和 SHA1，用户配置门槛不低；
- 需要在设置页清楚展示包名/SHA1 和注册步骤；
- 运行时 Key 与隐私合规时序必须通过 spike 验证，否则需回退；
- 高德 SDK 体积、隐私披露和可能的数据采集需要持续关注；
- 逆地理编码的配额与调用次数需要缓存和限频；
- 境外能力没有产品承诺，可能返回空或错误。

## 验证项（M2 之前完成）

- **S-AMap-1**：无 manifest Key 时，在测试 Key 已配置的情况下，地图/搜索是否可用；确认 `MapsInitializer.setApiKey` 和 `ServiceSettings.setApiKey` 的调用顺序；
- **S-AMap-2**：同一个 Android 平台 Key 是否同时满足地图和 `GeocodeSearch`；
- **S-AMap-3**：高德合规接口与 `AMapUtilCoreApi` 最小化采集设置的实际效果；
- **S-AMap-4**：`MultiPointOverlay` 在 1,000/5,000 点下的渲染和缩放性能；
- **S-AMap-5**：`GeocodeSearch.getFromLocation` 的返回字段、标签策略、超时/错误行为；
- **S-AMap-6**：Key 在设置页变更后的生效方式（即时/重启）。

上述验证需要项目所有者提供一个**测试用高德 Android Key**；该 Key 只用于开发测试，不提交到仓库。

## M2.5 实施记录（2026-12-17）

已完成（真机行为仍待 #9 验证）：

- 逆地理编码使用 `com.amap.api:search:9.7.1` 的同步 `GeocodeSearch.getFromLocation`，`RegeocodeQuery` 使用 `GeocodeSearch.GPS`、500m 查询半径，并设置 `extensions = GeocodeSearch.EXTENSIONS_ALL`（否则高德不返回 POI/AOI）；
- 初始化顺序为 `ServiceSettings.updatePrivacyShow` → `updatePrivacyAgree` → `setApiKey` → 创建 `GeocodeSearch`；未同意或无 Key 时不初始化、不请求；
- Key 通过 Android Keystore AES-256-GCM 加密后保存在独立 DataStore；隐私同意和最近一次解析错误保存在普通 DataStore；
- `search:9.7.1` 是普通 JAR，没有 AAR Manifest；应用自行声明 `INTERNET` 和 `ACCESS_NETWORK_STATE`；M2.5 时没有引入 Location SDK（M2.6 起改用聚合包，见下）；
- 地点标签初始可靠半径 500m、AOI 使用中心点距离、POI 使用 `getDistance()`（-1 忽略）、半径内最近、并列优先 AOI；回退顺序和标题/地点数实现见算法文档 §3.3–§3.4；
- 高德错误按 Key/配置（永久）、配额、网络/超时/服务（临时）分类，永久错误停止本批次，临时错误最多自动重试 2 次；设置页显示最近错误并支持手动重试；
- 同一个 Android 平台 Key 目前只验证了 Search 代码路径；地图尚未接入；
- 初始化与重新初始化行为（S-AMap-1/2/6）仍需真机验证。

### M2.6 地图 SDK 依赖决策（2026-12-18 已定）

M2.5 曾发现 `com.amap.api:3dmap:10.0.600` 与 `com.amap.api:search:9.7.1` 存在 `AMapUtilCoreApi` / `NetProxy` 同名类冲突。M2.6 在三个候选中选择方案 1：

1. **采用 `3dmap-location-search` 聚合包（已采用）**：与官方同时使用地图/搜索的推荐一致，避免手工类去重；代价是带入 Location SDK 和更大的 APK；运行时仍不申请定位权限、不调用定位功能；
2. 地图使用 `3dmap`、逆地理改用高德 Web 服务 API（未采用）：用户需要另配 Web 服务 Key，增加配置门槛；
3. 对两个独立 JAR 做类去重/裁剪（未采用）：非标准、升级维护风险高。

### M2.6 实施记录（2026-12-18）

- 依赖切换到 `com.amap.api:3dmap-location-search:11.3.100_loc11.3.101_sea9.8.1`，移除独立 `search` 依赖；
- `AmapSdkInitializer` 的初始化顺序扩展为：Search 隐私同意 → Map 隐私同意 → `AMapUtilCoreApi.setCollectInfoEnable(false)` → `MapsInitializer.initialize(context)` → Search/Map 设置 Key → 允许创建 `GeocodeSearch`/`MapView`；仍由同一把用户自备 Android 平台 Key 驱动地图与搜索，Key 更换需要重启；
- 真机白屏排查发现：`MapsInitializer.setApiKey` 会把 Key 写入 `MapsInitializer.initialize(context)` 设置的全局 Context；如果未先 `initialize`，该调用会静默不生效，`MapView` 不报异常但底图为空。M2.6 已补上该初始化顺序；
- 足迹页使用 `AndroidView` + `MapView`，地图生命周期转发到 Activity；`setMyLocationEnabled(false)`、关闭定位按钮；海量点图层展示真实 GPS 照片，`Polyline` 按行程顺序连线；不显示无 GPS、推断位置、非行程照片或隐藏行程；
- 年份筛选在纯领域层 `FootprintYearFilter` 实现；仅展示年份过滤后的点位/连线；初始视野覆盖筛选后的全部点；
- 展示层用 `Wgs84ToGcj02` 把 WGS84 照片坐标转换为 GCJ-02，数据库与原始照片坐标不变；纯 Kotlin 单测覆盖北京、上海、境外与 GeoPoint 重载；
- 地图页的 Key/同意/无 GPS/无网络/SDK 初始化失败/需重启状态均有提示；未配置或未同意时不创建 `MapView`；
- 真机地图加载、同一 Key 双 SDK、隐私接口顺序和最小化采集效果仍待真机验收（#16 / #9）。

## 参考资料

- [获取 Key（Android 地图 SDK）](https://lbs.amap.com/api/android-sdk/guide/create-project/get-key)：Key 绑定包名和 SHA1，一个 Key 只能用于一个应用；
- [开发注意事项（隐私合规接口）](https://lbs.amap.com/api/android-sdk/guide/create-project/dev-attention)；
- [MapsInitializer API](https://a.amap.com/lbs/static/unzip/AMap_Android_API_3DMapLite_Doc/com/amap/api/maps/MapsInitializer.html)：`setApiKey` 动态设置 API Key；
- [ServiceSettings API](https://a.amap.com/lbs/static/opnavi_resources/unzip/AMap_Android_API_Search_Doc/com/amap/api/services/core/ServiceSettings.html)：`setApiKey`、隐私合规接口；
- [GeocodeSearch API](https://a.amap.com/lbs/static/opnavi_resources/unzip/AMap_Android_API_Search_Doc/com/amap/api/services/geocoder/GeocodeSearch.html)；
- [Mass Points Overlay](https://lbs.amap.com/api/maps-sdk-for-android/guide/draw-on-map/mass-points-overlay)；
- [高德 Geocoding API 文档](https://lbs.amap.com/api/web-service/guide/georegeo)：境外逆地理编码需单独申请权限，属于付费能力（v0.1 不承诺境外）。
