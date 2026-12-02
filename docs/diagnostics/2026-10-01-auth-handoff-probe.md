# 登录应用跳转实验

用户已授权尝试现有登录方式的应用跳转。此实验以官网生成的授权会话为起点，目标是减少截图和应用切换，并验证授权结果能否在原 WebView 中完成网易云登录。

**状态（2026-10-02）：用户要求停止自动跳转实验，改为保留可用的网页登录方式并优先优化 UI 和主题。实验更新安装已返回 Success，但没有更改 Android 域链接打开设置，也没有完成 HTTPS 回跳端到端验收。后续稳定构建保持实验关闭，不再继续原生跳转测试。**

## 隔离与约束

- Gradle 参数 `-PnmlAuthHandoffExperiment=true` 创建独立的 Full arm64 调试副本，包名 `com.litemusic.app.full.authprobe`，显示名称带“登录实验”。
- 默认构建仍为 `com.litemusic.app.full.debug`，实验开关默认关闭；不覆盖、退出或清除稳定版账号。
- 不生成 Min、x86 或通用 ABI 安装包。
- 保留官网协议确认、用户授权、网页与扫码回退；不自动同意协议，不将社交平台 token 当作网易云登录状态。
- 只有现有 `AuthRepository.completeLogin()` 的网易云账号校验成功才算完成登录。
- 诊断只记录固定阶段、路由匹配布尔值和允许的参数名称，不记录 Cookie、二维码、授权地址参数值、账号资料。

## 证据与待验证项

| 方式 | 已有证据 | 实验目标 |
| --- | --- | --- |
| QQ | 公开 H5 脚本生成原始 `p`；设备 QQ DEX 证明 `schemacallback` 用于选择浏览器包，结果仍以 HTTPS ACTION_VIEW 返回 | 保留原始 `p`，实验接收精确 HTTPS jump；需用户允许系统域链接打开后再验证 |
| 微博 | 官方 `oauth2H5.js` 的 `#callClient` 生成 `sinaweibo://browser`；原页面查询授权状态，成功后转入返回 URL | 尝试触发官方客户端拉起，防止重复拉起；没有微博时保留网页登录 |
| 微信 | 网易云官方入口实际进入 `open.weixin.qq.com/connect/qrconnect` | 继续核查网页快速登录的适用平台，不猜测未经证实的原生协议 |
| 网易云扫码 | 现有官网组件已经生成并轮询二维码 | 保留可用流程；是否能直接由本机客户端处理当前二维码尚待证据 |
| 手机号、邮箱 | 官网组件内部完成表单登录 | 保持网页流程，成功后由现有账号校验进入项目 |

## 验证记录

- 实验前手机稳定版：版本 `0.2.22`，versionCode `222`。
- 手机已安装 QQ、微信和官方网易云，未安装微博。
- 新增风险契约测试首次运行失败于新参数尚未实现，记录在本地 `D:\tools\temp\nml-auth-handoff-probe\red-test.log`。
- 应用单元测试：297 项，0 失败、0 错误、0 跳过；稳定默认配置与实验配置均运行通过。QQ 生命周期和微博触发脚本的 Node 契约测试通过。
- 独立审查发现并关闭：重复回跳 Activity、回跳常量引用不一致、Release 意外启用实验功能、微博反复点击客户端按钮。微博首次按钮点击后立即停止，AJAX 监听器晚绑定时保留手动官网按钮。
- 实验参数禁止 Min、聚合任务和非 FullDebug 构建；`generateFullReleaseBuildConfig` 只用于核对 release 的实验标志仍为 `false`，没有编译 Release 安装包。
- 初版 APK 为 22,007,646 字节。后续 HTTPS 回跳候选覆盖同一导出文件，最新数据见下节；签名与现有调试签名一致，只有 arm64。
- 实机安装返回 `Success`。手机同时保留稳定 `com.litemusic.app.full.debug` 的 `0.2.22` 和实验 `com.litemusic.app.full.authprobe` 的 `0.2.22-authprobe`。
- 首次 QQ 实机反馈为仅显示“一键登录”页，腾讯提示安装新版 QQ；设备实际已安装 QQ 9.3.70。此提示来自网页拉起超时，不能单独作为未安装证据。
- 同一 QQ 顶层文档已具备官方授权数据。只记录布尔值及参数名的 CDP 检查确认 `pt.browser.setLocation` 生成了 `wtloginmqq://ptlogin/qlogin`，包含 `p` 和 `schemacallback`；真实触摸曾短暂打开 QQ AgentActivity 后进入系统浏览器，未观测到应用 handoff 的 outbound 阶段。
- 实验增加了主框架、精确 QQ origin 限定的 WebMessage 桥。在真实 `#onekey` 手势的 5 秒内接转 QQ 最终生成的 URI，不改 `p`；成功转发后吞掉原 location/iframe 的重复调用，避免原浏览器回跳与应用回跳竞争。Node 先加入重复路径不得调用原方法的断言，看到失败后修复并通过。
- 新旧 WebView 导航重载统一处理。独立审查发现旧 scheme 导航可以绕过新桥手势窗口，已移除该路径的直接 handoff；原导航只拦截，只有通过新桥来源校验的消息能启动实验授权。
- 桥首版的应用单元测试 297 项全通过，Full arm64 APK 编译通过。最新实机测试正在等待用户完成真实一键登录；授权返回与实际网易云登录仍未验收。

