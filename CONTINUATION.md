# 网易云 Lite 继续工作记录

## 固定位置

- 工程：`D:\\py\\netease-music-lite`
- 设计文档：`D:\\py\\2026-09-11-13-34-16\\netease-lite-design-doc.html`
- 真机：iQOO Neo 8 / OriginOS 6 / Android 16，ADB `10AD7C01B9001FF`
- 包名：`com.litemusic.app.full.debug`
- APK：`app\\build\\outputs\\apk\\full\\debug\\app-full-arm64-v8a-debug.apk`

## 已完成

- 删除锁屏歌词方向；歌词改为播放页黑胶中心点击切换。
- 音质切换、首页封面、每日推荐入口、播放/上一首/下一首、私信发送参数已补齐。
- 首页已按设计文档重排，推荐歌单/排行榜/每日推荐可见。
- `reason: null` 等网易云可空字段已用 `coerceInputValues` 防崩。
- Koin 启动已补 `playerBootstrapModule`，并在 `App` 装配 `PlaybackService.bridge`；否则真机会启动即崩。

## 一起听当前实现

- `shared/.../TogetherModels.kt`：真实 `status/get` 响应模型，容忍未知字段和可空字段。
- `shared/.../NMApi.kt`：真实状态、邀请、退出接口；Cookie/CSRF 从 `ApiClient` 当前会话读取。
- `app/.../TogetherRepository.kt`：5 秒轮询真实房间状态；不再生成随机房间、不伪造跨设备播放状态。
- `app/.../TogetherScreen.kt`：显示房间 ID/成员/状态，支持刷新、真实邀请、退出；明确提示播放同步依赖官方客户端内部 heartbeat。
- 已在真机看到真实房间：房主 `1710978049`，成员「宁愿二不愿装G」「喜欢阴雨天_live」，状态 `CONNECTED`。
- 官方公开接口目前未确认独立创建/直接加入/播放上报端点；UI 对这三项显示能力边界，不留假功能。创建和播放同步仍需官方 App 内部 action。
- 不要在探测时自动调用 `end/v2`，它会真实退出当前账号房间；只有用户点击“退出房间”才调用。

## 验证命令

命令已压缩到 `D:\\py\\nml_continue.ps1`：`-Action build|install|launch|verify|ui|log`；以下长命令仅保留作兼容参考。

```powershell
# 构建（脚本固定 JDK 21，避免系统 JDK 26 与 Kotlin 不兼容）
powershell -NoProfile -ExecutionPolicy Bypass -File D:\\py\\build_nml.ps1

# 安装并启动
rtk adb -s 10AD7C01B9001FF install -r -d D:\\py\\netease-music-lite\\app\\build\\outputs\\apk\\full\\debug\\app-full-arm64-v8a-debug.apk
rtk adb -s 10AD7C01B9001FF shell "am force-stop com.litemusic.app.full.debug; am start -W -n com.litemusic.app.full.debug/com.litemusic.app.MainActivity"

# 前台/崩溃检查
rtk adb -s 10AD7C01B9001FF shell "dumpsys window | grep -m4 mCurrentFocus; pidof com.litemusic.app.full.debug"
rtk adb -s 10AD7C01B9001FF logcat -b crash -d -v threadtime -t 300

# UI 树/应用私有日志
rtk adb -s 10AD7C01B9001FF shell "uiautomator dump --compressed /sdcard/nml.xml >/dev/null; cat /sdcard/nml.xml"
rtk adb -s 10AD7C01B9001FF shell "run-as com.litemusic.app.full.debug tail -c 12000 files/nml-debug.log"

# 测试
powershell -NoProfile -Command "& { `$env:JAVA_HOME='D:\\\\tools\\\\jdk21\\\\jdk-21.0.12.1+1'; `$env:GRADLE_USER_HOME='D:\\\\gradle-user-home'; & '.\\\\gradlew.bat' ':shared:jvmTest' '--no-daemon' }"
```

## 下一步

1. 真机确认黑胶/歌词、音质 Sheet、搜索和切歌手感。
2. 如要继续完善“一起听”，优先抓官方客户端的创建/接受邀请和 `listenTogetherPlayStatus/reportRequest` 对应协议；未逆向前不要猜接口。
3. 私信发送只做用户指定对象的手动验证，不在自动测试中发送真实消息。

## 2026-09-12 首页/歌词交互续作验证

- 已保留原有工作区改动；当前工程目录没有 `.git` 元数据，因此本次不声称存在 git diff。
- 底栏已固定为 `首页 / 搜索 / 笔记 / 我的`；播放只保留悬浮迷你播放栏，首页搜索入口进入同一搜索页。
- 搜索框、热搜词、历史记录、评论输入和迷你播放栏加入圆角层次、按压反馈和 haptic；评论底单增加拖拽手柄、分组标签、卡片行和发送状态。
- 歌词支持手指滚动选择行，松手按可视中心最近歌词行调用 `seekTo(timeMs)`；重复歌词段以本地启发式标记“副歌 · 自动识别”，不伪称服务端高潮元数据。
- 回归测试：`:lyric-engine:testDebugUnitTest`、`:app:testFullDebugUnitTest`、`:shared:jvmTest` 均通过；收尾执行根任务 `test` 也通过（321 actionable tasks）。
- 完整构建：`:app:assembleFullDebug` 通过；APK：`app\\build\\outputs\\apk\\full\\debug\\app-full-arm64-v8a-debug.apk`，约 94.6 MB。
- 真机检查：设备 `10AD7C01B9001FF` 在线；启动了设备中已有的旧包并导出 UI 树，旧包仍显示旧的“播放”Tab。新 APK 安装被 OriginOS 返回 `INSTALL_FAILED_ABORTED: User rejected permissions`，所以本轮没有把旧包 UI 当作新改动验收。
- crash buffer 检查无 `FATAL EXCEPTION` / `AndroidRuntime` / `com.litemusic` 输出。

