# 微信登录跳转调查：尚未实现原生自动回跳

用户指出“微信呢，只有 QQ 可以跳转？”。0.2.42 的完成范围是 QQ 原生拉起、授权返回及网易云账号验证；此前“已完成”的表达不代表所有登录方式均已完成。微信自动拉起和回跳仍未实现，本次调查没有修改生产代码或生成新的正式交付包。

## 当前代码和官方网页

- 项目沿用 `OfficialQrEntry.kt` 的网易云官网登录组件，当前没有微信 OpenSDK、`WXEntryActivity` 或微信专用会话/返回校验。QQ matcher 和 HTTPS 返回仅适用于 QQ，不跨用于微信。
- 2026-10-01 历史设备记录显示微信按钮进入 `open.weixin.qq.com/connect/qrconnect`；这是历史实测，不能作为本轮的新手机端验证。
- 2026-10-11 通过只读公开请求取得网易云首页和其公开登录配置 `/api/middle/clientcfg/config/list?moduleName=user`，配置返回 `https://st.music.163.com/g/ct-web-login/ctWebLogin.main.0.3.7.1cebd5b7.js`。
- 当前官网登录组件的微信按钮调用 `p(event, 10, LoginMethod.Wechat)`，通过网页授权构造器打开 `/api/sns/authorize`，`clientType` 为 `web2`。该公开组件未出现 `weixin://` 或移动 OpenSDK 返回入口。这是公开源码检查，没有伪造或发起新的授权请求，不证明服务端永远不会提供其他入口。

## 官方文档核对

