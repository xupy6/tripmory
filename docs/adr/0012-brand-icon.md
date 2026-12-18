# ADR-0012：TripMory 品牌名与用户提供图标

- 日期：2026-12-18
- 状态：已接受
- 关联：PR #17

## 决策

- 应用名/桌面名改为英文 `TripMory`，与应用图标文字一致；首页品牌同样为 `TripMory + MOMENTS`；
- 使用用户提供的卡通女孩 + TripMory 图作为启动图标：自适应图标 foreground 为原图 72dp（108dp 画布），背景 `#FEFEFE`；另生成各密度传统图标/圆形图标兜底；
- 保留源图于 `design/app-icon-source.png`，不把带白边和阴影的方形图直接当 foreground（会被 launcher 遮罩裁字）。

## 后果

- 桌面图标在圆形/圆角/方形遮罩下都能完整显示 TripMory 字样；
- 图标更新需要重新安装覆盖旧桌面快捷方式；部分 launcher 会缓存旧图标，必要时重启桌面或重装。
