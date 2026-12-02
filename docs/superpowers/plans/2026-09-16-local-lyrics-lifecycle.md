# 本地歌词与一起听生命周期续作

沿用当前 Lite 原生重构成果，不覆盖已有源码。比较用备份：`D:\tools\temp\nml-local-lyrics-20260916`。

## 已确认问题和实施范围

1. 本地队列项被歌词协调器直接跳过。通过既有加载请求归属机制接入本地歌词，保持在线歌曲接口和切歌迟到保护。
2. 自动读取可访问的同目录 `.lrc`；用户手动选择文件时，将已验证文本复制到应用私有目录，按歌曲 ID 与音频路径关联并保留到重启后。不扩大存储权限。
3. 限制文件大小，正确解码 UTF-8 / GBK，拒绝无时间标签的无效文本；失败保留已有导入。选择器打开期间切歌时，导入结果不能替换另一首歌的显示。
4. 一起听轮询绑定页面 START / STOP 生命周期；轮询所有者隔离，旧页面停止不能取消新页面的请求。保留已有账号、退出房间、过期响应检查。

## 角色与验收

- Scout 已完成只读调用链与风险调查。
- Engineer 分别负责本地歌词与一起听模块；主代理负责整合和串行验证。
- 只读 Reviewer 检查导入归属、文件边界、缓存失败恢复和轮询所有权；不支持的角色模型不能算作审查成功。
- 主代理运行 shared、lyric-engine、Full Debug 单元测试及 Full APK / Min 编译；设备在线后才可报告新包真机结果。

## 修复前证据

主代理在临时目录编译既有 `LyricLoadCoordinator` 与本地派发测试，编译成功，JUnit 正常退出码 1：预期加载次数 1，实际 0，1 项测试失败（0.064 秒）。测试位于备份目录的 `LocalLyricDispatchBaselineTest.kt`；没有修改生产源码。

## 保持的边界

不自动发送私信、邀请、关注、点赞或退出真实房间。不猜测一起听创建、直接加入、实时聊天及跨设备播放同步协议。

## 2026-09-17 接续核对

- 中断时已落盘本地歌词加载器与初始测试，播放器接线和私有导入尚未完成；续作在现有文件上继续。
- 一起听生命周期首轮针对性验证：仓库 11 项、页面状态辅助类 1 项通过。
- 主代理在临时副本独立运行仓库测试，11/0（0.190 秒）。去掉旧 owner 释放检查后，相关测试在有界等待中失败并正常退出；恢复“仅 active owner 能清缓存”的旧逻辑后，隐藏账号变更清缓存测试断言失败（0.194 秒）。生产源码没有进行 mutation。
- 独立只读 Reviewer 确认本轮 owner / 生命周期修改无直接回归，但发现播放器独立刷新未绑定实际 session：没有一起听 VM 时，账号切换无法清理缓存或屏蔽旧响应。已交给 Engineer 补仓库级账号保护与无轮询场景测试。
- ADB 接续检查无在线设备；不能声称已验证新包触控或真实播放。
- 本地歌词派发修复后，主代理用原先同一条 baseline 测试及现有协调器测试运行临时副本，9/0（0.115 秒），证明原先跳过本地加载的问题已转为通过。
- 第一次整合构建失败于本地文本没有包装成 `LyricResponse`，Full / Min Kotlin 编译均报类型不匹配，App 测试未运行；已交回 Engineer 修正，不把该次构建记为成功。
- 本地只读审查补充：选择器需允许文件提供者的其他 MIME；导入失败提示不能被稍后结束的自动加载覆盖；导入行为需通过真实生产流程测试，而非只断言数据类 `copy`。
- 账号保护初稿在主代理临时副本验证 17/0（0.214 秒）；后续审查发现身份未知时新页面接管、旧账号邀请 / 退出提示和旧任务等待不足等边界，继续修复并补测。
- 主代理核实 Together VM 把挂起操作放在 `StateFlow.update` 内。最小复现因状态更新触发 CAS 重试，调用次数预期 1、实际 2，JUnit 1 项失败（0.073 秒）且正常退出。该实验验证原模式的库行为，不替代 VM / 新生产操作流程的最终回归测试；位于 `D:\tools\temp\nml-together-update-red-20260917`。

## 最终实现与独立复审

- 本地歌词已接入 PlayerViewModel / PlayerScreen；私有缓存使用歌曲 ID + 音频路径哈希，验证成功后通过临时文件替换。输入或 UTF-8 存储编码超限、无效文本及 IO 失败保留旧文件。
- 新生产 `LocalLyricImportCoordinator` 管理选择目标、取消、防重、切歌归属和同源失败提示；测试直接执行此流程。选择器接受 `*/*` 并按实际歌词内容验证，已有歌词也可重新选择。
- TogetherRepository 绑定认证账号流，初始身份未加载不发 HTTP；手动刷新最多等待 3 秒首次身份。账号变化同锁清缓存、失效旧请求，可见 owner 自动恢复轮询；新 owner 可在未知 / 注销状态接管。
- `OperationResult.isStale` 与当前账号检查过滤旧操作提示；生产发布 helper 在状态更新外完成操作，状态更新中仅处理内存值。
- 本地复审关闭 MIME、失败提示覆盖、镜像测试及两处提示边界问题。一起听复审关闭 owner 接力、过期操作提示、旧响应等待不足和 CAS 重复请求问题；两个只读报告均未发现剩余确定阻断项。

## 最终验证证据

主代理执行（固定 JDK 21 和缓存，无新依赖安装）：

```powershell
$env:JAVA_HOME='D:\tools\jdk21\jdk-21.0.12.1+1'
$env:GRADLE_USER_HOME='D:\gradle-user-home'
.\gradlew.bat --offline --no-daemon --no-parallel :shared:jvmTest :lyric-engine:testDebugUnitTest :app:testFullDebugUnitTest :app:assembleFullDebug :app:compileMinDebugKotlin
```

- 最终退出码 0，`BUILD SUCCESSFUL in 56s`，194 actionable tasks。
- XML：shared 19、lyric-engine 11、app 94，合计 124；failures / errors / skipped 均为 0。没有把 Gradle 的 SKIPPED 配置任务当作单元测试跳过。
- 最终仓库测试另做临时副本敏感性验证：仅取消刷新归属判定，21 项中 4 项断言失败（0.204 秒、正常退出 1、无挂起），包含新账号切换旧响应测试。生产源码没有 mutation。目录：`D:\tools\temp\nml-together-session-final-sensitivity-20260917`。
- APK：`app\build\outputs\apk\full\debug\app-full-arm64-v8a-debug.apk`；94,559,401 字节，SHA-256 `4bdca91feb14dacc40dc6e3ea483a4658e9d043195446c4545337652ef5a8fa6`；该包 ZIP 原生库仅 arm64-v8a。保留工程现有 Debug ABI 配置，本轮未修改 Gradle。
- 本轮源码：12 个修改、6 个新增、无删除。完整清单：`D:\tools\temp\nml-local-lyrics-20260916\final-source-changes.json`。既有动态 / 私信及 shared 源码与续作备份一致。
- 真机验收仍待：本轮无在线 ADB 设备，不报告安装或触控验证成功，不复用历史包 UI；未执行真实账号写操作。
