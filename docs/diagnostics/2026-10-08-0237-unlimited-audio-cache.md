# 云声 0.2.37：取消音频缓存容量淘汰

用户明确要求音频缓存“不淘汰，无上限”。本轮只调整音频缓存保留策略与升级迁移，保留 0.2.36 的底部小播放条修订。

## 修改

- `StreamAudioCache` 将 `LeastRecentlyUsedCacheEvictor` 替换为现有 Media3 依赖提供的 `NoOpCacheEvictor`，删除 128 MiB 常量，不增加依赖。
- 音频缓存从 `cacheDir/stream-audio-v1` 迁至 `noBackupFilesDir/stream-audio-v1`。它不再被当作普通临时缓存；应用不按容量或使用时间淘汰音频。实际可用容量仍受手机剩余存储限制；卸载或清除应用数据会移除音频，`noBackupFilesDir` 不随系统备份恢复。
- `StreamCacheStorage.resolveDirectory` 在进程第一次创建 `SimpleCache` 前选择目录：有持久目录时直接使用且不覆盖；只有旧目录时尝试整目录重命名，保留音频分片、`.uid` 和索引文件；迁移失败则继续使用旧目录，保留文件并在下一次进程启动时重试。回退使用旧 `cacheDir` 期间仍可能受系统临时缓存回收影响。
- `StandaloneDatabaseProvider` 保持原实例创建方式和应用数据库路径；本机 Media3 1.6.1 字节码检查确认目录中的 UID 与缓存索引关联，span 路径以传入目录构建。此静态证据不替代 Android 数据库重载实测。
- 保留 `StreamAudioCacheStore` 进程单例，避免两个 `SimpleCache` 争抢目录锁；播放读取与后台补齐写入仍分离，仅补齐当前已播放曲目。写失败继续由既有 catch 处理，不改成自动批量下载队列。
- 设置中的“清理内容缓存”仍仅调用 `ContentCache.clear()`，清理封面、歌词所在的 `cacheDir/nml-cache`，不删除旧或新路径的音频缓存。已移除“最多 128 MB”和“永久保留”的旧说明。
- 版本 `0.2.37` / `237`，应用身份不变；README 补充缓存保留与删除边界。

## 验证

新增 `StreamCacheStorageTest` 使用真实临时目录，覆盖无旧目录、成功迁移保留 span/UID/index、已有目标不覆盖，以及父目录不可创建时保留旧目录。Engineer 先运行新增测试，因组件未实现出现编译失败；实现后定向和 player-core 全量测试通过。该红绿过程不声称是实际 SimpleCache 仪器测试。

Root 使用 JDK 17 执行：

```powershell
.\gradlew.bat :player-core:testDebugUnitTest :app:testFullDebugUnitTest :app:assembleFullDebug --console=plain
```

首次集成执行成功：player-core 56 项、app Full 437 项，共 493 项，0 failures、0 errors、0 skipped。独立 Reviewer 未发现逻辑阻断问题；其指出的两项低优先级旧注释/永久性承诺均已修订。最终文案重新执行同一验证命令，`BUILD SUCCESSFUL in 1m 2s`，测试 XML 仍为 493 项，0 failures、0 errors、0 skipped。仅构建 Full arm64-v8a，未构建 Min 或 x86。

本轮没有真机安装或实测。迁移后的真实 Android SimpleCache/数据库重载、累计超过 128 MiB 后的实际离线播放，以及磁盘耗尽场景未做设备验证；不把单元测试、字节码检查或编译成功描述成实机通过。

## 安装包

- 交付：`D:\EDGE\Yunsheng-full-v0.2.37-vc237-arm64-v8a.apk`。
- 大小：19,597,661 字节，19.60 MB / 18.69 MiB，低于用户要求的 35 MB。
- SHA-256：`80006B1D827AC0ED77FD1BE01091137F7C69B16BAAC28D55A6CD6EF4771A61EE`，交付副本与 Gradle 输出一致。
- `aapt dump badging`：应用名云声，包名 `com.litemusic.app.full.debug`，versionCode 237 / versionName 0.2.37，minSdk 28 / targetSdk 36，仅 arm64-v8a。
- `apksigner verify --print-certs` 成功，证书 SHA-256 `0d1b850df1132211e8b9720fb1415dbcbc2647eb1eb25c1dca8666f7e5d949ca` 与 0.2.36 相同，包身份符合保留数据覆盖更新条件。
- 未发布 GitHub。