## 归档 APK 分析可借鉴结论

- 已核对归档任务链：目标是网易云音乐 `com.netease.cloudmusic` 9.5.80，原始包只有 `arm64-v8a`；当前重构工程继续保持 arm64-v8a 产物，不增加无依据的 ABI。
- 归档分析确认网易云资源和组件存在高度混淆：`ad_` 等短资源名可能被评论、分享等核心 UI 使用，不能按文件名猜测删除或复刻。当前工程只借鉴交互结构，不搬运官方资源或实现细节。
- 归档分析确认歌词悬浮、URS 登录、NIM/网易云信等属于核心能力，敏感权限和模块不能按“广告/非核心”猜测处理；当前工程的歌词拖动、评论和播放能力均保留为独立 Compose 功能。
- 归档 APK 结构分析使用了公开 APK 的模块/资源证据；本次 UI 借鉴仍以官方公开页面和本地截图为边界，不复制受保护素材或服务端协议。
- 播放器进度条新增本地“副歌”位置点，和歌词列表的“副歌 · 自动识别”保持一致；比例计算与空时长场景已有单元测试覆盖。
- 后续真机安装已成功：`adb install -r -d` 返回 `Success`；已启动 `com.litemusic.app.full.debug/com.litemusic.app.MainActivity`，窗口前台确认，crash buffer 无异常。

## 2026-09-15 正确重构基线安装复核

- 本次只针对原生重构工程 `D:\py\netease-music-lite`，包名 `com.litemusic.app.full.debug`；不使用其他 APK 工程作为基线。
- 安装命令返回 `Success`，随后冷启动返回 `Status: ok`、`LaunchState: COLD`、`Complete`。
- 本地 APK 与设备已安装包 SHA-256 均为 `b3c6fff737ccd2ce173fcacfede7cf76b2cfe2089d6060f597954dbca139f4cd`，确认设备运行的是该构建。
- 前台窗口为 `com.litemusic.app.full.debug/com.litemusic.app.MainActivity`，进程存活；UI 树可见首页搜索、每日推荐、歌单广场、排行榜、底部 `首页 / 歌单 / 笔记 / 我的`。
- 播放详情 UI 树可见歌词入口、`高潮` 标记、音质、评论、一起听与播放队列控件。
- 当前记录只证明安装、启动和静态 UI 可见；笔记刷新、帖子评论/点赞、一起听聊天/同步等交互仍需逐项真机回归。

## 2026-09-16 UI / 播放器 / 社交续作

- 沿用当前原生 Lite 工程及已有修改，未覆盖旧源码或改动 Gradle/ABI、应用图标。无 Git 元数据，源码比较基线：`D:\tools\temp\nml-sources-20260916-174141`。
- 歌词加载按歌曲 ID + localPath 归属并取消旧请求；快速 A→B→A 的迟到成功/失败不得回写；空队列及本地歌曲清空，音质变化不重复加载。本地 `.lrc` 接入播放详情仍待完善。
- 动态无评论线程明确显示错误；评论、刷新和分页失败可重试；分享使用系统文本 chooser。服务端关注状态与真实本地 override 分离，刷新/跨流切换不会永久保留过期关注值。
- 私信发送和历史按具体聊天访问代次归属，防重并保留新输入/旧历史；pending 按用户保存、一对一匹配有效方向回显，并排除发送前已见的旧消息 ID；零 ID 历史保留且列表 key 唯一。
- 一起听检查 status/leave 业务 code；失败退出保留房间；同锁保护生命周期、刷新代次与房间提交；旧刷新不复活已退出房间，旧房间退出响应不清新房间；账号和页面轮询生命周期隔离。不新增猜测协议。
- 使用 Scout、Engineer 和独立只读 Reviewer 验收。配置的 `deepseek-flash` 在当前 ChatGPT 账号不支持，改用可用默认原生模型担任 Reviewer；最终限定复审全部已报 findings 关闭。
- 主代理测试：shared 19、lyric-engine 6、app Full Debug 66，共 91 项，0 failures/errors/skipped。Full Debug APK 构建和 Min Debug Kotlin 编译通过；最终 App 验证命令退出 0，`BUILD SUCCESSFUL in 21s`。
- 歌词测试敏感性：正确临时副本 6/0；仅临时副本去归属 guard 后 3 项断言失败、正常退出，无挂起，未 mutation 项目生产源码。
- APK：`D:\py\netease-music-lite\app\build\outputs\apk\full\debug\app-full-arm64-v8a-debug.apk`，94,559,401 字节，原生库仅 arm64-v8a；SHA-256 `a557ade7d957321dc25297e329e52068c56461cd833c45d4d512a0034a8a8198`。
- ADB 本轮两次检查均无设备，未安装/启动新包或执行真实账号写操作；不能复用旧包 UI 当作本轮交互验收。
- 文件清单、审查与构建证据：`docs/superpowers/plans/2026-09-16-continuation-progress.md`；子代理测试方法及六类功能真机清单：`docs/reconstruction-verification.md`。

## 2026-09-17 本地歌词 / 一起听完善

