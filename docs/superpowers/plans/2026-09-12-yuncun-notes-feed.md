# 云村动态笔记流 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将底栏第三项“笔记”实现为网易云风格的动态流，展示关注动态和推荐帖子，而不是个人音乐备忘录占位页。

**Architecture:** 复用现有 Compose、Coil、Material3、`NMApi` 和社交数据模型；新增动态接口响应模型与只负责映射/筛选的纯函数，页面通过 ViewModel 订阅真实接口状态。官方接口无法返回的发布能力不伪造，首阶段聚焦关注/推荐动态展示、歌曲卡片、图片、话题、点赞/评论入口。

**Tech Stack:** Kotlin 2.x, Jetpack Compose, Material3, Coil 3, kotlinx.serialization, Koin, JUnit/Kotlin test, Room 现有基础设施。

**Spec:** 本轮用户澄清：截图中的“笔记”是关注/推荐动态和其他用户帖子；搜索不进入底栏；播放不作为独立底栏页；保留既有歌词拖动和高潮标记改动。

## Global Constraints

- 底栏顺序为 `首页 / 歌单 / 笔记 / 我的`，搜索只从首页入口和独立搜索路由进入。
- 笔记页显示真实网络动态，不用固定示例帖子冒充服务器数据。
- 动态加载失败必须展示可解释错误和重试入口；不能因为接口字段变化导致整个页面崩溃。
- 触控目标不小于 44dp，列表使用稳定 key，适配 arm64-v8a 与 iQOO Neo 8 / OriginOS 6。
- 保留用户已有修改，不执行 reset、checkout 或大范围格式化。

---

### Task 1: 建立动态响应模型与纯映射函数

**Files:**
- Create: `shared/src/commonMain/kotlin/com/litemusic/shared/api/EventModels.kt`
- Modify: `shared/src/commonMain/kotlin/com/litemusic/shared/api/NMApi.kt`
- Create: `shared/src/commonTest/kotlin/com/litemusic/shared/api/EventModelsTest.kt`

**Interfaces:**
- `NMApi.getEvents(lastTime: Long = -1L, limit: Int = 20): AppResult<EventResponse>`。
- `EventPost` 包含 `id`, `userId`, `nickname`, `avatarUrl`, `content`, `tags`, `imageUrls`, `songId`, `songTitle`, `songArtist`, `songCoverUrl`, `createdAt`, `liked`, `likeCount`, `commentCount`。
- `EventMapper.map(event: EventItem): EventPost?` 对缺失或非法的 `json` 返回空值，不抛出解析异常。

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun `maps event json into a post with song and tags`() {
    val post = EventMapper.map(sampleEvent())
    assertEquals("我是你的几分之几？", post?.content)
    assertEquals(listOf("今日份听歌打卡"), post?.tags)
    assertEquals(123L, post?.songId)
}

@Test
fun `malformed event json is ignored without throwing`() {
    assertNull(EventMapper.map(sampleEvent(json = "{")))
}
```

- [ ] **Step 2: Run the focused test and verify it fails**

Run: `rtk powershell -NoProfile -Command "$env:JAVA_HOME='D:\tools\jdk21\jdk-21.0.12.1+1'; $env:GRADLE_USER_HOME='D:\gradle-user-home'; & 'D:\py\netease-music-lite\gradlew.bat' ':shared:jvmTest' '--no-daemon'"`

Expected: FAIL because the event model, mapper, and API method do not exist.

- [ ] **Step 3: Implement the minimal model, mapper, and endpoint**

Add tolerant `@Serializable` response fields with defaults, call the existing authenticated `weapiPost` path for the event timeline, parse the event payload with the shared `Json` configuration, and discard only malformed individual events. Do not add a hard-coded post list.

- [ ] **Step 4: Run the focused test and verify it passes**

Run the same `:shared:jvmTest` command. Expected: PASS.

- [ ] **Step 5: Refactor only after green**

Keep JSON decoding inside `EventMapper`; do not leak raw payload strings into Compose.

### Task 2: Replace the placeholder Notes screen with the dynamic feed

**Files:**
- Create: `app/src/main/kotlin/com/litemusic/app/data/NotesRepository.kt`
- Create: `app/src/main/kotlin/com/litemusic/app/feature/notes/NotesViewModel.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/feature/notes/NotesScreen.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/di/AppModules.kt`
- Create: `app/src/test/kotlin/com/litemusic/app/feature/notes/NotesViewModelTest.kt`

**Interfaces:**
- `NotesRepository.load(tab: NotesTab, lastTime: Long): AppResult<List<EventPost>>`.
- `NotesViewModel.UiState(tab, posts, loading, refreshing, lastTime, more, error)`.
- `NotesViewModel.selectTab`, `refresh`, `loadMore`, `like`, and `openComment`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun `switching from following to recommended replaces the feed`() = runTest {
    val viewModel = NotesViewModel(repositoryReturningFollowingThenRecommended())
    viewModel.selectTab(NotesTab.RECOMMENDED)
    advanceUntilIdle()
    assertEquals(NotesTab.RECOMMENDED, viewModel.state.value.tab)
    assertEquals("推荐帖子", viewModel.state.value.posts.single().content)
}
```

