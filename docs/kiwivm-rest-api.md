# KiwiVM REST API 参考

> 本文档整理自 BandwagonHost KiwiVM 控制面板的官方 REST API 文档（`kiwivm/getapi` 页面），
> 已脱敏（移除真实 VEID / API Key / 邮箱）。字段行为以本文 + 线上实测为准；
> 标注「实测」的条目来自本项目对真实 KVM 实例的只读核实。
>
> 最后核对版本：2026-02（与代码中 DTO 定义一致）。

## 概述

- **Base URL**：`https://api.64clouds.com/v1/`
- **认证**：每个请求需携带 `veid`（VPS ID）与对应的 `api_key`。
  可在 KiwiVM 面板生成 API Key；账单门户支持导出账户下所有实例的 API Key（CSV）。
- **传参方式**：GET 或 POST 均可。本项目统一使用 **POST + `application/x-www-form-urlencoded`**，
  避免凭证进入访问日志、进程树或 Referer 头。
- **错误约定**：所有响应均含 `error` 字段；非 0 时参考 `message` 字段的说明。
- **限流**：短时间内调用过多会被临时丢弃请求，可用 `getRateLimitStatus` 监控。

## 请求示例

```bash
# GET
curl "https://api.64clouds.com/v1/getServiceInfo?veid=<VEID>&api_key=<API_KEY>"

# POST（本项目采用）
curl -X POST "https://api.64clouds.com/v1/getServiceInfo" \
  --data-urlencode "veid=<VEID>" \
  --data-urlencode "api_key=<API_KEY>"
```

## getServiceInfo 响应字段

轻量元数据（读取缓存的管理数据库，开销小）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `vm_type` | string | 虚拟化类型（`ovz` 或 `kvm`） |
| `hostname` | string | VPS 主机名 |
| `node_alias` | string | 物理节点内部别名 |
| `node_location` | string | 物理位置（国家、州） |
| `location_ipv6_ready` | bool | 当前位置是否支持 IPv6 |
| `plan` | string | 套餐名 |
| `plan_disk` | long | 磁盘配额（字节） |
| `plan_ram` | long | 内存（字节） |
| `plan_swap` | long | SWAP（字节） |
| `os` | string | 操作系统 |
| `email` | string | 账户主邮箱 |
| `plan_monthly_data` | long | 每月流量配额（字节），**需乘以 `monthly_data_multiplier`** |
| `data_counter` | long | 本计费月已用流量（字节），**需乘以 `monthly_data_multiplier`** |
| `monthly_data_multiplier` | number | 带宽计费系数（部分机房带宽更贵） |
| `data_next_reset` | long | 流量计数器重置时间（Unix 秒） |
| `ip_addresses` | array | 分配的 IPv4 与 IPv6 /64 子网（实测：主 IP 为首项；**无 `main_ip` 字段**） |
| `private_ip_addresses` | array | 私有 IPv4 地址 |
| `ip_nullroutes` | array | DDoS 攻击期间的 IP nullroute 信息（含 `nullroute_timestamp` / `nullroute_duration_s` / `log`） |
| `iso1` / `iso2` | string | 已挂载镜像（iso2 暂不支持） |
| `available_isos` | array | 可用 ISO 列表 |
| `plan_max_ipv6s` | int | 套餐允许的最大 IPv6 /64 子网数 |
| `rdns_api_available` | bool | 是否可通过 API 设置 rDNS |
| `plan_private_network_available` | bool | 套餐是否支持私有网络 |
| `location_private_network_available` | bool | 位置是否支持私有网络 |
| `ptr` | object | rDNS 记录（ip => value） |
| `suspended` | bool | VPS 是否被暂停 |
| `policy_violation` | bool | 是否存在需处理的违规（详见 `getPolicyViolations`） |
| `suspension_count` | int | 本年度暂停次数 |
| `total_abuse_points` / `max_abuse_points` | int | 年度滥用积分 / 上限 |
| `error` | int | 错误码，0 为成功 |

> 实测补充：响应中还存在 `node_location_id`、`node_datacenter`、`ipv6_sit_tunnel_endpoint`、
> `iso` 相关、`unacknowledged_count`、`plan_kiwivm_theme`、`free_ip_replacement_interval`、`veid` 等字段，
> 因当前不展示未纳入 DTO（`ignoreUnknownKeys = true` 可安全忽略）。