- 保留此前 UI、播放器、动态、私信修复；本轮源码比较为 12 个既有文件修改、6 个新增文件，无源码删除，shared / 动态 / 私信源码未变。比较备份：`D:\tools\temp\nml-local-lyrics-20260916`，清单：该目录 `final-source-changes.json`，不能用于覆盖工程。
- 本地歌曲通过既有请求归属机制加载歌词：优先私有导入缓存，再查可访问的同目录 `.lrc`。UTF-8 / GBK / BOM 解码、有界 2MiB 读取、安全候选及异常回退；不新增存储权限。
- 本地歌词页无论是否已有歌词均可使用系统文件选择器导入；按选择时的歌曲 ID + 路径关联并持久保存。切歌不误应用，取消可重选，导入防重；无效、超限或读取失败保留原歌词，失败提示不会被迟到自动加载覆盖。
- 一起听绑定 START / STOP 生命周期和页面 owner lease；未知会话及注销时新页面也能接管，旧页面停止不影响新页面。仓库独立监听认证账号，未打开一起听页的播放器刷新也具备缓存隔离、首次身份等待和旧响应拒绝。
- 邀请 / 退出 / 刷新的过期结果不写入当前账号提示；挂起网络操作移出 `StateFlow.update`，避免状态变化重试导致重复请求。不新增未确认的一起听协议。
- 两部分独立只读复审均完成，报告问题已关闭。配置的 deepseek Reviewer 在此账号不可用，使用可用默认模型担任只读 Reviewer，没有把失败调用计为审查。
- 主代理固定 JDK 21、离线串行验证成功：shared 19、lyric-engine 11、App Full Debug 94，共 124 项，0 failures/errors/skipped；Full Debug APK 构建及 Min Debug Kotlin 编译通过，退出 0，`BUILD SUCCESSFUL in 56s`。
- arm64 APK：`D:\py\netease-music-lite\app\build\outputs\apk\full\debug\app-full-arm64-v8a-debug.apk`，94,559,401 字节；SHA-256 `4bdca91feb14dacc40dc6e3ea483a4658e9d043195446c4545337652ef5a8fa6`，该 APK 原生库仅 arm64-v8a。
- ADB 无在线设备，未安装 / 启动本轮新包或执行真实账号写操作。系统选择器、实际播放、后台切换及真实账号行为仍待真机验收。
- 证据及边界：`docs/superpowers/plans/2026-09-16-local-lyrics-lifecycle.md`；更新后的真机清单：`docs/reconstruction-verification.md`。

## 2026-09-17 连接手机后安装复核

- 设备 `10AD7C01B9001FF`（vivo V2301A）在线，当前 arm64 APK 覆盖安装返回 `Success`。
- 冷启动 `com.litemusic.app.full.debug/com.litemusic.app.MainActivity` 返回 `Status: ok`、`LaunchState: COLD`，耗时 1395ms；进程存活且窗口位于前台。
- 设备安装包 SHA-256 与本轮本地 APK 一致：`4bdca91feb14dacc40dc6e3ea483a4658e9d043195446c4545337652ef5a8fa6`，没有使用历史包冒充验收。
- UI 树可见首页搜索、每日推荐、歌单广场、排行榜、本地音乐及底部首页 / 歌单 / 笔记 / 我的。crash buffer 未见 Lite 进程崩溃；其中其他应用的历史崩溃不计为 Lite 故障。
- 本次证明安装、冷启动及首页可见；本地歌词选择器、实际音频播放、一起听后台轮询和真实账号写操作仍未完成真机逐项验收。

## 2026-09-17 真机功能验证续作

- 使用设备 `10AD7C01B9001FF` 完成本轮安装后的交互验证；未切换到其他工程或历史 APK。
- 本地音乐页显示真实本地歌曲，播放详情媒体会话进入 `PLAYING`，进度从 00:00 正常推进；暂停后媒体会话显示 `PAUSED`。
- 在播放详情中打开歌词页，系统选择器显示“应用仅可访问您选择的文件”，可从 `Download` 选择 `.lrc`。导入后显示三行测试歌词；选择无时间标签的无效文件后，原歌词行和失败提示同时保留。
- 选择器取消后可以重新打开；切换到另一首本地歌时显示“未找到歌词”，切回原歌重新显示已导入歌词。强制停止并冷启动后再次进入原歌，歌词仍从私有缓存读取。
- 测试期间通过系统媒体按键尝试切歌时，系统媒体按钮会话归属网易云官方应用，因此不把该次按键计为 Lite 的选择器期间切歌证据；Lite 的切歌隔离由单元测试和已完成的本地切换 UI 观察覆盖。未再发送系统媒体按键。
- 一起听页面读取真实房间，显示“已连接一起听”、2 位成员及服务器状态；前台日志观察到状态请求约每 5 秒一次。退到后台观察窗口新增请求 0 次，返回前台后新增 1 次，证明轮询暂停与恢复。
- 动态页关注 / 推荐可切换，推荐内容以两列显示；打开一条动态详情后评论区显示 5 条评论。私信页正常打开，但当前账号显示“暂无私信会话”，未执行发送。
- 验证中创建的 `/sdcard/Download/NML-QA-valid.lrc`、`NML-QA-invalid.lrc` 及应用 `files/local-lyrics` 测试缓存均已删除；设备临时文件和应用数据未留下测试歌词。
- 最后一次强制停止 / 冷启动返回 `Status: ok`、`LaunchState: COLD`；进程存活，当前包日志无 Lite `FATAL EXCEPTION`。本轮只证明这些实际交互；未执行邀请、退出、点赞、关注或私信发送等真实写操作。

## 2026-09-22 推荐 / 播客 / MV / 私信 / 社交修复包

