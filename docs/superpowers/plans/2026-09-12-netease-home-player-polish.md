# 网易云首页与播放器交互优化 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成首页搜索入口、`首页/搜索/笔记/我的` 底栏、搜索/评论视觉交互和歌词拖动定位/副歌标记，并保持 iQOO Neo 8 / OriginOS 6 / arm64-v8a 的性能约束。

**Architecture:** 复用现有 Compose + Material3 + design-system，不引入重量级依赖。把视觉 token 与通用交互组件收敛到 design-system，把歌词段识别放在 lyric-engine，把导航和页面接线留在 app；歌词 UI 只负责手势状态与回调，实际定位仍通过现有 `PlayerViewModel.seekTo`。

**Tech Stack:** Kotlin 2.x, Jetpack Compose, Material3, KMP lyric-engine, Coil 3, JUnit/Kotlin test, Gradle.

**Spec:** `docs/superpowers/specs/2026-09-12-netease-home-player-polish.md`

## Global Constraints

- 底栏固定为 `首页 / 搜索 / 笔记 / 我的`，播放只保留悬浮迷你播放器。
- 首页保留搜索入口，搜索 Tab 仍进入同一搜索页。
- 不新增重量级依赖；使用现有 Compose、Material3、Coil 和 `glassBlur`。
- 保持 arm64-v8a release 配置，不引入持续高频轮询或无限动画。
- 触控区域不小于 44dp，高频列表使用稳定 key。
- 没有服务端高潮元数据时，只显示本地“副歌识别”结果。

---

### Task 1: 建立副歌识别领域模型与测试

**Files:**
- Modify: `lyric-engine/src/main/kotlin/com/litemusic/lyric/LyricModels.kt`
- Modify: `lyric-engine/src/main/kotlin/com/litemusic/lyric/LyricEngine.kt`
- Test: `lyric-engine/src/test/kotlin/com/litemusic/lyric/LyricEngineTest.kt`

**Interfaces:**
- Produces `LyricSection(startLine: Int, endLine: Int, startTimeMs: Long, endTimeMs: Long, label: String = "副歌", source: LyricSectionSource = HEURISTIC)` and `LyricEngine.detectSections(lines: List<LyricLine>): List<LyricSection>`.
- `detectSections` 必须是纯函数：空列表返回空列表；重复段不足 2 行不标记；相同文本的相邻重复段生成一个连续 section。

- [ ] **Step 1: Write the failing tests**

```kotlin
class LyricEngineTest {
    private val engine = LyricEngine()

    @Test
    fun `detectSections marks repeated lyric block as chorus`() {
        val lines = listOf(
            LyricLine(0, "第一句"), LyricLine(2_000, "第二句"),
            LyricLine(8_000, "第一句"), LyricLine(10_000, "第二句"),
        )

        assertEquals(
            listOf(LyricSection(2, 3, 8_000, 10_000)),
            engine.detectSections(lines),
        )
    }

    @Test
    fun `detectSections ignores short or empty lyrics`() {
        assertTrue(engine.detectSections(emptyList()).isEmpty())
        assertTrue(engine.detectSections(listOf(LyricLine(0, "同一句"))).isEmpty())
    }
}
```

- [ ] **Step 2: Run the focused test and verify it fails**

Run: `rtk powershell -NoProfile -Command "$env:JAVA_HOME='D:\tools\jdk21\jdk-21.0.12.1+1'; $env:GRADLE_USER_HOME='D:\gradle-user-home'; & '.\gradlew.bat' ':lyric-engine:testDebugUnitTest' '--no-daemon'"`

Expected: FAIL because `LyricSection` and `detectSections` do not exist.

- [ ] **Step 3: Implement the minimal pure model and recognizer**

Add the immutable section types and compare normalized nonblank line texts in adjacent blocks. Keep only repeated blocks of at least two lines, calculate end time from the final matched line, and sort/merge overlapping results.

