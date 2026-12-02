# QQ 登录自动跳转可行性

## 用户目标

从网易云官方登录组件中点击 QQ 后，直接打开手机 QQ 完成授权，随后返回本项目并确认网易云登录成功，减少截图与应用切换。

## 已确认事实

- 当前 0.2.22 只保留官方入口；网页内部 QQ 登录已由用户验收通过。
- `LoginWebAuthRoute.kt` 在 QQ 初始登录页追加 `pt_no_onekey=1`，并拦截 `wtloginmqq`。这是有意保留网页登录会话的策略，不是手机未安装 QQ。
- 0.2.20 真机调查记录表明，原生一键授权的 HTTPS 回调曾进入外部浏览器，本项目 WebView 无法接回该浏览器的登录会话。依据：`2026-09-30-0220-validation.md`。
- 当前 Manifest 没有授权回调的 VIEW/BROWSABLE 注册；MainActivity 仅处理播放器入口。
- 缓存的 QQ 公开静态脚本 `qq-login-10.js` 存在 `wtloginmqq://ptlogin/qlogin` 与 `schemacallback`，也有面向不同浏览器的返回协议映射。因此网页授权返回自定义容器存在调查价值，不能简单断言必须集成原生 SDK。

## 可行性判断

拉起 QQ 与接收有效的网易云登录会话是两个独立条件。现有证据支持继续验证 QQ 网页授权的 scheme callback，但尚未确认本机 QQ 是否接受自定义回跳协议、返回 URL 的确切结构，以及它能否在原 WebView 内完成网易云回调。

不能通过删除拦截或直接打开 QQ 首页就宣称登录自动跳转完成。接入前需要验证：

1. 由官网创建的有效授权上下文能否通过 QQ H5 handoff 返回本项目。
2. 返回后使用当前授权会话继续处理第一方签名回调，不将浏览器 Cookie 或 QQ Token 当作网易云登录结果。
3. 账号校验完成后才切首页；取消、无 QQ、进程回收和回调不匹配均能返回官方网页登录。

原生 QQ SDK 为另一条路线，但其 QQ 登录凭据不会自动等于网易云登录会话；仍需网易云接受对应客户端的登录接入。该路线目前没有项目配置证据。

## 官方参考

- Android WebView 导航与应用数据隔离：https://developer.android.com/develop/ui/views/layout/webapps/webview
- 腾讯云 QQ 登录回调 API 文档（归档）：https://main.qcloudimg.com/raw/document/product/pdf/630_14715_cn.pdf

本次是可行性核查，未修改现有登录行为，未退出手机账号，未生成或覆盖新的安装包。