- 本节记录最终续作包：`versionCode 6` / `versionName 0.2.4`，applicationId 保持 `com.litemusic.app.full.debug`，可覆盖安装旧 Full Debug 包。
- 歌曲封面兼容 `al/album`、`picUrl/coverUrl/cover`、`blurPicUrl` 和协议相对地址；点击歌曲立即创建播放队列，缺失封面在后台补齐且只更新队列展示元数据，不重置当前曲目与播放进度。迟到详情结果不能覆盖新队列。
- 首页推荐歌曲在接近底部时从真实歌单目录分页加载并去重，重复页会继续有限扫描；首页独立数据源并发加载。音乐、播客、听书频道按自身游标分页，已处理的刷新事件不在频道切换后重放，刷新中禁止自动分页取消当前请求。
- 播客/听书 `programDesc` 兼容字符串、null、对象和富文本数组；节目文本作为无时间歌词时的播放页文字回退。节目点击继续使用真实 `mainSong` 播放。
- 有 MV 的歌曲在首页、音乐频道、每日推荐、搜索结果、歌单详情和红心歌曲中均有独立 MV 入口；MV 使用 Media3 播放器，支持播放、暂停、拖动、缓冲提示、重试及音频焦点接管。
- 私信会话、历史和发送端点按当前请求层真实路径修正；历史分页使用服务端 `more` 并阻止重复页循环，兼容无 ID 消息与会话，发送回声不会误认发送前已有的消息。输入草稿在失败后保留，错误信息显示服务端文本，聊天输入区提供表情 token 面板。
- 个人主页使用服务端头图、头像、签名、等级、听歌、动态、生日和歌单数据；本人主页不显示关注自己/私信自己。关注/粉丝列表支持下拉刷新、接近底部自动分页、去重和标签缓存。
- 最终串行验证通过：shared JVM 45 项、lyric-engine 11 项、App Full Debug 195 项，共 251 项，0 failures/errors/skipped；Min Debug Kotlin 编译和 Full Debug APK 构建成功。
- APK：`D:\py\netease-music-lite\app\build\outputs\apk\full\debug\app-full-arm64-v8a-debug.apk`，86,247,399 字节，SHA-256 `34B19B8786DCA35E2E1514A871C2004E6C30C5C54F54032DA5248679C777B44E`。
- 最终 ADB 检查没有在线设备，因此本轮未安装、未启动，也未对真实账号执行私信发送、关注或 MV/播客实际播放验证。不能把编译和单元测试替代为真机接口验收。
## 2026-09-17 截图问题继续修复

本轮完成了频道真实数据源切换、一起听头像预览、歌词稳定排版和缓动跟随、通知自定义动作、个人主页导航、私信历史归并及登录会话隔离。会员展示改为读取会员信息接口返回的等级和权益期限；表情解析覆盖常用标签和 Unicode 表情。加密请求的 JSON 特殊字符、CSRF、设备登录 header 和异常重试行为也已修正。

验证结果：Full 单元测试 122 项、shared JVM 测试 23 项、歌词模块测试 11 项通过；Full APK 和 Min Kotlin 编译通过。APK 为 `app/build/outputs/apk/full/debug/app-full-arm64-v8a-debug.apk`，SHA-256 为 `14FB48E7A644202D4E09EAD3D2FE01ED30B6CF3D6DB57133CCB5E964FD655034`。当前 `adb devices` 没有设备，未安装、未进行真机截图或真实私信发送。云贝现代签到同步仍未完成，不能把本轮描述为全部功能完成。

## 2026-09-23 新包反馈修复（0.2.5）

- 用户明确反馈问题出在新包。首页推荐歌单保存上次可见 ID，用新请求池跨冷启动轮转；首页与“我的”不再因子页面返回时的 `ON_RESUME` 自动刷新。首页刷新取消旧分页并清理加载状态；笔记空列表刷新保留刷新指示状态。
- 首页推荐歌曲目录分页不再把缺失 `total/more` 的非空页直接当作末尾；连续重复歌曲但目录游标前进时继续读取后续页，空/重复目录页安全停止，分页失败可从底部重试。首页每个歌单详情只请求 30 首，最多 3 个详情并发；其它详情调用保持原默认值。
- 播客和听书共用的节目请求在模型解码前规范化 `programDesc` 的数组、对象及空值；MockEngine 回归测试覆盖真实 `NMApi.radioPrograms` 请求路径。节目错误不再在界面直出 JSON 解析文本。
- 其他用户主页改为全宽头像/昵称/统计/简介与操作布局；关注和粉丝各自进入对应列表标签，等级/听歌不触发跳转。播放器黑胶和歌词切换区下方的两个页码圆点已移除。
- 独立只读 Reviewer 复审了分页、节目接口和主页路由，已报告的中高严重问题均关闭。未覆盖真实 Compose 点击仪器测试。
- 最终验证：shared JVM 48 项、lyric-engine 11 项、App Full Debug 204 项，共 263 项，0 failures/errors/skipped；Min Debug Kotlin 编译及 Full Debug APK 构建成功。APK `D:\py\netease-music-lite\app\build\outputs\apk\full\debug\app-full-arm64-v8a-debug.apk`，85,298,741 字节，SHA-256 `3BB6E366AA24639CBE76167528C787CE7FD82FBB2ED5E547C2369F3A6EF18D2E`，applicationId `com.litemusic.app.full.debug`，versionCode 7 / versionName 0.2.5。
- 最终 `adb devices -l` 无设备；未安装本包、未调用真实账号的播客/笔记/私信接口，不能以模拟测试代替真机行为验收。服务端候选耗尽时推荐列表仍会有真实终点，不会循环伪造相同歌曲。

## 2026-10-08 云声 0.2.35 离线灰显与自动续播修订

