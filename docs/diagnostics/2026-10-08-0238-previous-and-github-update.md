# 云声 0.2.38：上一首与 GitHub 更新

## 需求与根因

用户确认此前问题已修复，本轮要求：播放一会后点击“上一首”应直接切换到上一首，不重播当前曲；设置增加直接从 GitHub 获取最新版的更新按钮。

Scout 追踪发现：`PlayerStateMachine.previousIndex()` 在非随机模式且播放位置大于 3000ms 时返回当前索引；`playIndex()` 随后将该曲位置清零。播放页控制器、MediaSession、媒体键及通知上一首命令最终都使用此状态机。旧测试明确固定了“超过 3 秒重播当前”的行为。

Engineer 删除该位置判断，保留原有首曲回绕与随机顺序；空队列或无有效当前项返回不可导航。更新状态机与 `QueueSessionNavigator` 回归测试，先观察到两条行为断言失败，再实现后通过 shared 全量及 Navigator 定向测试。Navigator 测试验证切前一曲、位置归零、LOADING 和 selectionGeneration 增加。独立 Reviewer 对该部分未发现阻断问题。该测试不替代真实媒体会话和音源切换实测。

## 更新源验证

根代理只读验证公开项目为 `wang111928/yunsheng-player`。2026-10-08 查询最新正式 Release 为 `v0.2.29`，比本地本轮 `0.2.38` / `238` 更旧，因此应用应提示本机较新，不下载或安装降级包。本轮不发布 GitHub Release。

线上已发布资产：

- `Yunsheng-full-v0.2.29-vc229-arm64-v8a.apk`
- 23,903,061 字节
- SHA-256 `fac75a7e2eebdcb0fba40cb671d1ee1ebe5bb4cde6cdd02cccca82178d53a971`

认证的 GitHub CLI 只读 API 查询成功；根代理进一步使用无 Authorization 的公开 GET，当前共享出口受到 API 403 rate limit 限制。公开 `https://github.com/wang111928/yunsheng-player/releases/latest` 正常跳转到该仓库 `/releases/tag/v0.2.29`，`/releases/expanded_assets/v0.2.29` 返回 200，包含安装包链接及 SHA-256。HTML 只提供 22.8 MB 的近似大小，不能作为精确字节数校验来源。

因此更新器优先公开 GitHub Releases API，必要时回退同仓库正式 Release 页面。实现不引入 GitHub token，不使用音乐登录 Cookie，也不引入第三方下载镜像。更新下载安装需要使用当前包名、递增版号及同一签名，交给 Android 系统确认安装。

