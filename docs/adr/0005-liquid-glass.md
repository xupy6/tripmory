# ADR-0005：视觉语言——液态玻璃与极简界面

- 日期：2026-12-18
- 状态：已接受；部分替代 [ADR-0004](./0004-visual-language.md)
- 关联：issue #20、PR #17

## 背景

m2.7 采用白底 + 蓝色按钮 + 圆角卡片的 iOS 风格。用户在 m2.8 真机反馈：
当前效果不像 iOS，也不够克制；期望的是 iOS 26 方向的**玻璃、圆角、悬浮、透明**质感，以及“大道至简”的信息密度，底部导航应是悬浮的圆角透明玻璃条。

## 决策

- 采用开源 [Haze](https://github.com/chrisbanes/haze) 1.0.0（Apache-2.0，兼容 Compose 1.7 / Kotlin 2.0.21）实现背景模糊；
- 底部导航改为悬浮于内容之上的圆角玻璃胶囊：`Modifier.haze` 标记内容层，`Modifier.hazeChild` 模糊背后内容；Android 12+ 使用 RenderEffect，旧系统回退半透明 scrim；
- 页面内容滚动到玻璃条下方，并通过统一 `GlassTabBarDefaults.contentClearance` 留出底部安全区；
- 背景保留“白色为主 + 极淡的蓝/紫/薄荷/桃色环境光”，为玻璃折射提供层次，不使用米色；暗色模式保留；
- 极简：移除用户可见的诊断行、调试字段、重复说明和无关技术细节；扫描页只保留范围/自定义/扫描按钮等核心；权限提示仅缺失时出现；
- 不复制 Apple 商标、图标或专有素材；参考开源悬浮 Tab 的交互与视觉思路。

## 影响

- 新增依赖 `dev.chrisbanes.haze:haze:1.0.0`；
- 新增 `ui/components/GlassComponents.kt`；`TripmoryApp` 的 Scaffold 底部栏改为 Box 悬浮 Haze 子节点；
- 地图页同步避让底栏；无 Key 本地足迹示意图继续由 `feature/map/LocalFootprintMap.kt` 提供。