- 用户确认 0.2.34 所有页面没有离线灰显，歌曲自然结束后切到下一首却暂停，联网断网均有；手机未连接，用户自行实机测试，不再反复要求连接或确认版本。
- Media3 停止/准备状态观察保留状态机播放意图，明确暂停仍取消播放；相关回归先红（37 项中 3 失败）后 player-core 52 项全绿。
- 所有通用歌曲行、Daily 自定义行和播放队列接入离线完整缓存判定；使用中性灰禁用样式、灰度封面和中文原因。支持完整缓存的其他音质及同键显式重选。
- PlaylistPlayer 公共播放入口、个人主页批量播放、“下一首播放”增加最终离线核验；保持所点位置/重复项/缓存音质，所点不可用时不改播其他歌曲。筛选后的封面元数据按实际队列生成。
- 独立 Reviewer 最终复审未发现阻断问题；JDK17 验证 shared 82、player-core 52、app 437，共 571 项，0 failures/errors/skipped。Full arm64 构建成功，未构建 Min/x86。
- 交付：D:\EDGE\Yunsheng-full-v0.2.35-vc235-arm64-v8a.apk，24,024,172 字节（24.02 MB / 22.91 MiB），SHA256 B7189C2F923021800683D82C1A4EB2B1972C0BDE9CAA1B9CB59CBD7E5372DC8A。包身份 com.litemusic.app.full.debug；vc235，签名与 0.2.34 相同。
- 证据：docs/diagnostics/2026-10-08-0235-offline-autoplay.md。没有手机安装/真实 Media3 或 Compose UI 测试，不能描述为实机通过。未发布 GitHub。

## 2026-10-08 云声 0.2.36 小播放条修订

- 用户确认缺失的是应用内小播放条，锁屏通知正常。Scout确认NavGraph Scaffold.bottomBar产生mini Column与tabbar两个根节点，后者覆盖前者；4tab门控还漏掉歌单详情等路由。
- Engineer将两者放到同一Column纵向排列，mini独立条件hasTrack且route非null且非完整Player/MV；tabbar仍只在4主页面。Reviewer只读复审未发现阻断问题。
- JDK17运行App Full测试437项，0 failures/errors/skipped，Full arm64构建成功。当前无手机实测，不能声称真机通过。
- D:\EDGE\Yunsheng-full-v0.2.36-vc236-arm64-v8a.apk，19,597,413字节(19.60MB/18.69MiB)，SHA256 57401E7C6EA7B9E53F47D3FA21211C8F8D4B0D512C223B813C98B6D2583CC227。包名/签名延续0.2.35，可覆盖更新。ZIP大小差异核对未见assets/native库丢失，解压后仅classes2.dex增304B。
- 容量问题已如实回答：缓存当前128MiB(134.22MB) LRU，满后淘汰较久未用缓存，被淘汰曲目不保证离线起播；无损确实只能存较少歌曲。本轮未改容量。
- 证据docs/diagnostics/2026-10-08-0236-mini-player.md；未构建Min/x86，未发布GitHub。

## 2026-10-08 云声 0.2.37 音频缓存无上限

- 用户明确要求“不淘汰，无上限”。Scout 调查、Engineer 实现、Reviewer 独立审查；保留 0.2.36 小播放条修订。
- StreamAudioCache 使用 Media3 NoOpCacheEvictor，删除 128 MiB 常量；音频目录改为 noBackupFilesDir/stream-audio-v1。首次创建 SimpleCache 前整目录 rename 迁移旧 cacheDir/stream-audio-v1，保留 span/uid/index；失败继续用旧目录并下次启动重试；已有目标不覆盖、不合并、不删除。进程单例、仅补当前曲、读写隔离和写异常处理保留。
- 设置说明清理内容缓存仅封面/歌词，不删除音频；README 说明实际空间受磁盘限制、卸载/清应用数据会移除音频。移除了 Reviewer 指出的 bounded 旧注释和“永久保留”承诺。
- 新增真实临时目录迁移测试；最终 JDK17 执行 player-core 56 + app Full 437，共 493 项，0 failures/errors/skipped。Full arm64 构建成功（1m2s），未构建 Min/x86。
- D:\EDGE\Yunsheng-full-v0.2.37-vc237-arm64-v8a.apk，19,597,661 字节（19.60MB/18.69MiB），SHA256 80006B1D827AC0ED77FD1BE01091137F7C69B16BAAC28D55A6CD6EF4771A61EE。包名 com.litemusic.app.full.debug，vc237 / 0.2.37；签名与0.2.36一致，交付/构建哈希一致。
- 证据 docs/diagnostics/2026-10-08-0237-unlimited-audio-cache.md。未做真机安装、Android数据库迁移重载、真实超过128MiB增长和磁盘耗尽实测；不能声称实机通过。未发布 GitHub。

## 2026-10-08 云声 0.2.38 上一首与 GitHub 更新

- 用户确认此前问题已修复；本轮要求播放一会后上一首直接切前一曲，以及设置增加从 GitHub 获取最新版的更新按钮。
- 状态机移除超过3秒返回当前曲的分支；保留队列首曲回绕、随机顺序和单曲边界。共享状态机和 MediaSession navigator 回归先出现旧行为断言失败，再修复通过；Reviewer 对该部分未发现阻断问题。
- 设置 → 软件更新 → 自动更新，按需读取公开 `wang111928/yunsheng-player` 最新正式 Release，优先 API，限流/不可达时回退同仓库公开网页。只选约定文件名的 Full arm64、递增版本码；校验长度/可用哈希/实际 APK 包名和签名，下载进度、中文失败重试、未知来源权限及系统确认安装已接入。当前公开最新为0.2.29，比本地旧，不降级。
- 初审下载取消和设置重入两项P2已修；根代理进一步修复取消清理、结果交接，采用完整响应消费、每次独立文件路径、finally/onDiscard清理，并补充临时文件与取消测试。最终独立复审因子代理用量限制未完成；根代理完成最终代码复核和回归，不宣称独立复审再次通过。
- JDK17完整验证 shared83 + player-core56 + app456 = 595项，0 failures/errors/skipped；Full arm64构建成功，177tasks / 1m13s。没有构建Min/x86。
- 交付 D:\EDGE\Yunsheng-full-v0.2.38-vc238-arm64-v8a.apk；19,632,999字节（19.63MB），SHA256 740A718219ED689CAD41FE0216044A823FDD2E1F4763C0A78A8F11E6008A233D。包名com.litemusic.app.full.debug、vc238/0.2.38、签名延续0.2.37，交付与构建哈希一致。
- 证据 docs/diagnostics/2026-10-08-0238-previous-and-github-update.md、build/0238-final-verification.log。本轮未发布GitHub或安装手机；本机公开GitHub APK下载尝试连接重置，未证明真实在线下载安装成功，需要后续高版本Release及实机验证。