## getLiveServiceInfo 响应字段

返回 `getServiceInfo` 的全部数据，另加 VPS 详细实时状态。
**注意：耗时可能长达 15 秒**（OkHttp 读超时必须 > 15s，本项目设为 30s）。

### KVM 虚拟化额外字段

| 字段 | 类型 | 说明 |
|---|---|---|
| `ve_status` | string | `Starting` / `Running` / `Stopped`（实测线上为小写 `"running"`，匹配时需大小写不敏感） |
| `ve_mac1` | string | 主网卡 MAC 地址 |
| `ve_used_disk_space_b` | long | 已占用（mapped）磁盘空间（字节） |
| `ve_disk_quota_gb` | string | 磁盘镜像实际大小（GB，实测为字符串） |
| `is_cpu_throttled` | 0/1 | CPU 是否被限流（每 2 小时自动重置） |
| `is_disk_throttled` | 0/1 | 磁盘 I/O 是否被限流（视持续 I/O 负载每 15–180 分钟重置） |
| `ssh_port` | int | SSH 端口（仅 VPS 运行时返回） |
| `live_hostname` | string | VPS 内执行 `hostname` 的结果 |
| `load_average` | string | 原始负载字符串，如 `"0.11 0.10 0.14 1/203 78947"`（**不是数字**） |
| `mem_available_kb` | long | 可用内存（KB）；已用内存 = `plan_ram/1024 - mem_available_kb` |
| `swap_total_kb` / `swap_available_kb` | long | Swap 总量 / 可用量（KB） |
| `screendump_png_base64` | string | VGA 控制台截图（base64 PNG） |

### OVZ 虚拟化额外字段（已接入）

`vz_status`（OpenVZ beancounters 等）、`vz_quota`、`is_cpu_throttled`、`ssh_port`。

- `vz_status` 与 KVM 的 `ve_status` 互斥，mapper 取非空者驱动状态判定（大小写不敏感）。
- `vz_quota` 服务端形态未核实，DTO 以 `JsonElement` 原样接收并归一为字符串；
  单位不明，暂无 UI 用途。
- `is_cpu_throttled` / `is_disk_throttled`（0/1）映射为 `cpuThrottled` / `diskThrottled`，
  详情页在限流时展示警告横幅。

## 电源与生命周期

| 调用 | 参数 | 说明 |
|---|---|---|
| `start` | 无 | 开机 |
| `stop` | 无 | 关机 |
| `restart` | 无 | 重启 |
| `kill` | 无 | 强制关机（仅限卡死实例，未保存数据会丢失，需谨慎） |

## 操作系统与凭证

| 调用 | 参数 | 返回 |
|---|---|---|
| `getAvailableOS` | 无 | `installed`（当前系统）、`templates`（可用模板数组） |
| `reinstallOS` | `os` | `rootPassword`（**敏感**）、`sshPort`、`sshKeys`、`sshKeysBrief`、`notificationEmail` |
| `resetRootPassword` | 无 | `password`（**敏感**） |
| `updateSshKeys` | `ssh_keys` | 更新 Hypervisor 保管箱中的 per-VM SSH 密钥（重装时写入 `/root/.ssh/authorized_keys`，覆盖账单门户设置） |
| `getSshKeys` | 无 | `ssh_keys_veid` / `ssh_keys_user` / `ssh_keys_preferred`，以及视觉缩短的展示版本 `shortened_ssh_keys_veid` / `shortened_ssh_keys_user` / `shortened_ssh_keys_preferred`（per-VM 密钥始终优先于 per-账户密钥） |

> 安全要求：`rootPassword` / `password` / `ssh_keys` 一律经 `MaskingHttpLogger` 脱敏，
> 禁止写入日志或持久化。

## 快照与备份

