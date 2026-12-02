# 云声 0.2.42 GitHub 同步

用户要求“把qq这个包同步git”，随后要求继续；授权按既有版本发布正式安装包、对应源码及说明，保留历史版本。此次发布没有重编译、安装或重新执行手机授权。

## 发布回执

- 仓库：<https://github.com/wang111928/yunsheng-player>。
- Latest 正式版：<https://github.com/wang111928/yunsheng-player/releases/tag/v0.2.42>，Release ID 409224250，非草稿、非预发布。
- 发布时间：2026-10-11 05:45:28（Asia/Shanghai）；GitHub UTC 为 2026-10-10T21:45:28Z。
- main 和 v0.2.42 标签均指向提交 `214ef1d1c29991b98d5eaa9f37c2b01cf2b4f8bf`。
- 父提交 `fb68575c164d371e3cd720b9175184d3871ba5c2`；Tree `edec946ed6d5168b83b994c433e2f88ef1af395f`。采用非 force 快进，不重写历史。
- 340 个公开文件逐一匹配 Git blob SHA，16 个新增／修改；仅新增 v0.2.42 版本说明，无删除。旧 v0.2.41、v0.2.38、v0.2.29、v0.2.28 的 Release 及旧附件 ID、名称、字节数、digest、状态均核对保留，旧标签仍可读取。

## 附件与源码

- 原样上传 `D:\EDGE\Yunsheng-full-v0.2.42-vc242-arm64-v8a.apk`，19,813,295 字节（19.81 MB / 18.90 MiB）。没有上传构建目录中的 authprobe APK。
- GitHub APK digest 为 `sha256:de26800906f44c2b25b5788cb5cffc8c6557b9a32b5d7774150c62a28aa8bbd1`，与本地 SHA-256 完全相同。SHA256SUMS.txt 资产 digest 和大小也匹配本地文件。
- apksigner 新核验通过；签名证书 SHA256 沿用 `0d1b850df1132211e8b9720fb1415dbcbc2647eb1eb25c1dca8666f7e5d949ca`。包名 `com.litemusic.app.full.debug`、versionCode 242、versionName 0.2.42、标签“云声”、仅 arm64-v8a、Android 9 及以上；ZIP CRC 通过。
- README、ARCHITECTURE 和版本说明同步 QQ 修复与 Android 打开链接条件，不宣称其他提供商均能原生自动回跳。公开源码不包含已撤销的微信辅助文件。
- 继续采用公开白名单，排除本机配置、内部诊断、CONTINUATION、构建输出、原始个人截图、完整 OCR 夹具及直接读取这些夹具的专用测试。历史公开参数化资源脚本保持不变；旧远端专属版本文档按固定 blob SHA 读取并保留。

## 本轮验证与协作

Scout 因子代理使用额度失败，主代理完成差异调查与公开范围核对；Engineer 仅整理三份公开文档；Reviewer 完成独立只读发布审查，未发现阻断项。主代理修正文档中账号验证措辞为原 Cookie 会话调用官方账号接口，并再次核对清单。

三项 Node 登录桥接合约本轮重新执行均通过。现有完整 App Full 测试 XML 重新汇总为 492 项、0 failures/errors/skipped；本轮没有重跑 Gradle或重新构建。既有构建、授权回首页、取消重试和冷启动保持登录实机记录见登录修复诊断文档。

先上传草稿附件，核对所有源码和资产后再发布 Latest；最终再次核对 main、版本标签、提交父关系、全部 340 个 blob SHA、正式 Release、最新状态、两个新附件 digest 与旧附件保留情况。证据在 `build/publish-0242/`，包括 preflight、created-commit、created-tag、draft-verification、published-release、latest-verified、final-verification。没有向公开仓库上传本文件或其他私有诊断。

额外公开访问核对：未经认证的 GitHub API 因本机共享出口达到限额而拒绝请求，并非 Release 状态异常；没有反复重试。改读公开 /releases/latest 页面，HTTP 200 且最终地址正确重定向到 /releases/tag/v0.2.42。已认证 API 的完整发布核验全部通过；公开网页存于 private build/publish-0242/public-latest.html。
