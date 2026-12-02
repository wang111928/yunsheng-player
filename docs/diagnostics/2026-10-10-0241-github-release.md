# 云声 0.2.41 GitHub 同步

用户于 2026-10-10 明确要求“同步github”，授权把现有 0.2.41 安装包、源码和说明按版本发布，并保留历史。

## 发布回执

- 仓库：<https://github.com/wang111928/yunsheng-player>
- 正式 Latest Release：<https://github.com/wang111928/yunsheng-player/releases/tag/v0.2.41>
- Release ID：408896343，非草稿、非预发布；发布时间 2026-10-10 19:19:50（Asia/Shanghai）。
- 提交及 `main` / `v0.2.41` 标签：`fb68575c164d371e3cd720b9175184d3871ba5c2`。
- 父提交：`f62a1c12a1fbbd8c67b96f17d2ed9500aa69273a`，保留用户在 0.2.38 后的 README 编辑；新增提交不重写历史。
- Tree：`d61ecebea9de6c6b96529be14f24653a9fe03de2`。339 个公开文件逐一核对 Git blob SHA，61 个新增／修改，无删除原文件。
- v0.2.38、v0.2.29、v0.2.28 的 Release、旧附件名称／大小／digest 均核对保留。

## 附件

- 原样上传 `D:\EDGE\Yunsheng-full-v0.2.41-vc241-arm64-v8a.apk`，19,811,903 字节（19.81 MB / 18.89 MiB）；没有为发布重新编译。
- GitHub 资产 digest 与本地 SHA256 完全相同：`d6a40a5d3eedc4a351005f418042447cec60c3bad263110fe9a226fc25d7af1e`，状态 uploaded。
- 上传 `SHA256SUMS.txt`，其 GitHub digest 也与本地文件一致；只发布 Full arm64。
- apksigner 新核验通过，证书 SHA256 沿用 `0d1b850df1132211e8b9720fb1415dbcbc2647eb1eb25c1dca8666f7e5d949ca`。

## 源码及说明

源码从现有公开树增量建立，保留 ZXing JAR 及旧版本说明。README、ARCHITECTURE、`docs/releases/v0.2.41.md` 更新到新版本，并整理自 0.2.39 以来尚未发布的功能。Gradle root 名称沿用公开仓库的 Yunsheng，资源工具保留已公开的参数化路径。

排除本机配置、浏览器资料、构建输出、内部诊断、原始个人截图、完整 OCR 输出夹具及直接读取这些夹具的专用测试。通用解析／匹配测试保留公开曲名示例。独立 Reviewer 指出的说明范围过宽已收窄，复审确认关闭；没有把路径排除检查当作所有内容均无个人派生示例的证明。

Scout 完成只读发布范围调查，Reviewer 完成只读清单与公开说明审查；根代理完成源码 SHA、提交父关系、版本／签名、上传资产 digest、标签／main 与 Latest 的核对。此前定时器测试与构建记录见 `2026-10-10-0241-sleep-timer-ui.md`；本轮没有重跑已有通过的应用功能测试，也未进行手机更新安装。

Draft Release 在按标签读取时返回 404，改从已认证的 Release 列表取得草稿 ID 和附件信息；先核对附件，再发布为 Latest。此错误没有影响最终发布。公开端点最终确认 v0.2.41 正式版、vc241 命名、大小与 digest，符合现有更新器筛选条件；手机下载安装流程仍需实机确认。

操作证据位于 `build/publish-0241/`，包括 source-verification、created-commit、created-tag、uploaded-draft-release、latest-verified 和 final-verification。准备脚本为本次发布使用，重复使用前需清理／重新核对暂存文件集；本轮实际暂存 337 个文件与白名单完全一致，没有陈旧文件。