## 2026-10-08 云声 0.2.38 交付后代码复核

- 用户要求完成后再验代码。Reviewer本次成功完成最终源码独立只读审查，未发现阻断交付的实质缺陷，确认上一首所有入口、完整body/校验/结果交接取消清理、设置重入与防重下载、失效APK重试、GitHub正式包策略及FileProvider边界。补足上轮未完成的最终复审。
- 根代理JDK17对3个测试任务逐个加 `--rerun`，实际重新执行shared83+player56+app456=595项，0 failures/errors/skipped，BUILD SUCCESSFUL in8s，日志build/0238-code-audit-tests.log。
- 交付APK大小19632999字节、SHA740A718219ED689CAD41FE0216044A823FDD2E1F4763C0A78A8F11E6008A233D未变；本次未改生产代码或生成新包，仅补审查记录。实机GitHub下载与系统安装流程仍未验证。

## 2026-10-09 云声 0.2.38 GitHub 同步

- 用户明确反馈“测试通过，同步到github”。已发布正式Latest Release v0.2.38，保留v0.2.29/v0.2.28；URL https://github.com/wang111928/yunsheng-player/releases/tag/v0.2.38。
- Gitclone连接失败后用GitData API保留history提交62个变更，main/标签指向f6da52fec678a94ac686b1601dd20a0a46f419d6，父ef174e5fab4cd9130c02ec55f8fca30329bcb693。最终318文件逐一Git blob SHA核对一致。
- 同步源码、README、ARCHITECTURE、docs/releases/v0.2.38.md；沿用公开仓库命名和私有样本/本机诊断排除规则。没有修改开发源码或重编译实测APK。
- APK 19632999bytes，GitHub digest/local SHA一致740a718219ed689cad41fe0216044a823fdd2e1f4763c0a78a8f11e6008a233d，附SHA256SUMS.txt。LatestAPI、标签提交、附件状态和历史Release核对完成。
- 发布记录docs/diagnostics/2026-10-09-0238-github-release.md；API请求/回执在build/publish-0238。功能最终独立复审已于前轮完成，本轮发布Reviewer因用量限制失败，根代理完成发布清单核对。手机后续高版本在线升级仍未实测。

## 2026-10-10 云声 0.2.39 功能完善测试包

- 用户选定的缓存计数/离线目录、单曲收藏/自建歌单管理、主题背景强度/日推适配、导入完整性/草稿恢复、应用级更新下载/中文错误、睡眠定时和歌词跟随已实现。长期目录与音频不受内容缓存清理影响；音频无应用上限、不自动淘汰。
- 导入保留完整匹配证据、检查点、目标和成功批次；恢复重验成员，未知创建结果不重复创建。更新离开页面继续，完整包冷启动复核，未完成下载从头重试，不声称字节续传。
- QQ 免截图授权使用一次系统链接选择和精确 HTTPS 返回入口，同一会话及网易云账号校验保护；实际授权回跳尚未手机验证，其他登录保留官网流程，不声称全部自动回跳已解决。
- 独立初审发现五项问题均已处理，最终全量独立复审遇用量限制；主代理完成后续核对。JDK17 六模块 651 项单元测试，0 failures/errors/skipped；network-core 无测试源。Full arm64 构建成功，无 Min/x86。
- 交付 D:\EDGE\Yunsheng-full-v0.2.39-vc239-arm64-v8a.apk，19,770,687 字节（19.77 MB / 18.85 MiB），比 0.2.38 增加 137,688 字节。SHA256 FF93255C75F157EB52B42C62174BA25F256C6AD51E2F12E5B8CC9BF8B6B4FB78；包名 com.litemusic.app.full.debug，vc239 / 0.2.39，沿用此前签名。交付与构建哈希一致，ZIP 校验通过。
- 增量包空隙已通过仅重新打包消除；未删除资源或功能。证据 docs/diagnostics/2026-10-10-0239-validation.md、build/0239-work/tests-final.log、build-delivery.log、repackage.log。
- 最终 ADB 无在线设备，未安装、未测试真实账号写入、未发布 GitHub。下一步验证歌词跟随/睡眠暂停、QQ 返回、断网冷启动目录、导入恢复、主题手感及更新安装；不要重做已完成代码或恢复旧基线。

## 2026-10-10 云声 0.2.40 自定义睡眠定时

- 用户反馈0.2.39基本通过，本轮仅要求定时器既能自定义又有快捷设定。现保留15/30/60分钟、当前歌曲结束、取消；新增1–1440分钟自定义输入。界面与控制器共用边界，无效输入不改变已有定时，新设置从确认时重新计时。
- 根代理复核已修正数字过滤/截断会误解释粘贴输入的问题，保留原始文本并明确校验。Scout→Engineer→Reviewer流程完成，独立审查未发现阻断问题；12项睡眠策略回归（首次9项4项按预期红，后绿，补3项）。最终六模块658项，0 failures/errors/skipped，Full arm64构建成功，无Min/x86。
- 交付D:\EDGE\Yunsheng-full-v0.2.40-vc240-arm64-v8a.apk；19,774,215字节，比0.2.39增加3,528字节。SHA256 9494999A9A0B3801FCF3D6C733EBFC7EEB89EA82E8FD11E7B834B77B6BCC7639。APK实际包名/标签/版本/签名/单ABI/ZIP与交付哈希核对通过。
- 证据docs/diagnostics/2026-10-10-0240-custom-sleep-timer.md、build/0240-work/verification-build.log；基线只读比较build/0240-work/baseline。无手机安装或输入/IME/定时实测，未发布GitHub。用户可自行覆盖更新测试。

