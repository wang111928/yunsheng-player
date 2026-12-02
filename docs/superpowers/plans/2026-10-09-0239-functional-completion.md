# 云声 0.2.39 功能完善实施计划

> For agentic workers: 按项目 AGENTS.md 的 Scout → Engineer → Reviewer 流程执行；由主代理维护本计划与 build/0239-work/progress.md，按任务勾选完成，勿重复派发已完成任务。

**Goal:** 完成用户本轮选定的缓存、歌单、主题、导入、更新与定时播放功能，修复歌词不跟随，并重新解决登录应用跳转。

**Architecture:** 沿用 Compose、Koin、Room/DataStore、Media3 与当前仓库接口。长期离线目录、导入草稿及更新任务分别持久化；播放与定时暂停由服务持有，页面仅展示和发送操作。跨账号与迟到响应继续采用当前归属检查。

**Tech Stack:** Kotlin / Compose / kotlinx.coroutines / Media3 / OkHttp / Room / DataStore；JDK 17。

**Spec:** 用户本轮选定清单 + docs/diagnostics/2026-10-09-functional-audit.md。新增明确要求：登录减少截图与手工应用切换；歌词按播放进度自动移动。

## Global Constraints

- 只构建 Full arm64，APK < 35,000,000 字节；不添加重型依赖，不构建 Min/x86。
- 现有 applicationId、签名、登录、歌单和音频缓存保持可覆盖更新；音频无应用容量上限、不自动淘汰。
- 本次用户已重新授权排查登录跳转，覆盖先前停止该实验的决定。授权与协议确认仍由用户完成；仅第一方账号校验成功才进入首页。
- 无 .git；使用 build/0239-work/baseline 比较源文件，不能初始化 Git、恢复旧备份或发布未验证版本。
- 工作区由多人共享；模块责任明确。根代理负责 AppModules/DataModules、SettingsScreen/VM、DataStores、MainActivity/Manifest 和跨任务接线。

## Review Focus

1. 清理内容缓存后断网冷启动仍可找到已保存歌单；账户切换不出现另一用户目录。
2. 歌单内搜索/排序后点击仍播放所点歌曲；重复添加及失败重试不会重复写入。
3. 导入中途进程结束、账号切换与部分写入后恢复，均不会错账号写入或重复创建。
4. 更新任务取消/进程结束、Range 失效及服务器文件变化，均不得把残缺或错版本包交给安装器。
5. 歌词程序滚动不得触发手动 seek；手动浏览后可回到自动跟随。定时结束不得误暂停新会话。

## Tasks

### 1. 内容缓存计量与长期离线目录 — Engineer cache

- Files: data-core/cache/**、PlaylistRepository.kt、相关测试。
- [x] 字节 LRU、覆写长度差、并发计数和原子文件回归通过。
- [x] 独立账户分区持久歌单索引/完整详情；当前身份旧缓存迁移、旧请求拒绝。
- [x] 根代理补设置用量与离线筛选接线；不变更音频淘汰政策。

### 2. 歌曲收藏与歌单管理 — Engineer playlist

- Files: feature/playlist/**（不含 importing）、SongActionSheet、各页面菜单调用点。
- [x] 通用目标歌单选择与 addTracks 去重，权限/失败/成功一致反馈。
- [x] 自己的歌单改名/简介/批量移除，列表搜索与显示排序；不猜服务端重排协议。
- [x] 测试过滤/排序后的播放映射和失败保留。

### 3. 歌词自动跟随与睡眠定时器 — Scout 定位后 Engineer

- Files: lyric-engine/**、feature/player 对应歌词接线、player-core 新睡眠策略/服务接线。
- [x] 定位当前歌词索引/进度传播/程序滚动误判的根因，补回归。
- [x] 自动居中跟随接线；用户手动浏览可明确恢复，程序滚动不触发 seek。实际 UI 待手机验证。
- [x] 15/30/60 分钟定时暂停、当前曲结束后停止、取消与剩余时间；服务持有状态。

### 4. 导入完整性与跨进程草稿 — Engineer recovery

- Files: feature/playlist/importing/**、相关测试。
- [x] QQ/通用元数据核对总数，完整性未知/部分结果明确提示，不把允许域名当全部支持。
- [x] 保存来源、已匹配/选中、目标与写入状态；账户隔离、恢复重验目标成员、防重复创建。
- [x] 保留图片自动匹配与例外展示，不强迫全部手工复核。

### 5. 更新任务恢复与错误分类 — Engineer recovery / 根代理接线

- Files: feature/update/**、SettingsVM 接线由根代理负责。
- [x] 应用级任务而非页面级下载；完整文件重开重新校验、可交给安装器，任务持久化。
- [x] 网络/HTTP/存储/完整性/包身份失败明确中文提示；本版中断下载从头重试，不进行 Range 拼接。
- [x] 既有 HTTPS、仓库白名单、版本和签名检查保持；取消与迟到响应有回归。

### 6. 主题一致性、离线筛选与流畅度 — 根代理

- Files: SettingsStore/Screen/VM、PageBackground、DailyScreen 主视觉、必要列表筛选、di。
- [x] 日推/风格推荐改为主题适配，保留页面排版和低成本果冻反馈。
- [x] 背景强度/可读遮罩选项持久化，主题与系统栏接线一致；实际显示待手机核对。
- [ ] 性能验证针对长列表、歌词跟随、主题切换；不盲目增加常驻动画或图片。

### 7. 登录直接应用授权 — 根代理 / Scout

- Files: feature/auth/**、AuthCallbackActivity/Manifest，必要第一方页面脚本。
- [x] 查既有 QQ p/HTTPS 回跳和 Android 域链接选择限制；仅恢复同一有效授权会话。
- [x] QQ 使用有协议证据的客户端入口，未选择链接时保留官网回退；其他平台沿用官网，未声称自动回跳。
- [ ] 原生授权和第一方账号校验端到端仍需用户在手机操作；记录实际结果，未验证则明确。

### 8. 集成审查与交付 — 根代理 + Reviewer

- [x] 完成独立初审并处理所报五项问题；最终完整独立复审遇用量限制，主代理完成后续核对，边界见验收文档。
- [x] JDK17 跑相关模块完整测试，再 :app:assembleFullDebug；651 项测试全部通过。
- [x] 核对包名/签名/版本、单 ABI、<35MB、哈希；生成版本化交付 APK 与验收文档。
- [x] 本轮未获 GitHub 发布指令，完成可测试包，不自动发布。

## Final status — 2026-10-10

可测试包为 `D:\EDGE\Yunsheng-full-v0.2.39-vc239-arm64-v8a.apk`，19,770,687 字节。未勾选的性能及登录端到端任务依赖手机；最终 ADB 没有在线设备，不能以单元测试代替真机验证。详见 `docs/diagnostics/2026-10-10-0239-validation.md`。