| 调用 | 参数 | 说明 |
|---|---|---|
| `snapshot/create` | `description`（可选） | 创建快照；返回 `notificationEmail`（完成后通知） |
| `snapshot/list` | 无 | `snapshots` 数组（`fileName` / `os` / `description`（base64） / `size`（字符串，压缩后） / `uncompressed` / `md5` / `sticky`（布尔） / `purgesIn`（秒） / `downloadLink` / `downloadLinkSSL`）；形态说明见下方 |
| `snapshot/delete` | `snapshot` | 按 `fileName` 删除 |
| `snapshot/restore` | `snapshot` | 按 `fileName` 恢复（**覆盖全部数据**） |
| `snapshot/toggleSticky` | `snapshot`, `sticky` | `sticky=1` 设置 / `0` 取消（sticky 快照永不清理） |
| `snapshot/export` | `snapshot` | 生成用于跨实例传输的 token |
| `snapshot/import` | `sourceVeid`, `sourceToken` | 从另一实例导入快照（需先 export 获得 token） |
| `backup/list` | 无 | `backups` 容器（`size` / `os` / `md5` / `timestamp`），**以 backupToken 为键的对象**（经线上核实） |
| `backup/copyToSnapshot` | `backupToken` | 将自动备份转为可恢复快照 |

### snapshots / backups 容器形态（经线上核实，2026-12）

`backup/list` 的 `backups` 实际为**以 backupToken 为键的对象**，而非早期文档描述的数组：

```json
{
  "error": 0,
  "backups": {
    "0123456789abcdef0123456789abcdef01": {
      "size": 2006394880,
      "os": "almalinux-10-x86_64",
      "md5": "0000000000000000000000000000abcd",
      "timestamp": 1798316465
    }
  }
}
```

`snapshot/list` 空列表时返回 `"snapshots": []`；非空形态经实测（2026-12-28）为
**数组**，与早期文档、第三方 Go SDK（strahe/bwh）一致。但因 `backups` 为键值对象，
不排除服务端版本差异，本项目 mapper 对两种容器形态（数组 / 对象键值）均做归一解析，
对象形态下条目缺少 `fileName` / `backupToken` 字段时用外层键补齐。

### snapshot/list 字段实测结论（2026-12-28，创建真实快照后核实）

```json
{
  "error": 0,
  "snapshots": [
    {
      "fileName": "snapshot-<veid>-<ts>-<date>-<hash>.tar.gz",
      "os": "almalinux-10-x86_64",
      "description": "<base64 编码的创建描述>",
      "size": "2004786801",
      "uncompressed": 21474836480,
      "md5": "<md5>",
      "sticky": false,
      "purgesIn": 2591818,
      "downloadLink": "<http>",
      "downloadLinkSSL": "<https>"
    }
  ]
}
```

- **`purgesIn` 单位为秒**（实测 2591818 ≈ 2592000 秒 = 30 天保留期倒计时，
  与 Go SDK 注释 "Seconds until snapshot is purged" 一致）；本项目 mapper
  向上取整换算为 `Snapshot.purgesInDays` 展示；sticky 快照无此字段。
- **`sticky` 为布尔**（早期文档为 0/1），DTO 用 `StickySerializer` 兼容两种形态。
- **`description` 为 base64 编码**，mapper 尝试解码（字符集 + 长度 + UTF-8 合法性
  校验），失败回退原文。
- **`size` 为字符串**（压缩后字节数），`uncompressed` 为未压缩字节数（实测
  20 GiB 数据压缩后约 2 GB）；`uncompressed` 已映射入 DTO / domain，暂无 UI 用途。
- `downloadLink` / `downloadLinkSSL` 指向实例下载服务器（HTTP 端口 8779）。

## 网络（IPv6 / 私有网络 / rDNS）

| 调用 | 参数 | 说明 |
|---|---|---|
| `setPTR` | `ip`, `ptr` | 设置 PTR（rDNS）记录 |
| `setHostname` | `newHostname` | 设置主机名 |
| `ipv6/add` | 无 | 分配新 IPv6 /64 子网；返回 `assigned_subnet` |
| `ipv6/delete` | `ip` | 释放指定 IPv6 /64 子网 |
| `privateIp/getAvailableIps` | 无 | `available_ips` 数组 |
| `privateIp/assign` | `ip`（可选） | 分配私有 IP（不指定则随机）；返回 `assigned_ips` |
| `privateIp/delete` | `ip` | 删除私有 IP |

## 镜像（ISO）