- [ ] **Step 4: Run the focused test and verify it passes**

Run the same focused Gradle test. Expected: PASS with no compilation warnings caused by this task.

- [ ] **Step 5: Refactor only after green**

Keep the recognizer allocation-light and make normalization private; do not add audio analysis or network fields.

### Task 2: Add the third “笔记” tab and floating navigation styling

**Files:**
- Create: `app/src/main/kotlin/com/litemusic/app/feature/notes/NotesScreen.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/ui/NavGraph.kt`
- Modify: `design-system/src/main/kotlin/com/litemusic/design/theme/Tokens.kt`
- Modify: `design-system/src/main/kotlin/com/litemusic/design/components/MediaCards.kt`

**Interfaces:**
- `Routes.NOTES` is a stable route with `NotesScreen(navController)`.
- `MainNavHost` exposes exactly four tabs in order `HOME`, `SEARCH`, `NOTES`, `LIBRARY`.
- `MiniPlayerBar` remains rendered above the bar whenever a current song exists and is never represented as a tab.

- [ ] **Step 1: Write a navigation contract test or compile-time fixture**

Add a small pure helper (for example `bottomTabRoutes()`) in the UI navigation file and a JVM-testable assertion in the nearest existing test source that its labels/routes are exactly `首页/搜索/笔记/我的` and exclude `播放`.

- [ ] **Step 2: Run the focused test and verify it fails**

Run the nearest module test task with the new test filter. Expected: FAIL because the current tab list still contains `播放` and has no `NOTES` route.

- [ ] **Step 3: Implement the route, screen, and floating bar**

Create a lightweight notes empty state with a watercolor/blue glass card, “音乐笔记” title, explanatory copy, and an optional action returning to home. Replace `NavigationBar` visuals with a rounded floating container, selected pill, press feedback, and safe bottom insets while retaining existing navigation state restoration.

- [ ] **Step 4: Run the focused test and compile the app**

Run the focused test, then `rtk powershell -NoProfile -Command "& '.\gradlew.bat' ':app:compileFullDebugKotlin' '--no-daemon'"`. Expected: PASS and successful compilation.

- [ ] **Step 5: Refactor visual constants into design-system tokens**

Keep colors, radii, and navigation heights in `NmlDim`/`NmlColorScheme`; do not place repeated raw colors in `NavGraph.kt`.

### Task 3: Restyle home/search/comments with tactile feedback

**Files:**
- Modify: `design-system/src/main/kotlin/com/litemusic/design/components/MediaCards.kt`
- Modify: `design-system/src/main/kotlin/com/litemusic/design/components/MiniPlayerBar.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/feature/search/SearchScreen.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/feature/comment/CommentSheetContent.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/feature/home/HomeScreen.kt`

**Interfaces:**
- `SearchEntryBar`, search input, hot keyword chips, history rows, comment rows, and action cells expose visible pressed/focused states without changing repository APIs.
- All click targets remain at least 44dp and use existing `rememberHaptic` where already available.

- [ ] **Step 1: Add UI behavior tests for pure styling helpers**

Test any new pure helpers (for example selected-tab label mapping or chip layout data) rather than screenshot-testing large composables. Add a regression assertion that blank search state exposes hot terms/history and nonblank state preserves the four search categories.

- [ ] **Step 2: Run the focused test and verify it fails**

Run the app module test/compile target. Expected: FAIL only for the new helper/contract before implementation.

- [ ] **Step 3: Implement the visual changes**

Use filled rounded containers instead of default `OutlinedTextField` borders, add focus glow/clear affordance, capsule hot-search chips, card-backed history, rounded tab indicator, glass comment sheet with drag handle, and a filled comment composer with disabled/submitting state. Add `MutableInteractionSource`/indication or existing tactile component patterns for pressed scale/alpha, avoiding infinite animation.

- [ ] **Step 4: Build and inspect UI structure**