- [网站应用微信登录指南](https://developers.weixin.qq.com/doc/oplatform/Website_App/WeChat_Login/Wechat_Login.html)：网页 `qrconnect` 是网站授权；文档说明其快速登录适用于 Windows/Mac 的已登录微信客户端。不能据此假定 Android 网页可直接调用该快捷登录。
- [移动应用微信登录指南](https://developers.weixin.qq.com/doc/oplatform/Mobile_App/WeChat_Login/Development_Guide.html)：移动原生授权通过已审核移动应用的 OpenSDK 请求，授权后返回开发者应用；它与网站二维码流程不同。
- [Android 接入指南](https://developers.weixin.qq.com/doc/oplatform/Mobile_App/Access_Guide/Android.html)：登记并审核移动应用，接入 SDK 和 `WXEntryActivity`；文档涉及签名验证失败的返回及 Android 回跳要求。

据此，直接给云声注册自己的微信登录或增加一个启动微信的按钮，并不能证明能够得到网易云账户的有效登录状态。需要继续找到网易云支持的真实移动授权入口、会话关联与返回合同；没有这些证据时不拼造微信 scheme，不把微信授权票据当网易云登录凭据。

## 本次实际限制和结果

- 手机在线且安装微信。独立 0.2.42 登录实验副本安装成功，但启动被 `com.vivo.familycare.local` 的“设备停用时间”拦截；没有调整该限制，没有进行本轮新的手机微信授权。正式版登录、歌单、缓存未清除。
- 自动审批拒绝了启动独立 Chrome headless 浏览器进行网页检查，工具仅给出 `blocked by policy`。没有改用其他启动方式绕过拒绝；后续核对使用只读公开文档和网易云公开脚本。
- Scout 独立只读调查完成；未改生产逻辑，未重跑既有功能测试、未发布 GitHub。正式交付 APK 仍为 0.2.42，原哈希保持不变。
- 本机公开源码/文档样本留在 `build/0242-work/wechat-public-docs`；独立副本构建日志为 `wechat-probe-build.log`。本轮不能声称微信已实现免截图授权或自动回跳。

## 用户授予后续权限后的手机续查

用户明确要求继续并授予权限，沿用此前“剩下的直接做”的测试委托。本次独立登录副本可正常启动；没有更改设备停用或家庭控制设置。独立 Chrome 的启动再次被自动审批拒绝，理由仍仅为 `blocked by policy`；没有换用其他启动方式规避，动态检查在已授权的手机副本内完成。

### 官网实际生成的微信合同

1. 在独立副本中点击官网协议及官网“微信登录”，进入精确的 `https://open.weixin.qq.com/connect/qrconnect`。
2. 作用域为 `snsapi_login`，返回地址为 `https://music.163.com/back/weichat`；只报告这些非秘密合同信息，不公开 AppID、state、二维码 UUID、票据、Cookie 或完整授权链接。
3. 页面有可见的二维码，所有快速登录控件均隐藏，没有可见的移动原生链接。内联脚本的快速登录连接 `127.0.0.1` 的本地端口组，收到成功响应后才显示按钮；该条件与已取得的微信官方网站应用指南中 Windows/Mac 快速登录描述相符。不能把这些隐藏控件当成 Android 原生接口。
4. CDP 可即时切换 navigator UA，但重新加载时应用会恢复既有页面 UA。因此本次没有证实完整的 Android UA 页面流程，不能据此宣称所有移动网页入口都已穷尽。

### “保存二维码并打开扫一扫”方案被真实结果否定

为确认是否能省去手动截图，测试导出了当前官网可见的原始二维码 PNG（470 × 470，58,021 字节），保存到测试相册。微信当前版本为 8.0.78。设备动态快捷方式提供 `com.tencent.mm.ui.ShortCutDispatchAction` 和 `launch_type_scan_qrcode`，实际可打开微信扫一扫；双开选择由手机系统处理，没有更改应用的包名、签名或登录身份。

在相册中选择二维码前，使用现有 ZXing 库解码比对，确认所选图片与官网当前图片属于同一张二维码；未公开解码内容。扫码后微信进入 `MMWebViewUI`，显示扫描方式限制：该二维码只允许通过摄像头识别，禁止长按图片和扫一扫的相册识别。本次没有出现可同意的微信登录授权页，也没有生成有效的网易云微信登录会话。此前仅根据进入微信 WebView 而说“到了授权页”不够准确，以这个实际结果为准。

因此未交付“保存二维码并打开微信”按钮。该方案的三个临时源码/测试文件已撤销，`LoginScreen`、Manifest 和所有已验证的 QQ 源码均未被本次辅助试验修改。没有伪装摄像头来源、改写微信识别策略、冒用网易云移动 AppID/签名或修改官网回调域名。

### 清理和回归

- 已逐一核对本次测试二维码和四张临时手机截图的 MediaStore ID 与路径，仅删除这些自己创建的条目；精确名称复查返回 `No result found`。未清除应用数据、歌单或音频缓存。私有本机诊断不纳入公开上传范围。
- 撤销临时功能后重新执行 `:app:testFullDebugUnitTest --rerun`：492 项，0 failures/errors/skipped，BUILD SUCCESSFUL。日志为 `build/0242-work/wechat-investigation-regression.log`。
- 正式版检查时显示登录页，随后按已委托的 QQ 官方头像/昵称授权流程重新登录，自动回到正式云声四个底栏首页。结束进程再启动，仍是已登录首页。本次没有清除稳定版账号存储或其他应用数据，也不能把开始时的登录页表述成全程登录未变化。
- 正式交付仍为 0.2.42；APK SHA-256 复查保持 `DE26800906F44C2B25B5788CB5CFFC8C6557B9A32B5D7774150C62A28AA8BBD1`。没有构建新的正式包、没有发布 GitHub。
- 本机临时二维码 PNG 及包含相册内容的两张诊断截图已删除，手机测试用 CDP 转发已解除；扫码限制截图仅用于本机证据。未整体上传私有诊断。
- Reviewer 独立只读复核未发现结论或交付范围阻断：确认未遗留微信试验接入，492 项回归无失败，结论没有泛化为所有微信流程永久不可行。工作区无 `.git`，故无法以 Git diff 独立证明撤销；正式 APK 在 `D:\EDGE`，上面的哈希来自主代理直接复查，非 Reviewer 的工作树附件检查。

权限已足够执行这次测试；剩余约束来自网站授权合同及微信对当前二维码的识别方式限制。当前证据不支持交付微信单手机原生自动授权回跳。实现这类能力还需要网易云提供本项目可使用的移动授权入口和有效的会话返回合同，不能仅靠新增 Android scheme 或自己的微信 SDK 注册完成。