| 调用 | 参数 | 说明 |
|---|---|---|
| `iso/mount` | `iso` | 设置启动镜像；调用后须完全关机再重启 |
| `iso/unmount` | 无 | 移除镜像，恢复从主存储启动 |

## 迁移

| 调用 | 参数 | 说明 |
|---|---|---|
| `migrate/getLocations` | 无 | `currentLocation`、`locations`、`descriptions`、`dataTransferMultipliers` |
| `migrate/start` | `location` | 迁移到新位置（**所有 IPv4 会被替换**）；返回 `notificationEmail`、`newIps` |
| `cloneFromExternalServer` | `externalServerIP`, `externalServerSSHport`, `externalServerRootPassword` | 克隆远程服务器（仅 OVZ） |

## 统计与日志

| 调用 | 说明 |
|---|---|
| `getUsageGraphs` | 已废弃，改用 `getRawUsageStats` |
| `getRawUsageStats` | 详细用量统计（同 KiwiVM 面板 Detailed Statistics） |
| `getAuditLog` | 审计日志数组（同 KiwiVM 面板 Audit Log） |

### getRawUsageStats 响应结构（经第三方客户端实现交叉核实）

```json
{
  "error": 0,
  "vm_type": "kvm",
  "data": [
    {
      "timestamp": 1767139200,
      "cpu_usage": 12,
      "network_in_bytes": 104857600,
      "network_out_bytes": 52428800,
      "disk_read_bytes": 10485760,
      "disk_write_bytes": 5242880
    }
  ]
}
```

- `data` 为采样点数组（`timestamp` 为 UNIX 秒）；`cpu_usage` 为百分比；其余为采样周期内的字节数。
- 本项目 DTO 全部字段可空 + `ignoreUnknownKeys`，容忍服务端版本差异；无 `timestamp` 的残缺点会被过滤。

### getAuditLog 响应结构（经第三方客户端实现交叉核实）

```json
{
  "error": 0,
  "log": [
    {"timestamp": 1767222000, "type": "power", "ip": "1.2.3.4", "details": "Instance restarted"}
  ]
}
```

- 不同实现报告的数组键名不一致（`log` / `audit_log`）、描述字段不一致（`details` / `description`），
  本项目 DTO 同时解析两者并归一，避免字段漂移导致功能失效。

## 滥用与暂停处理

| 调用 | 参数 | 说明 |
|---|---|---|
| `getSuspensionDetails` | 无 | `suspension_count` / `total_abuse_points` / `max_abuse_points` / `suspensions` 数组（含 `record_id`（用于 `unsuspend`）、`flag`、`is_soft`（0 = 需联系客服，1 = 可 API 解除）、`evidence_record_id`、`abuse_points`）及 `evidence`（完整投诉文本） |
| `getPolicyViolations` | 无 | `policy_violations` 数组（含 `record_id`、`timestamp`、`suspend_at`、`flag`、`is_soft`、`abuse_points`、`evidence_data`） |
| `unsuspend` | `record_id` | 清除滥用记录并恢复 VPS |
| `resolvePolicyViolation` | `record_id` | 标记违规已处理（避免被暂停） |
| `getRateLimitStatus` | 无 | `remaining_points_15min` / `remaining_points_24h` |

## 通知设置

| 调用 | 参数 | 说明 |
|---|---|---|
| `kiwivm/getNotificationPreferences` | 无 | `email_preferences`（**分类嵌套对象**，见下方结构）、`notificationEmail` |
| `kiwivm/setNotificationPreferences` | `json_notification_preferences` | JSON 数组（`preference_id` 为字符串键、`state` 为 0/1）；返回提交 / 实际变更项及 `friendly_descriptions` |

### getNotificationPreferences 响应结构（经线上核实，2026-12）

```json
{
  "error": 0,
  "notificationEmail": "user@example.com",
  "email_preferences": {
    "Bandwidth Alerts": {
      "bandwidth-usage-alert-40": {
        "friendly_description": "Bandwidth usage alert at 40% threshold",
        "is_enabled": 1,
        "changed_timestamp": 1778378650,
        "s_value": ""
      }
    },
    "Security Notifications": { "security-successful-login": { "...": "..." } },
    "System Notifications": { "kiwivm-os-reload-completed": { "...": "..." } },
    "Miscellaneous": { "ip-replaced": { "...": "..." } }
  }
}
```

