# ADR-0009：AI 文案改用 DeepSeek API（可选自有 Key）

- 日期：2026-12-18
- 状态：已接受；替代 ADR-0008 中 Pollinations 部分
- 关联：issue #23、#24；PR #17

## 背景

用户反馈在线 AI 总结不可用；Pollinations 匿名接口实测经常 400/402，无法作为可靠提供方。用户明确要求改用 DeepSeek API。DeepSeek API 需要用户自己的 Key；此前用户反对“什么事都要填 Key”，因此只对 AI 功能引入可选 DeepSeek Key，并保留离线文案兜底。

## 决策

- 删除 Pollinations 在线调用；在线 AI 统一走 DeepSeek Chat Completions（`https://api.deepseek.com/chat/completions`，模型 `deepseek-chat`）；
- DeepSeek Key 存在 Android 加密 SecretStore（`SecretId.LLM_API_KEY`），设置页提供密码输入、保存、清除与状态展示；Key 不上传、不打印；
- 无 Key、Key 无效或请求失败时：不发送任何数据；保留只基于真实行程数据的离线文案，并提示配置/稍后再试；
- 首次使用 AI 生成改为提示“需要 DeepSeek API Key”并引导到设置；不再使用 Pollinations 同意弹窗；
- 隐私说明：仅发送行程日期、地点名称、照片数量、地点数量、内容分类；不上传照片原图；DeepSeek 仅为在线 AI 提供方；
- M3.4 同时移除照片查看器的高风险双解码/虚化路径（用户反馈仍闪退），改为稳定的单图查看；详细视觉改动另记。

## 后果

- 用户需自行申请 DeepSeek Key 才能得到在线 AI 文案；无 Key 时离线总结仍可用；
- AI 总结与后续朋友圈文案共用同一 DeepSeek Key；
- 不再依赖免费匿名第三方端点，稳定性和隐私边界更清晰；
- Key 输入是用户主动配置的 AI 功能，不扩散到地图/地名等其他功能。