Run `rtk powershell -NoProfile -Command "& '.\gradlew.bat' ':app:compileFullDebugKotlin' '--no-daemon'"`, install the existing arm64 debug APK if available, and use the existing ADB/UI dump command from `CONTINUATION.md` to confirm four tabs, search, notes, and mini-player nodes exist.

- [ ] **Step 5: Refactor duplicated surfaces**

Extract only genuinely shared glass/capsule modifiers into design-system; leave feature-specific layout in the feature files.

### Task 4: Add draggable lyric seeking and chorus markers

**Files:**
- Modify: `app/src/main/kotlin/com/litemusic/app/feature/player/PlayerScreen.kt`
- Modify: `app/src/main/kotlin/com/litemusic/app/feature/player/PlayerViewModel.kt`
- Modify: `lyric-engine/src/main/kotlin/com/litemusic/lyric/LyricModels.kt`

**Interfaces:**
- `PlayerScreen` computes sections once per lyric document and passes them to `LyricsPanel`.
- `LyricsPanel` calls `onSeekToLine(index)` only after the user completes a drag/scroll gesture, using the selected line’s `timeMs`.
- Auto-scroll is disabled while the user is interacting and resumes after release; existing tap-to-return-to-vinyl remains available.

- [ ] **Step 1: Add failing tests for line-to-seek behavior**

Add a pure helper test showing that a valid line maps to its exact timestamp, an invalid index does not seek, and a detected section preserves its “副歌” label.

- [ ] **Step 2: Run the focused tests and verify failure**

Run lyric-engine tests and the app compile/test target. Expected: FAIL because the seek helper/section plumbing is absent.

- [ ] **Step 3: Implement manual lyric drag state**

Use `LazyListState.isScrollInProgress`, `snapshotFlow`/derived state only where needed, and a short-lived `manualSeeking` flag. Keep the current line auto-centering effect gated by `!manualSeeking`; on release use the line closest to the visual center and call `viewModel.seekTo(line.timeMs)`. Render target time, “松手定位”, and chorus markers without rebuilding `LyricDoc` each frame.

- [ ] **Step 4: Run tests and compile**

Run lyric-engine focused tests and `:app:compileFullDebugKotlin`. Expected: PASS.

- [ ] **Step 5: Verify the device interaction**

Install `app/build/outputs/apk/full/debug/app-full-arm64-v8a-debug.apk` on serial `10AD7C01B9001FF`, launch the app, inspect UI/logcat, and manually verify progress drag, lyric drag, chorus label visibility, and no crash when lyrics are empty.

### Task 5: Full verification and handoff

**Files:**
- Modify: `CONTINUATION.md` with the actual completed verification and any remaining limitation.

- [ ] **Step 1: Run all relevant tests**

Run `rtk powershell -NoProfile -Command "$env:JAVA_HOME='D:\tools\jdk21\jdk-21.0.12.1+1'; $env:GRADLE_USER_HOME='D:\gradle-user-home'; & '.\gradlew.bat' ':lyric-engine:testDebugUnitTest' ':shared:jvmTest' ':app:testFullDebugUnitTest' ':app:assembleFullDebug' '--no-daemon'"` with the project’s JDK 21/Gradle home setup.

- [ ] **Step 2: Verify APK ABI and UI**

Run `rtk powershell -NoProfile -Command "& '.\gradlew.bat' ':app:assembleFullDebug' '--no-daemon'"`, confirm the arm64-v8a APK exists, install it on the Neo 8, and run the ADB crash/UI checks.

- [ ] **Step 3: Review the exact diff/status**

Because the source directory has no `.git` metadata, list only the planned files and compare their timestamps/content; do not claim a git diff exists. Preserve all unrelated existing work.

- [ ] **Step 4: Record evidence**

Update `CONTINUATION.md` with exact commands, exit codes, test counts, APK path, and any device limitation. Do not claim 144fps unless a fresh frame-time measurement was run.
