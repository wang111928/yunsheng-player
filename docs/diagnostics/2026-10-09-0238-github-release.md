# 云声 0.2.38 GitHub 发布回执

用户于2026-10-09反馈“测试通过，同步到github”，明确授权发布已测试的0.2.38源码、安装包和说明，按新版本更新并保留历史。

## 发布结果

- 仓库：<https://github.com/wang111928/yunsheng-player>
- Release：<https://github.com/wang111928/yunsheng-player/releases/tag/v0.2.38>
- 正式版、非草稿、非预发布；已通过最新Release端点核对为Latest。
- 发布时间：2026-10-09 16:15:33（Asia/Shanghai）。
- 提交：`f6da52fec678a94ac686b1601dd20a0a46f419d6`，父提交 `ef174e5fab4cd9130c02ec55f8fca30329bcb693`。
- 标签`v0.2.38`已指向同一提交；历史v0.2.29和v0.2.28 Release保留。
- Git克隆连接失败，改用Git Data API创建tree、commit，并以force=false推进main，未初始化或改动开发工作区Git状态。

## 附件与源码核对

- APK：`Yunsheng-full-v0.2.38-vc238-arm64-v8a.apk`
- 字节数：19,632,999（19.63 MB / 18.72 MiB）。
- 本地SHA-256与GitHub资产digest完全一致：`740a718219ed689cad41fe0216044a823fdd2e1f4763c0a78a8f11e6008a233d`。
- 另上传`SHA256SUMS.txt`；只发布Full arm64。
- 本地apksigner再次验证通过，证书SHA-256 `0d1b850df1132211e8b9720fb1415dbcbc2647eb1eb25c1dca8666f7e5d949ca`，沿用现有分发签名。
- 62个变更已提交；318个最终公开文件与本地发布清单及原有保留文件逐一核对Git blob SHA，全部一致。保留既有zxing jar和旧版本说明。
- 更新README、ARCHITECTURE和`docs/releases/v0.2.38.md`；沿用公开仓库Yunsheng项目名称及参数化资源脚本。
- 个人截图OCR样本及对应专用测试、本机配置、浏览器资料、内部诊断与构建日志未上传。Scout完成只读排除检查；本轮发布Reviewer因用量限制未完成，最终发布清单由根代理核对。功能代码此前已完成独立复审。

## 验证边界

用户实机反馈与此前工程595项回归记录写入版本说明，并明确公开源码排除了私有样本测试，不将595作为公开仓库测试数。没有因发布重新编译或修改实测APK。

更新元数据已核对：tag v0.2.38、正式Release、约定APK文件名、vc238、固定仓库HTTPS下载路径、精确大小与digest均符合更新器策略。当前0.2.38应判定已是最新版；后续更高版本的手机在线下载、安装来源授权及覆盖更新全过程仍需单独验证。本次未执行手机更新。

本地操作证据：`build/publish-0238/`中的created-commit、published-tree、source-verification、published-release、latest-verified等JSON文件。
