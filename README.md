# 云声（netease-music-lite）

软件名称自 0.2.29 起为“云声”。四套名画主题使用各自的启动画面；旧安装的应用身份和数据存储保持兼容。

自 0.2.37 起，播放音频缓存不设应用容量上限，也不会按使用时间自动淘汰。当前播放歌曲完整缓存后，可在断网或重启应用后继续播放；仅缓存了部分内容的歌曲不保证离线起播。音频保存在应用私有持久目录中，升级时自动迁移旧缓存；设置中的“清理内容缓存”只清理封面和歌词，不删除歌曲音频。实际可用空间受手机剩余存储限制，卸载应用或清除应用数据会删除这些音频。

GitHub 正式版本发布在 [wang111928/yunsheng-player](https://github.com/wang111928/yunsheng-player/releases)。自 0.2.38 起，设置提供更新入口，按需检查正式 Release、下载 Full arm64 安装包并交给 Android 确认安装。更新要求安装包与当前应用包名、签名一致且版本号更高；不降级到 GitHub 上较旧的版本。维护者后续发布应保留 `Yunsheng-full-v版本-vc版本号-arm64-v8a.apk` 命名、递增 `versionCode` 并沿用签名，更新器才能正确识别并覆盖安装。

0.2.39 增加音频占用、完整/部分缓存曲目数和剩余存储统计，独立保存离线歌单目录；增加单曲收藏到自建歌单、歌单内搜索/显示排序、改名/简介和批量移除。导入草稿按账号持久化，保留图片匹配证据、选择、目标和部分写入记录；更新下载由应用持有，完整安装包重开后重新校验，未下载完成的任务可重试。播放页增加睡眠定时，并修订歌词自动跟随；日推及风格推荐跟随主题，背景有淡雅/均衡/浓郁三档。QQ 直接授权入口需要 Android 链接选择，端到端验证边界见 [0.2.39 验证记录](docs/diagnostics/2026-10-10-0239-validation.md)，不代表全部第三方登录已实现自动回跳。

0.2.40 按测试反馈调整睡眠定时器：保留 15／30／60 分钟快捷设置及当前歌曲结束后暂停，同时支持输入 1–1440 分钟的自定义时长。新设定从确认时重新计时；无效输入不会启动，也不会改变已有定时。计时由播放服务管理，关闭定时弹层后继续运行。

0.2.41 美化睡眠定时器：自定义时长改为小时／分钟滚轮，选中数字居中放大，滑动后自动吸附；15／30／60 分钟改为同排快捷按钮。状态卡显示大字剩余时间，另保留当前歌曲结束后暂停和取消定时。支持 1 分钟至 24 小时，24 小时时分钟固定为 00；按钮沿用主题颜色与按压回弹，滚轮随系统字号放大。Full arm64 包约 19.81 MB，验证范围见 [0.2.41 验证记录](docs/diagnostics/2026-10-10-0241-sleep-timer-ui.md)。

0.2.42 修复 QQ 登录授权回跳：在系统允许云声打开 `ssl.ptlogin2.qq.com` 后，官网内的“QQ登录”可进入 QQ 原生授权，并将本次返回交给原登录页面完成账号校验。真实手机已验证授权、取消后重试和登录后的冷启动；只接收同一会话的返回，不信任回调参数作为登录凭据。其他方式继续走官网流程，本版不表示微信、微博等已全部支持原生自动回跳。Full arm64 包约 19.81 MB，验证范围见 [0.2.42 验证记录](docs/diagnostics/2026-10-11-0242-login-return.md)。

> 依据《网易云音乐重构方案（精简聚焦版·OriginOS6适配）》文档实现的重构版网易云音乐 Android 客户端。
> 综合 BiliPai / PiliPlus / PiliPlus-personal / 知乎++ 等项目的架构与功能优点，聚焦 11 项核心功能。

## 一、项目结构（对应文档 3.2 七模块）

```
netEase-music-lite/
├── shared/          KMP 纯 Kotlin 核心层（三通道加密 / API / 模型 / 播放器状态机 / 用例）
├── network-core/    OkHttp 配置 + Cookie 管理 + API 网关（5s 去重）+ WebSocket 管理
├── data-core/       Room + DataStore + ContentCache 双层缓存 + 凭证加密备份
├── lyric-engine/    LRC/YRC 解析 + 逐字渲染 + 翻译合并 + 本地 .lrc 加载
├── player-core/     Media3 播放服务 + 音质降级链 + 音频持久缓存 + 队列持久化 + 锁屏歌词
├── design-system/   多套配色与名画主题 + 通用组件 + 黑胶唱片 + 毛玻璃 + 震感
└── app/             Android 应用壳（Clean Architecture：feature/data/di/navigation/ui）
```

## 二、当前交付版本

| Flavor | 包含 | 目标体积 |
|--------|------|---------|
| full（完整版） | 播放、歌词、歌单、搜索、登录、收藏、本地音乐、签到、私信、关注、评论、一起听等 | 安装包 < 35 MB |

- 仅 arm64-v8a（splits），R8 全量混淆，compileSdk/targetSdk 36（Android 16），minSdk 28
- 当前只构建 Full arm64：`gradlew :app:assembleFullDebug`。

## 三、核心功能与对应模块（文档第一章清单）

| 功能 | 实现位置 | 状态 |
|------|---------|------|
| 登录与会员 | app/feature/auth（WebView 官方登录 + 扫码兜底）+ data-core/AuthStore | ✅ |
| 私信 | app/feature/msgs（Full） | ✅ 发送端点待抓包校准 |
| 关注 | app/feature/social（Full） | ✅ |
| 收藏音乐 | data/PlaylistRepository（红心） | ✅ |
| 创建歌单 | app/feature/library + playlist | ✅ |
| 选择音质 | shared/util/Quality + player-core 降级链 + 设置页 | ✅ |
| 一起听 | app/feature/together（Full） | ⚠️ 轮询降级版，WebSocket 协议待逆向 |
| 查看歌词 | lyric-engine + app/feature/player（逐字/翻译/全屏/锁屏） | ✅ |
| 歌曲评论 | app/feature/comment（Full） | ✅ |
| 签到 | app/feature/signin（移动端+PC端双签、云贝任务） | ✅ |
| 本地音乐 | app/feature/localmusic（MediaStore 实时查询、.lrc、混播） | ✅ |

## 四、环境要求

- JDK 17（本机验证路径 `D:\tools\jdk17`）
- Android SDK：platform 36 + build-tools 36（`D:\tools\android-sdk`）
- Android Studio（可选，命令行亦可）

## 五、构建步骤

```powershell
cd D:\py\netease-music-lite
$env:JAVA_HOME="D:\tools\jdk17"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat :app:assembleFullDebug
# 产物目录：app\build\outputs\apk\full\debug\
```

## 六、风险清单（文档第六章的工程化落地）

1. **加密通道**：weapi（AES-CBC 双层 + RSA 反转 secKey）、eapi（AES-ECB + md5forencrypt，hex 输出）已按官方客户端算法实现（shared/crypto，单元测试覆盖）。xeapi（X25519 ECDH + AES-ECB + AES-128-GCM）已按 NeteaseCloudMusicApiEnhanced 真实算法实现，待接入 publicKeyState 引导获取（官方接口抓包），接入前降级链为 eapi → weapi。
2. **-460 风控**：写操作（收藏/歌单/评论/关注/私信）全部走 eapi 通道，`eapiPost` 内建 xeapi→weapi 降级。
3. **私信发送**：`/api/msg/private/send` 端点格式基于公开资料，若失败需抓包校准字段。
4. **一起听协议**：官方 WebSocket 协议未公开，当前为「REST 房间 + 5 秒轮询」降级方案（对应文档 2.9 降级方案），`TogetherRepository.connectWs` 预留接入点。
5. **扫码登录**：新注册账号可能要求手机验证，主推 WebView 网页登录。
6. **API 变更**：核心层隔离，接口变更只需改 shared/api/NMApi.kt。

## 七、性能目标（对应文档第四章，需真机验证）

| 指标 | 目标 | 手段 |
|------|------|------|
| APK 体积 | Full < 35 MB；尽量缩小 | 仅构建 arm64、R8、无冗余依赖 |
| 冷启动 | < 400ms | AppWarmup + SplashScreen + 主线程最小初始化 |
| 列表/歌词滚动 | 144fps | Compose 强模式（@Immutable/@Stable）+ LazyColumn + key |
| 播放内存 | < 150MB | 渐进式队列 + 图片缓存上限 |
| 续航 | 息屏 > 20h | 前台 Service + 小核调度（待接入） |

Baseline Profile：`app/src/main/baseline-prof.txt` 占位，真机用 Macrobenchmark 采集后替换（后续迭代）。

## 八、参考项目

- [BiliPai](https://github.com/jay3-yy/BiliPai)：多模块 Gradle / Compose 强模式 / AppWarmup
- [PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus)：网易云第三方客户端（Flutter），功能与播放体验参考
- [PiliPlus-personal](https://github.com/ZnnnnnH2/PiliPlus-personal)：精简哲学、4 Tab、flavor 裁剪
- [知乎++](https://github.com/zly2006/zhihu-plus-plus)：KMP 核心层、三通道加密、体积控制

仅供个人学习研究参考。使用第三方客户端需遵守法律法规和平台服务条款，尊重音乐版权，支持正版。


