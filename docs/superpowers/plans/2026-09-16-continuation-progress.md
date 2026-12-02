# 2026-09-16 Lite 续作进度

沿用 `2026-09-13-social-player-chat.md` 与对应设计规格；已有实现不重做、不回滚。当前工程没有 Git 元数据，采用源码备份和哈希比较。

## 基线证据

- 运行 `:shared:jvmTest :lyric-engine:testDebugUnitTest :app:testFullDebugUnitTest`，固定 JDK 21、`D:\gradle-user-home`，使用 `--offline --no-daemon --no-parallel`。
- shared：19 项，1 项失败；`EventModelsTest` 嵌套互动信息测试在 `post?.liked` 断言得到 null。Scout 已确认样本过度转义，不能据此放宽生产解析。
- lyric-engine：6 项，0 失败。
- app Full Debug：30 项，0 失败。
- ADB 设备列表为空，本轮尚无真机验收证据。

## 分工与待验证事项

- [x] Scout：只读调查完成，确认现有版式/接口已实现，指出评论空线程、私信归属、一起听刷新及生命周期缺口；未修改文件。
- [x] Engineer（播放器）：歌词加载取消、请求归属、切歌/空队列清空及快速切歌回归。
- [x] Engineer（社交）：私信发送/历史归属、防重、回显合并；一起听刷新/退出/账号切换与轮询生命周期；修正动态测试样本。
- [x] Engineer（动态 UI）：空评论标识明确错误、评论重试、刷新/翻页恢复、系统文本分享和图标语义；服务端关注值与本地操作覆盖分离。
- [x] Reviewer：独立只读审查与限定复审；全部已报 findings 已关闭，无残留阻塞问题。
- [x] 主代理：核对文件范围、独立运行相关测试和 Full 构建、Min 编译，记录真实结果。

## 中途验收

- 配置的 `deepseek-flash` Reviewer 返回账号不支持错误，未产出审查结论；已改派可用默认模型的原生子代理担任独立只读 Reviewer。
- 主代理线程栈确认孤立 Lite Test worker 卡在歌词 mutation 测试的 `runBlocking` 中，父进程不存在；精准停止该进程释放 `classes.jar`。失败时未完成 Deferred 的清理纳入修复。
- 主代理发现私信发送成功用空历史合并 pending 会丢失已加载历史，已交回 Engineer 修复并补测。
- 主代理串行运行 `:shared:jvmTest :lyric-engine:testDebugUnitTest`，退出码 0，`BUILD SUCCESSFUL in 17s`；shared 19 项无失败，lyric-engine 6 项无失败（源码未变，任务 up-to-date）。
- 主代理用缓存的 Kotlin 2.1.20 编译器和 JUnit 在临时源码副本验证歌词测试：正确实现 6/0，JUnit 时间 0.101s、退出码 0；仅临时副本移除请求归属判断后 6 项中 3 项明确断言失败（旧成功、旧失败、A→B→A），JUnit 时间 0.106s、正常退出码 1，无挂起。项目中的生产源码未用于 mutation。副本与编译结果在 `D:\tools\temp\nml-lyric-sensitivity-20260916`。

## 最终本地验收

- 主代理运行 `:app:testFullDebugUnitTest :app:assembleFullDebug :app:compileMinDebugKotlin`，固定 JDK 21 和 Gradle 缓存，参数 `--offline --no-daemon --no-parallel`；最终退出码 0，`BUILD SUCCESSFUL in 21s`，185 actionable tasks。
- 该组命令首次失败于私信泛型声明缺 `>`，修正后又发现两项新增私信测试把时间顺序写反；按实际时间升序更正期望，未为错误测试改动生产排序逻辑。
- XML 汇总：shared 19、lyric-engine 6、app Full Debug 66，共 91 项；failures/errors/skipped 均为 0。
- Full Debug arm64 APK：`D:\py\netease-music-lite\app\build\outputs\apk\full\debug\app-full-arm64-v8a-debug.apk`。
- APK 大小 94,559,401 字节；SHA-256：`a557ade7d957321dc25297e329e52068c56461cd833c45d4d512a0034a8a8198`；ZIP 原生库仅 `arm64-v8a`。
- 修复后默认模型原生 Reviewer 最终只读确认泛型三处均正确，之前所有 findings 关闭；没有把不支持的 deepseek 角色调用当成审查成功。
- ADB 复核仍为空；未安装、启动新包，也未发送真实私信/邀请、点赞、关注或退出真实房间。

## 本轮源码文件范围

均相对于项目根目录；原有其它模块源码、Gradle/ABI 配置、图标及旧计划保持原样。

- `app/src/main/kotlin/com/litemusic/app/feature/player/PlayerViewModel.kt`
- `app/src/main/kotlin/com/litemusic/app/feature/player/LyricLoadCoordinator.kt`（新增）
- `app/src/main/kotlin/com/litemusic/app/feature/notes/NotesViewModel.kt`
- `app/src/main/kotlin/com/litemusic/app/feature/notes/NotesScreen.kt`
- `app/src/main/kotlin/com/litemusic/app/feature/msgs/MsgViewModel.kt`
- `app/src/main/kotlin/com/litemusic/app/feature/msgs/MsgsScreen.kt`
- `app/src/main/kotlin/com/litemusic/app/feature/together/TogetherViewModel.kt`
- `app/src/main/kotlin/com/litemusic/app/feature/together/TogetherScreen.kt`
- `app/src/main/kotlin/com/litemusic/app/data/MsgRepository.kt`
- `app/src/main/kotlin/com/litemusic/app/data/TogetherRepository.kt`
- `app/src/main/kotlin/com/litemusic/app/di/AppModules.kt`
- `app/src/test/kotlin/com/litemusic/app/feature/player/LyricLoadCoordinatorTest.kt`（新增）
- `app/src/test/kotlin/com/litemusic/app/feature/notes/NotesFeedStateTest.kt`
- `app/src/test/kotlin/com/litemusic/app/feature/msgs/MsgPresentationTest.kt`
- `app/src/test/kotlin/com/litemusic/app/data/TogetherRepositoryTest.kt`（新增）
- `shared/src/commonTest/kotlin/com/litemusic/shared/api/EventModelsTest.kt`（仅样本修正）

## 仍待外部验收或协议确认

- 按 `docs/reconstruction-verification.md` 逐项真机验收触控、播放、歌词、动态和私信。
- 本地歌曲不再误请求在线负 ID；本地 `.lrc` 在播放详情中的接线仍需后续完善，不能将清空歌词声称为本地歌词加载完成。
- 私信回显容差是展示层匹配，真实发送端点和服务器时间仍需用户指定对象手动确认。
- 一起听创建、直接加入、实时聊天和跨设备播放同步保持原来的协议边界，未冒充已实现。

## 实施约束

- 底栏采用最新已落地的 `首页 / 歌单 / 笔记 / 我的`。
- 保留深色卡片、黑胶点击歌词、高潮标记、歌曲动作面板和队列。
- 不猜测一起听创建、接受邀请、实时聊天或播放同步协议。
- 不自动发送真实私信、邀请或退出真实房间；本地测试使用可控响应。
- 继续原目录工作；源码备份仅用于比较，不能覆盖当前代码。

六类功能与子代理验收方法见 `docs/reconstruction-verification.md`。测试和构建成功不能替代真机交互及真实账号接口验证。