- 外层键为分类（Bandwidth Alerts / Security Notifications / System Notifications / Miscellaneous），
  内层键为偏好 ID（字符串，如 `bandwidth-usage-alert-40`，setNotificationPreferences 时回传）。
- 状态键为 `is_enabled`（0/1）；`s_value` / `changed_timestamp` 当前无 UI 用途，未映射。
- 早期文档 / 其他实现报告的扁平数组形态（`preference_id` / `name` / `state` 等）mapper 仍兼容。

## 基础 Shell（普通 REST 接口，用于构建命令控制台）

> 这组接口与其他 KiwiVM API 无异，是普通 REST 端点（`veid` + `api_key`，POST 表单），
> 任何客户端均可调用；「构建网页终端用」仅指其原始设计用途（官方 KiwiVM 面板的
> 网页终端组件基于它实现），并非仅限网页调用。
>
> 形态限制（决定体验上限）：**单条命令同步执行**，无会话、无交互式 TTY、
> 无流式输出。适合 `ls` / `df` / `apt` 等一次性命令的控制台，不适合 `vim` / `top`
> 等交互式程序；完整终端体验需走 VPS 自身的 SSH（超出 KiwiVM API 范围）。

| 调用 | 参数 | 返回 |
|---|---|---|
| `basicShell/cd` | `currentDir`, `newDir` | `pwd`（切换后的工作目录） |
| `basicShell/exec` | `command` | `error`（**命令退出码**，非 API 错误码）、`message`（控制台输出） |
| `shellScript/exec` | `script` | `log`（输出日志文件名，异步执行；**设计即 fire-and-forget**，官方不提供输出读取途径） |

> 注意：`basicShell/exec` 的 `error` 是命令退出码（如 `ls /nonexistent` 返回 2），
> 属正常执行结果，解析时不得按 API 错误码抛异常。
>
> `shellScript/exec` 为设计上的 fire-and-forget 接口：脚本在 VPS 内异步执行，
> 提交后立即返回日志文件名；官方面板与主流第三方客户端（strahe/bwh、x-cmd 等）
> 均不读取输出，属接口设计如此而非文档缺失。

## 本项目接入状态

| 能力 | 状态 |
|---|---|
| `getServiceInfo` / `getLiveServiceInfo` | ✅ 已接入（字段映射经线上核实） |
| `start` / `stop` / `restart` | ✅ 已接入 |
| `kill` | ✅ 已接入（电源操作区「强制关机」） |
| `getAvailableOS` / `reinstallOS` | ✅ 已接入（重装页） |
| `getSshKeys` / `updateSshKeys` / `resetRootPassword` | ✅ 已接入（凭证管理页） |
| `getRawUsageStats` / `getAuditLog` | ✅ 已接入（统计页） |
| `getSuspensionDetails` / `getPolicyViolations` / `unsuspend` / `resolvePolicyViolation` / `getRateLimitStatus` | ✅ 已接入（滥用与暂停页） |
| `setHostname` / `setPTR` / `ipv6/add` / `ipv6/delete` / `privateIp/*` | ✅ 已接入（网络设置页） |
| `snapshot/*` / `backup/list` / `backup/copyToSnapshot` | ✅ 已接入（快照与备份页；恢复/删除需二次确认，导出 token 仅一次性展示不持久化） |
| `kiwivm/getNotificationPreferences` / `kiwivm/setNotificationPreferences` | ✅ 已接入（通知设置页；开关乐观更新，失败回滚） |
| `migrate/getLocations` / `migrate/start` | ✅ 已接入（迁移页；启动前二次确认，descriptions/倍率兼容对象与数组形态） |
| `iso/mount` / `iso/unmount` | ✅ 已接入（ISO 镜像页；无列表接口，镜像路径由用户输入） |
| `cloneFromExternalServer` | ✅ 已接入（迁移页「从外部服务器克隆」区，仅 OVZ 实例展示；启动前二次确认；root 密码仅经表单字段提交并脱敏，不持久化） |
| 基础 Shell | ✅ 已接入（终端页：`basicShell/exec` 单条命令执行 + `basicShell/cd` 目录切换 + `shellScript/exec` 异步脚本提交（fire-and-forget，仅回显日志文件名）） |