## 2026-10-10 云声 0.2.41 睡眠定时器美化

- 用户以系统计时器和旧睡眠弹层截图要求美化。自定义输入改小时/分钟滚轮，居中加粗、邻近淡化、吸附；15/30/60同排一键快捷，大字剩余时间卡片；保留当前曲结束、取消、服务计时。范围1–1440分钟，00:00拒绝，24小时锁分钟00。
- Scout调查、Engineer实施，后续Engineer用量限制由主代理完成。独立Reviewer初审的禁用轮辅助动作已修；局部复审未发现阻断问题。主代理补提交前重验与移动时禁用、先提交再启用动作、24小时停止分钟滚动、随字体同比例缩放、快捷/取消至少48dp触摸区。没有新依赖或图片。
- JDK17最终App Full测试481项，0 failures/errors/skipped，Full arm64构建成功；未重复核心模块套件，无Min/x86。证据build/0241-work/verification-delivery.log、docs/diagnostics/2026-10-10-0241-sleep-timer-ui.md。
- 交付D:\EDGE\Yunsheng-full-v0.2.41-vc241-arm64-v8a.apk，19,811,903字节（19.81MB），比0.2.40增加37,688字节。SHA256 D6A40A5D3EEDC4A351005F418042447CEC60C3BAD263110FE9A226FC25D7AF1E；包名/标签/版本/原签名/arm64-only/ZIP CRC与交付哈希核对通过。
- 仅重新打包移除4,650,087字节增量空隙，832条目解压内容完全一致。记录build/0241-work/artifact-verification.json与repackage-verification.json。本轮ADB无设备，未安装/实机滚轮或主题测试，未发布GitHub。不要重做已完成界面或恢复旧基线。

## 2026-10-10 云声 0.2.41 GitHub 同步

- 用户授权“同步github”。已发布正式Latest v0.2.41： https://github.com/wang111928/yunsheng-player/releases/tag/v0.2.41 ，非草稿/非预发布，19:19:50（Asia/Shanghai）。旧v0.2.38/v0.2.29/v0.2.28及附件保留。
- main和标签均为fb68575c164d371e3cd720b9175184d3871ba5c2，父f62a1c12a1fbbd8c67b96f17d2ed9500aa69273a，保留用户先前README提交。61变更，339最终公开文件逐一blob SHA核对一致。保留ZXing JAR、主题资源和旧release md；公开README/ARCHITECTURE/新版本说明已更新，root name沿用Yunsheng。
- APK原样19,811,903字节，GitHub digest/local SHA均d6a40a5d3eedc4a351005f418042447cec60c3bad263110fe9a226fc25d7af1e；附SHA256SUMS.txt，其资产digest也核对一致。签名再次验证通过，未重编译、未构建Min/x86。
- Scout发布范围核查完成；Reviewer审查中的测试样例/文档范围不一致已通过收窄描述关闭并复审确认。仅排除原图/完整OCR夹具及直接依赖夹具的测试，通用测试可能保留公开曲名示例。不上传本机诊断或私有配置。
- 发布证据docs/diagnostics/2026-10-10-0241-github-release.md与build/publish-0241/final-verification.json。GitHub Latest/标签/源码/附件核对通过；本轮未安装手机或重跑已有功能回归，手机在线更新仍未实测。

## 2026-10-11 云声 0.2.42 QQ 登录返回

- 用户要求修复登录跳转，最后明确“剩下的你直接做，我还有事，不想动手”；主代理完成独立副本和正式包真实授权，不再要求用户重复操作。正式应用未清数据，音频无上限策略/界面沿用0.2.41。
- 根因更正：QQ返回实际进入云声AuthCallbackActivity，旧matcher不接受真实pt_openlogin_data及connect.qq.com空路径，由我们拒绝兜底转浏览器。已保持原p完整并移除外层browser schemacallback，严格匹配原参数和值、三项native新增字段、单次5分钟pending和原WebView；最终仍通过网易云账号接口校验。
- 修复首个window.open导航模式、限制mobile UA于精确graph/xui登录入口、禁止一次性/jump重载、取消后可重试和窄范围ERR_ABORTED抑制。微博bridge限制官方来源/安装包；其他提供商继续官网流程，未声称全部原生回跳支持。
- Scout/Engineer/Reviewer流程完成，最终独立只读审查无阻断问题。App Full492项测试0failures/errors/skipped，三个Node桥合约通过；Full arm64构建成功1m19s，无Min/x86。元数据、签名、单ABI、ZIP CRC、交付哈希核对通过。
- 实机独立副本：官网→QQ原生，取消→重试→同意头像昵称授权→最新boolean诊断return全true/restored→项目4底栏首页；force-stop冷启仍登录。正式包覆盖安装Success，手机系统默认打开中QQ ssl域由实验副本移交正式包(实验域Disabled)，正式包也完成QQ原生授权并自动回项目首页。
- D:\EDGE\Yunsheng-full-v0.2.42-vc242-arm64-v8a.apk；19,813,295bytes(19.81MB/18.90MiB)，SHA256 DE26800906F44C2B25B5788CB5CFFC8C6557B9A32B5D7774150C62A28AA8BBD1；包名com.litemusic.app.full.debug、vc242/0.2.42，签名延续0.2.41。正式AUTH_HANDOFF_EXPERIMENT=false，不写probe布尔诊断。
- docs/diagnostics/2026-10-11-0242-login-return.md与docs/releases/v0.2.42.md；build/0242-work存Gradle日志/私有设备XML/QQ只读分析APK等，绝不整体上传。未发布GitHub。其他真实账号提供商未逐一授权；授权期间进程被杀会安全失效重登录。