- [ ] **Step 2: Run the focused test and verify it fails**

Run: `rtk powershell -NoProfile -Command "$env:JAVA_HOME='D:\tools\jdk21\jdk-21.0.12.1+1'; $env:GRADLE_USER_HOME='D:\gradle-user-home'; & 'D:\py\netease-music-lite\gradlew.bat' ':app:testFullDebugUnitTest' '--no-daemon'"`

Expected: FAIL because the dynamic-feed ViewModel and state do not exist.

- [ ] **Step 3: Implement repository, ViewModel, and UI**

Render the screenshot-derived structure: translucent watercolor surface, top `关注 / 推荐` tabs, horizontal followed-user avatars when available, post rows with avatar/name/time/follow action, text, hashtag chips, image grid, song card, like/comment/share actions, loading/error/empty states, pull-to-refresh, and stable bottom padding above the floating mini-player. The page must never show a fabricated post when the API returns no data.

- [ ] **Step 4: Run the focused test and compile**

Run `:app:testFullDebugUnitTest` and `:app:compileFullDebugKotlin`. Expected: PASS.

- [ ] **Step 5: Refactor after green**

Extract only the reusable post card and song attachment card; keep feed-specific layout in `NotesScreen.kt`.

### Task 3: Correct bottom navigation and preserve existing search/player behavior

**Files:**
- Modify: `app/src/main/kotlin/com/litemusic/app/ui/BottomTabs.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/ui/NavGraph.kt`
- Create: `app/src/main/kotlin/com/litemusic/app/feature/playlist/PlaylistHubScreen.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/feature/home/HomeScreen.kt`
- Modify: `app/src/test/kotlin/com/litemusic/app/ui/BottomTabsTest.kt`

- [ ] **Step 1: Write the failing navigation contract test**

Assert that `bottomTabSpecs()` returns exactly routes `[Routes.HOME, Routes.PLAYLISTS, Routes.NOTES, Routes.LIBRARY]` with labels `["首页", "歌单", "笔记", "我的"]`, and that no bottom item has label `搜索` or `播放`. The final implementation must expose a distinct playlist/discovery route for the second item and keep `Routes.LIBRARY` for `我的`.

- [ ] **Step 2: Run the focused test and verify it fails**

Run the app unit test task. Expected: FAIL because the current list still contains `Routes.SEARCH` and `Routes.LIBRARY` is the profile page.

- [ ] **Step 3: Implement the route split**

Add `Routes.PLAYLISTS = "playlists"` and a `PlaylistHubScreen` backed by the existing home playlist/toplist repository data, set bottom tabs to `首页 / 歌单 / 笔记 / 我的`, leave the home search capsule as the search entry, and keep `MiniPlayerBar` floating above the bar.

- [ ] **Step 4: Run tests and compile**

Run the focused app tests and `:app:compileFullDebugKotlin`. Expected: PASS.

### Task 4: Full verification on the connected arm64 device

**Files:**
- Modify: `CONTINUATION.md` with actual evidence only.

- [ ] **Step 1: Run relevant tests and assemble**

Run `:lyric-engine:testDebugUnitTest`, `:shared:jvmTest`, `:app:testFullDebugUnitTest`, and `:app:assembleFullDebug` with the project JDK 21 and Gradle home.

- [ ] **Step 2: Install and launch the arm64 APK**

Use serial `10AD7C01B9001FF`, install `app/build/outputs/apk/full/debug/app-full-arm64-v8a-debug.apk`, force-stop/start the app, and check the crash buffer.

- [ ] **Step 3: Inspect UI structure**

Dump the UI tree and verify the four bottom labels, home search entry, notes tabs, post content, and mini-player are present. If installation is blocked by OriginOS confirmation, record that exact limitation rather than claiming success.

- [ ] **Step 4: Record evidence**

Update `CONTINUATION.md` with commands, exit codes, APK path, and remaining Together protocol limitations. Do not claim Together sync/chat is complete until a second account/device or a verified official room transport confirms it.
