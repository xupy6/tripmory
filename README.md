# 途忆 Tripmory

本地优先的开源 Android 旅行照片整理工具：从选定时间范围的相册照片中自动识别旅行，按天和地点回看，并生成朋友圈九宫格与文案。

> 仓库当前为私有开发状态，计划在 v0.1.0 验收后开源。当前处于 **M2 工程骨架**阶段：应用只有导航壳和占位页面，相册扫描、高德地图、九宫格和 LLM 文案尚未实现。

## 当前进度

| 里程碑 | 状态 |
| --- | --- |
| M0 立项与需求评审 | 完成（需求基线、PRD、许可证） |
| M1 技术设计 | 完成（架构、算法、测试计划、ADR） |
| M2 可运行骨架 | 进行中 |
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

当前可运行的最小验证是构建一个含 Compose 导航壳的 debug APK。

要求：

- JDK 17
- Android SDK Platform 35 与 Build-Tools 35.0.0
- Gradle 8.10.2（由仓库内的 wrapper 提供）

```bash
./gradlew lintDebug testDebugUnitTest assembleDebug
```

本地 SDK 路径通过未入库的 `local.properties` 的 `sdk.dir` 或环境变量 `ANDROID_HOME` 指定。不要提交 API Key、签名文件或本地 SDK 路径。

当前骨架已经包含：

- Kotlin + Jetpack Compose + Material 3；
- Hilt 应用入口；
- 行程 / 足迹 / 设置 三个主导航占位页；
- 纯 Kotlin 的 haversine 距离与稳定行程 ID 函数及单元测试；
- GitHub Actions 的 lint、单元测试和 debug 构建；

## 许可

本项目采用 [MIT License](LICENSE)。