## 2026-10-11 微信跳转追查，未实现

- 用户追问“微信呢，只有QQ可以跳转？”。已明确0.2.42仅QQ真实native回跳完成；原“已完成”不能表示全部登录方式完成。微信目前官网网页流程，没有OpenSDK/WXEntryActivity/专用native会话，QQ matcher不复用给微信。
- Scout只读调查完成；主代理读取微信官方网站/移动/Android接入指南，明确网站快速登录针对Windows/Mac，移动原生走已审核应用SDK。当前网易云公开登录配置返回ctWebLogin.main.0.3.7.1cebd5b7.js，源码微信按钮type10经/api/sns/authorize、clientType=web2；该组件无weixin://，没有本轮动态服务端或真正微信grant验证，不作永远无法实现的断言。
- 原登录副本已不在设备；重新构建/安装独立242-authprobe成功，仅为诊断不覆盖正式版。但手机com.vivo.familycare.local设备停用时间拦截副本启动，未绕过/调整停用设置。单独Chrome headless启动被工具自动审批拒绝，理由仅blocked by policy；未换方式绕过，后续只读公开文档和脚本。
- 没有微信功能改动、没有新正式版本/交付APK、没有GitHub发布。0.2.42正式APK/哈希不变。证据docs/diagnostics/2026-10-11-wechat-login-investigation.md；本地public-docs样本/诊断脚本在build/0242-work，不整体公开上传。接下来需真实官方移动授权入口和会话返回合同；不自造scheme/不把微信授权票据当网易云登录。

## 2026-10-11 微信实机续查：当前二维码禁止相册识别

- 用户“干，授予权限”并保留先前自行完成测试委托。副本现能正常打开，未修改家庭控制；独立Chrome仍被工具自动审批blocked by policy，未改启动方式规避，直接在已授权手机副本读官网入口。
- 实时官网微信进入open.weixin.qq.com/connect/qrconnect，scope=snsapi_login，返回music.163.com/back/weichat。所有快登节点隐藏，无native链接；快登inline脚本使用PC客户端localhost端口桥。CDP即时mobile UA成立，但reload会被既有LoginScreen恢复desktop，因此未穷尽全部移动网页入口。
- 测试“保存官网QR并拉起微信扫一扫”：真实QR470x470/58021bytes，微信动态shortcut可打开扫一扫，相册图片经ZXing与原QR匹配。实际微信8.0.78返回“只支持摄像头识别、不支持长按或相册读取”，没有进入可授权登录页。之前仅以打开MMWebViewUI称到授权页不准确，已更正。
- 因实际方案无法完成同手机登录，Engineer本轮三个WechatQrAssist临时源码/测试已撤销，未接LoginScreen/Manifest/QQ。新辅助六测试RED日志保留作为试验，不属于交付回归；生产仍是0.2.42已验证QQ，不发布虚假保存/拉起按钮，不伪装扫描来源或网易云签名。
- 撤销后App Full492测试0failures/errors/skipped，BUILD SUCCESSFUL。手机临时二维码+4截图仅按精确自身MediaStore id/path删除，复查无结果；本机含相册两图和临时QR也已删，CDP转发解除。私有诊断永不整体公开。
- 正式版本次初见登录页，按委托重新完成QQ头像昵称授权，自动回正式4底栏首页；force-stop再启动仍登录。没有clear data、改变歌单或音频缓存。APK SHA仍DE26800906F44C2B25B5788CB5CFFC8C6557B9A32B5D7774150C62A28AA8BBD1，19,813,295bytes，无新包/无GitHub发布。
- 本次目标尚未达成：当前网站合同与二维码限制没有支持微信原生自动回跳；需网易云提供可受理云声callback的官方移动授权/会话桥。不是缺用户权限，不能继续强行绕过微信识别限制。完整证据docs/diagnostics/2026-10-11-wechat-login-investigation.md；后续别再重试已被真实结果否定的相册扫码方案。

## 2026-10-11 云声 0.2.42 QQ 正式包 GitHub 同步完成

用户要求“把qq这个包同步git”并继续；按版本新增 v0.2.42 Latest 正式 Release。仓库 wang111928/yunsheng-player，main 与 v0.2.42 为 214ef1d1c29991b98d5eaa9f37c2b01cf2b4f8bf，父提交 fb68575c164d371e3cd720b9175184d3871ba5c2，Tree edec946ed6d5168b83b994c433e2f88ef1af395f。340 个公开文件 SHA 全匹配、16 个变更、无删除；README/ARCHITECTURE/版本说明已同步，旧 Release 和附件保持。

原样上传 D:/EDGE/Yunsheng-full-v0.2.42-vc242-arm64-v8a.apk，19813295 字节，SHA256 DE26800906F44C2B25B5788CB5CFFC8C6557B9A32B5D7774150C62A28AA8BBD1，GitHub资产digest一致，另附SHA256SUMS。正式身份 com.litemusic.app.full.debug / vc242，原签名，arm64；没有发布构建目录中 authprobe 或已撤销微信辅助。Release ID 409224250，公开地址 https://github.com/wang111928/yunsheng-player/releases/tag/v0.2.42。

本轮3个Node合约重跑通过；App完整测试既有492项成功，未重跑Gradle/重编译/手机安装。Scout额度失败由主代理调查，Engineer整理3文档，Reviewer独立只读发布审查无阻断。发布后再次验证Latest、标签/main、父关系、340源码hash和新旧资产。详情 docs/diagnostics/2026-10-11-0242-github-release.md 与 build/publish-0242/final-verification.json。未经认证API共同出口限额，改读公开最新Release页面HTTP200，正确跳转v0.2.42。用户此轮仅要求同步；微信沿用官网，不声称原生自动回跳成功。