参考：[GitHub Releases API](https://docs.github.com/en/rest/releases/releases)、[Android 安装来源许可](https://developer.android.com/reference/android/content/pm/PackageManager#canRequestPackageInstalls())。

根代理也尝试通过 HTTPS 直链下载线上 0.2.29 APK 做额外来源检查，本机网络返回 `curl (56) Recv failure: Connection was reset`，未完成下载，不能声称线上 APK 下载或安装链路已实测成功。公开 Release 页面读取成功只证明元数据读取路径可达。该网络情况要求更新器下载失败时给出中文原因、保留重试和官方发布页入口，不引入未经确认的第三方镜像。

## 最终实现与审查

- 设置 → 软件更新 → 自动更新，按需检查最新版。展示更新说明、下载字节进度和安装入口；无适用 Full arm64 包、网络失败、本机较新分别提示。更新说明可滚动；网页回退按版本码选择最高的兼容附件，不把近似 MB 当作精确字节数。
- 更新使用独立的无 Cookie OkHttp 客户端，不携带音乐账号凭证。只接受固定仓库正式 Release 中约定名称的 HTTPS APK；禁止跨协议重定向。下载后核对完整长度、可用的 SHA-256，以及 Android 解析出的包名、签名和递增版本码。
- 更新文件只通过 `cache/updates/` 的 FileProvider 提供给系统安装器。未授权安装来源时打开系统设置，返回后可继续点安装；失效文件会清除临时安装状态，允许重新下载。未知来源授权与覆盖安装仍由 Android 确认。
- Reviewer 的初次独立审查发现：下载未把协程取消连接到整个 OkHttp 响应体读取，以及设置页重入重置下载状态、允许同文件并发写入。工程师补充完整消费期间的取消绑定、ViewModel Job 防重入、仓库 Mutex 和保留瞬态字段的设置加载。
- 根代理复核又发现取消后的清理和额外 `withContext` 交接存在缺口。最终将下载写入、完整性校验、APK 校验放到同一个可取消响应消费中；每次尝试独立 UUID 文件名，失败在消费线程的 finally 清理，成功结果交接取消由 onDiscard 清理。网络检查同样采用可取消异步消费，不吞取消异常。新增真实临时文件测试验证这些文件生命周期。
- 最后复审尝试因子代理用量限制未完成；上述最终补丁由根代理逐项复核并运行完整测试，不能描述为独立 Reviewer 再审通过。

## 最终验证与交付

JDK 17 执行：

```powershell
$env:JAVA_HOME='D:\tools\jdk17'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat :shared:jvmTest :player-core:testDebugUnitTest :app:testFullDebugUnitTest :app:assembleFullDebug --console=plain
```

结果 `BUILD SUCCESSFUL in 1m 13s`，177 tasks。shared 83、player-core 56、App Full 456，共 **595 项**，0 failures / errors / skipped。证据为 `build/0238-final-verification.log` 和三模块 XML 测试报告。

更新定向测试覆盖正式包筛选、禁止降级、HTML 附件与哈希提取、多个附件选最高版号、长度/哈希完整性、HTTP 消费异常及关闭、取消底层 Call、成功结果交接取消，以及下载临时文件在失败/取消时清理且不误删其他下载。新文件下载 helper 的初始红测是缺少生产符号的编译失败，随后通过；上一首回归另有真实旧行为断言先失败再通过的证据。测试不等同于 Android 实机安装、真实 GitHub 大文件下载或媒体播放验收。

- 交付：`D:\EDGE\Yunsheng-full-v0.2.38-vc238-arm64-v8a.apk`
- 大小：19,632,999 字节（19.63 MB / 18.72 MiB），比 0.2.37 增加 35,338 字节，低于 35 MB。
- SHA-256：`740A718219ED689CAD41FE0216044A823FDD2E1F4763C0A78A8F11E6008A233D`；构建与交付副本一致。
- aapt：应用名“云声”，包名 `com.litemusic.app.full.debug`，vc238 / 0.2.38，minSdk28 / targetSdk36，仅 arm64-v8a。
- apksigner 验证通过，证书 SHA-256 `0d1b850df1132211e8b9720fb1415dbcbc2647eb1eb25c1dca8666f7e5d949ca`，与既有版本相同，可覆盖更新保留应用数据。
- 本轮未构建 Min/x86，未发布 GitHub，也未安装手机或进行真机测试。GitHub 当前正式版比本地旧，完整在线更新下载安装需在后续发布更高版本后验证。

## 用户要求的交付后代码复核

用户要求完成后再验代码。此次 Reviewer 成功完成最终版本的独立只读审查，结论为**未发现阻断交付的实质缺陷**；确认上一首各入口使用同一状态机、完整下载与校验期间的取消清理、结果交接清理、设置重入状态保留、防重复下载、失效 APK 可重新下载，以及受限 FileProvider / 版本与签名检查。该次审查补足了上轮因子代理用量限制未完成的最终复审。

根代理重新执行实际测试任务，而非仅读取旧报告：

```powershell
.\gradlew.bat :shared:jvmTest --rerun :player-core:testDebugUnitTest --rerun :app:testFullDebugUnitTest --rerun --console=plain
```

JDK17，`BUILD SUCCESSFUL in 8s`，124 tasks / 3 executed；shared83、player-core56、app456，共595项，0 failures/errors/skipped。日志 `build/0238-code-audit-tests.log`。交付 APK 再次核对为19,632,999字节，SHA-256仍为 `740A718219ED689CAD41FE0216044A823FDD2E1F4763C0A78A8F11E6008A233D`。此次只补审查记录，没有修改生产代码或重新打包。手机上的真实 GitHub 下载、来源权限与系统安装仍待实测。
