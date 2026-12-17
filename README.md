# 途忆 Tripmory

本地优先的开源 Android 旅行照片整理工具：从选定时间范围的相册照片中自动识别旅行，按天和地点回看，并生成朋友圈九宫格与文案。

> 仓库当前为私有开发状态，计划在 v0.1.0 验收后开源。当前处于 **M2 可运行骨架**阶段：已完成相册扫描、照片索引、行程识别、最小行程列表和隐藏/恢复；地点解析、地图、九宫格和 LLM 文案尚未实现。

## 当前进度

| 里程碑 | 状态 |
| --- | --- |
| M0 立项与需求评审 | 完成（需求基线、PRD、许可证） |
| M1 技术设计 | 完成（架构、算法、测试计划、ADR） |
| M2 可运行骨架 | 进行中（M2.1 工程骨架与 CI、M2.2 扫描/索引/行程列表、M2.3 隐藏/恢复已完成；后续切片进行中） |
| M3 功能完成 | 尚未开始 |
| M4 v0.1.0 发布 | 尚未开始 |

## 文档

- [项目章程](docs/00-project-charter.md)
- [产品需求文档](docs/01-prd.md)
- [技术架构](docs/02-architecture.md)
- [算法设计](docs/03-algorithm-design.md)
- [测试计划](docs/04-test-plan.md)
- [架构决策记录](docs/adr/README.md)

## 开发

当前可构建并安装带相册扫描和行程列表的 debug APK。

要求：

- JDK 17
- Android SDK Platform 35 与 Build-Tools 35.0.0
- Gradle 8.10.2（由仓库内的 wrapper 提供）

```bash
./gradlew lintDebug testDebugUnitTest assembleDebug
```

本地 SDK 路径通过未入库的 `local.properties` 的 `sdk.dir` 或环境变量 `ANDROID_HOME` 指定。不要提交 API Key、签名文件或本地 SDK 路径。

目前已经包含：

- Kotlin + Jetpack Compose + Material 3；
- Hilt、Room、WorkManager、Coil 集成；
- 行程 / 足迹 / 设置三个主导航页（足迹仍为占位）；
- 首次扫描前的照片权限说明，以及独立的“读取照片中的位置信息”说明/请求；不申请实时定位权限；
- MediaStore 分页扫描、EXIF/GPS 回退、疑似截图标记、跳过计数，Room 照片索引；
- 后台扫描任务、进度和取消，成功后在事务中替换当前行程结果；
- 纯 Kotlin 的常驻地点推断、行程识别，以及 43 个 JVM 单元测试（含隐藏/恢复数据层）；
- 最近 1 / 3 / 6 个月的扫描范围、行程卡片列表和封面；
- 行程卡片上可确认隐藏误识别行程；设置页列出已隐藏行程并支持恢复；隐藏状态跨扫描按稳定 tripId 保留；
- GitHub Actions 的 lint、单元测试和 debug 构建。

当前尚未实现：自定义日期范围 UI、地点分组与高德反查、行程详情与按天时间轴、足迹地图、九宫格、文案/LLM，以及真机性能验收。

## 许可

本项目采用 [MIT License](LICENSE)。