## QQ 原生返回的后续证据与实验

真实手势的受限 WebMessage 桥返回了 `accepted/uiTrusted/originTrusted/mainFrame=true`，证明拉起入口已到达应用。用户两次反馈原生 QQ 授权后仍进入浏览器，因此不能把桥接成功算作登录成功。

只读分析已安装 QQ 的 `QuickLoginAuthorityActivity` 与 `WebQuickAuthHandler.s`：后者以原始 `p` 为基础，保持 scheme、host、path，保留原始查询参数，添加 `keyindex`、`clientuin`、`clientkey` 后使用 ACTION_VIEW。`schemacallback` 仅参与选择已知浏览器包，未找到自定义应用 scheme 对应的浏览器时仍走默认浏览器。此前将该字段理解为通用应用回跳协议不适用于此分支。

候选实现仅在实验版启用 `.AuthCallbackActivity` 的 `https://ssl.ptlogin2.qq.com/jump` 路由，不声明 autoVerify 或域所有权；稳定版 Activity 禁用。只有原始 QQ 顶层文档仍存活且未变化、90 秒内存在同一次 pending 会话、全部原始查询值一致、非空 `openlogin_data`、新增键恰好为原生三个字段时才恢复原 WebView。结果只用于继续官网流程，网易云 Cookie 与账号校验仍是成功依据。重复、过期、其他会话、其他来源或异常参数不接受；未匹配的 jump 显式交给正常浏览器包，避免过滤器循环。

Android 16 对未验证 HTTPS 链接的处理需用户在系统“打开链接”设置明确选择此实验副本。这一步尚未获用户选择，尚未进行最终真实授权验收。不会通过 ADB 静默接管域链接，也不把该入口合入稳定版。

后续验证（2026-10-01）：

- 默认配置与实验配置的应用单元测试各 309 项通过；三个 Node 登录脚本契约测试通过。
- HTTPS 会话消费新增测试先因缺少实现编译失败，之后通过。Matcher 针对完整有效回跳测试：查询重排/编码等价、来源/端口/userinfo/fragment/path 篡改、旧会话、缺失或重复字段、过期与重复消费、合法 intent 包装和错误 scheme。
- 独立审查发现并关闭弱引用丢失后 pending 遗留，以及接受 intent 请求但拒绝其 HTTPS 返回的不一致。
- 默认合并 Manifest 核对 `.AuthCallbackActivity enabled=false`；实验包同一组件启用、HTTPS filter 精确 `/jump`，无 autoVerify；MainActivity 仅 launcher。
- 设备 APP_BROWSER 解析返回系统选择器，实际包查询有 vivo 与 Chrome；候选改为枚举实际浏览器、在不打开网址的情况下解析默认浏览器，未匹配链接使用显式浏览器 Intent，避免过滤器循环。
- FullDebug 实验编译成功。最新导出 `D:\EDGE\NeteaseMusicLite-full-v0.2.22-authprobe-arm64-v8a.apk`：22,025,359 字节（约 21.01 MiB）；SHA-256 `55dfc4f01cad0d5fa8a695be2b1210c17e0e89e9e444fc71e38d9c6a6373d36d`。aapt 确认包名 `com.litemusic.app.full.authprobe`、版本 `0.2.22-authprobe`、仅 arm64；apksigner 验签通过。
- 更新安装最终返回 Success。端到端 QQ 回跳尚未验证，不能声称自动登录已修复；用户随后停止此实验。微博设备未安装、微信/官网扫码的直接本机授权协议仍无可用证据。

## 微信与官方扫码的边界

微信 `qrconnect` 页面内的快捷登录使用官方服务探测，仅探测成功时展示控件，用户点击后再请求授权并重定向。匿名页面源码未发现 Android `weixin` 应用拉起路径。本轮不自行显示服务端隐藏的快捷登录按钮，不猜测微信回跳协议。

官方网易云安装包 Manifest 可见 `orpheus` 等深链声明，但这种通用声明不足以证明有“直接处理当前网页登录二维码”的参数合同。因此本轮保留官网扫码流程，没有拼造扫码授权深链。

## 公开参考

- 微博官网网页授权脚本：https://api.weibo.com/oauth2/js/oauth2H5.js
- Android WebView 导航与数据隔离：https://developer.android.com/develop/ui/views/layout/webapps/webview
