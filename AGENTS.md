# AGENTS.md

AI 编码代理与协作者请先阅读本文。

## 项目概述

- **应用名称**：KiwiPocket
- **用途**：BandwagonHost（搬瓦工）KiwiVM 控制面板的安卓端第三方管理应用（查看状态、开关机、重启、重装、资源用量等）
- **包名**：`pro.junjie.kiwipocket`
- **平台**：Android
- **目标服务**：BandwagonHost KiwiVM（VPS 管理 API），认证凭证为 `veid` + `api_key`

具体接口字段与响应结构以 BandwagonHost 官方 KiwiVM API 文档为准，接入前需核实。

## 编码规范

- 使用 Kotlin 官方代码风格，遵循 Android 官方 Kotlin 风格指南。
- 包名一律使用 `pro.junjie.kiwipocket`。
- 网络请求、数据库操作等耗时任务必须在协程中执行，禁止阻塞主线程。
- 所有面向用户的字符串放在 `strings.xml`，默认中文，支持英文。
- 提交信息使用约定式提交（Conventional Commits）格式。

## 安全与隐私

- `veid` / `api_key` 属于敏感凭证：
  - 必须安全存储（Android Keystore + 加密的 DataStore），禁止明文日志输出；
  - 不得硬编码在源码或提交到版本库，使用 `local.properties` / Gradle secrets / 环境变量注入，并加入 `.gitignore`。
- 不收集、不上传任何用户数据；所有网络请求仅指向用户配置的 KiwiVM 端点，使用 HTTPS。
- 本应用为第三方工具，需在应用内明确提示用户自行妥善保管 API 凭证。
- 发布前需完成对 API 密钥存储、传输加密与日志脱敏的审查。
