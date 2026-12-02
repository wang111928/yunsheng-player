# 网易云 Lite 社交与播放器交互 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成关注/推荐差异化笔记、动态详情互动展示、私信回显、一起听视觉整理、高潮歌词定位和歌曲三点菜单。

**Architecture:** 保留现有 ViewModel/Repository/API 分层。笔记只在展示层区分单列与双列，并通过详情组件复用 `EventPost`；私信采用 ViewModel 内的乐观消息合并；播放器将歌词定位状态和歌曲动作面板作为独立的可组合 UI，继续调用现有播放控制器和评论控制器。

**Tech Stack:** Kotlin, Jetpack Compose Material 3, Coil 3, Kotlin Coroutines/StateFlow, kotlinx.serialization, JUnit。

**Spec:** `D:/py/netease-music-lite/docs/superpowers/specs/2026-09-13-social-player-design.md`

## Global Constraints

- `关注` 使用 `/api/v4/event/get`，`推荐` 使用 `/api/v2/event/get`。
- 关注布局为单列，推荐布局为双列混排；不能用同一个单列卡片渲染两个 tab。
- 歌词可见标签统一为“高潮”，不使用“副歌”。
- 私信发送先显示自己的消息，再与历史接口按稳定键去重。
- 不伪造未验证的一起听实时播放/聊天同步。
- 不回滚上一轮已有主题、底部队列、图标和接口改动，不添加无关依赖或新的 ABI。
- 构建使用 `JAVA_HOME=D:\tools\jdk17`，目标设备为 `10AD7C01B9001FF`。

---

### Task 1: 笔记关注/推荐版式与动态详情

**Files:**
- Modify: `D:/py/netease-music-lite/app/src/main/kotlin/com/litemusic/app/feature/notes/NotesScreen.kt`
- Modify: `D:/py/netease-music-lite/shared/src/commonMain/kotlin/com/litemusic/shared/api/EventModels.kt` only when detail fields are missing
- Test: `D:/py/netease-music-lite/app/src/test/kotlin/com/litemusic/app/feature/notes/NotesFeedStateTest.kt`

**Interfaces:**
- Consumes: `NotesViewModel.state`, `NotesTab`, `EventPost`, `CommentSheetController`, `Routes.user`.
- Produces: a single-column following renderer, a two-column recommended renderer, and a clickable `EventPostDetail` UI that receives one `EventPost` and callbacks for profile, message, comments and follow.

- [ ] **Step 1: Write failing presentation tests.** Add assertions that `NotesTab.FOLLOWING` selects `NotesLayout.SINGLE_COLUMN`, `NotesTab.RECOMMENDED` selects `NotesLayout.TWO_COLUMN`, and `mergeEventPosts` preserves unique IDs and the latest optimistic like/follow state.
- [ ] **Step 2: Run the focused app test and verify it fails.** Run `Set-Item Env:JAVA_HOME 'D:\tools\jdk17'; .\gradlew.bat --no-daemon --no-parallel :app:testFullDebugUnitTest --tests '*NotesFeedStateTest'`; expected failure is the missing layout helper or missing expected state behavior.
- [ ] **Step 3: Implement the layout split.** Keep the existing header and refresh state, render following posts through a `LazyColumn`, and render recommended posts through a `LazyColumn` of paired `Row`s with equal-width compact cards. Do not reverse the tab enum or endpoint mapping. Following cards show author/avatar/content/interactive counts without an incorrect follow CTA; recommended cards may show a follow CTA only for authors not already followed.
- [ ] **Step 4: Implement detail opening and content.** Make the whole card clickable, open a rounded detail surface, show all original `imageUrls`, song metadata, author profile action, like/comment/share counts and existing comment callback. Add a visible comments/likes row even when `songId` is null; the comment action must report unavailable instead of silently doing nothing when no verified thread ID exists.
- [ ] **Step 5: Run focused tests and inspect the diff.** Re-run the test above and use `rg -n 'NotesTab|NotesLayout|EventPostDetail'` to confirm both tab paths and callbacks are present.

### Task 2: 播放器高潮定位与歌曲操作面板

**Files:**
- Modify: `D:/py/netease-music-lite/lyric-engine/src/main/kotlin/com/litemusic/lyric/LyricModels.kt`
- Modify: `D:/py/netease-music-lite/lyric-engine/src/main/kotlin/com/litemusic/lyric/LyricEngine.kt`
- Modify: `D:/py/netease-music-lite/app/src/main/kotlin/com/litemusic/app/feature/player/PlayerScreen.kt`
- Create: `D:/py/netease-music-lite/app/src/main/kotlin/com/litemusic/app/feature/player/SongActionSheet.kt`
- Modify: `D:/py/netease-music-lite/design-system/src/main/kotlin/com/litemusic/design/components/MediaCards.kt`
- Modify: song-list callers in `app/src/main/kotlin/com/litemusic/app/feature/home/HomeScreen.kt`, `.../feature/daily/DailyScreen.kt`, `.../feature/playlist/PlaylistScreen.kt`, and `.../feature/search/SearchScreen.kt`
- Test: existing lyric/player tests plus `D:/py/netease-music-lite/app/src/test/kotlin/com/litemusic/app/feature/player/SongActionPresentationTest.kt`

**Interfaces:**
- Consumes: `PlayerViewModel.seekTo`, `PlayerViewModel.toggle`, `sectionProgressFractions`, `SongListItem`, `CommentSheetController`.
- Produces: visible “高潮” marker text/marker, lyric selection state with selected time and action button, and `SongActionSheet(song, onPlayNext, onLike, onQueue, onComment, onArtist)`.

- [ ] **Step 1: Write failing tests.** Assert the default lyric section label is `高潮`, the player copy contains no visible `副歌`, and the song action model contains the ten screenshot actions in order: 赞赏好音乐、下一首播放、喜欢、收藏到歌单、减少推荐、下载、评论、分享、单曲购买、歌手。
- [ ] **Step 2: Run the focused lyric/app tests and verify the label/action assertions fail.** Run `Set-Item Env:JAVA_HOME 'D:\tools\jdk17'; .\gradlew.bat --no-daemon --no-parallel :lyric-engine:testDebugUnitTest :app:testFullDebugUnitTest --tests '*SongActionPresentationTest'`; expected failure is the old label and missing action model.
- [ ] **Step 3: Change the lyric label and drag presentation.** Keep existing seek math, change default/visible label to `高潮`, and add a selected-line overlay with `mm:ss` at left and play/pause action at right. Dragging updates selection only; pressing the action calls `seekTo` and toggles playback consistently with current state.
- [ ] **Step 4: Add the song action sheet and wire three-dot buttons.** Extend `SongListItem` with an optional `onMore`, render a circular/rounded three-dot affordance, and wire home/daily/playlist/search rows to the sheet. Reuse existing queue, like, comment and navigation callbacks; display unavailable actions as disabled or a toast rather than pretending they completed.
- [ ] **Step 5: Run focused tests and compile affected modules.** Run the lyric tests, the new app presentation test, and `:app:compileFullDebugKotlin`.

### Task 3: 私信回显与一起听界面

**Files:**
- Modify: `D:/py/netease-music-lite/app/src/main/kotlin/com/litemusic/app/feature/msgs/MsgViewModel.kt`
- Modify: `D:/py/netease-music-lite/app/src/main/kotlin/com/litemusic/app/feature/msgs/MsgsScreen.kt`
- Modify: `D:/py/netease-music-lite/app/src/main/kotlin/com/litemusic/app/feature/together/TogetherScreen.kt`
- Modify: `D:/py/netease-music-lite/app/src/main/kotlin/com/litemusic/app/data/TogetherRepository.kt` only for presentation-safe state fields
- Test: `D:/py/netease-music-lite/app/src/test/kotlin/com/litemusic/app/feature/msgs/MsgPresentationTest.kt`
- Test: `D:/py/netease-music-lite/app/src/test/kotlin/com/litemusic/app/feature/together/TogetherPresentationTest.kt`

**Interfaces:**
- Consumes: `MsgRepository.history/send`, `MsgItem`, `TogetherRepository.RoomState`, `TogetherViewModel`, verified together status/invite/leave actions.
- Produces: stable optimistic message merge helper and a dark rounded together-room surface with member avatars/status, queue entry and a clearly labelled member-message action.

- [ ] **Step 1: Write failing tests.** Add a pure `mergeChatMessages(history, pending)` test proving a just-sent message remains visible and duplicate server history is removed; add presentation tests for room states with zero, one and multiple members.
- [ ] **Step 2: Run focused tests and verify they fail.** Run `Set-Item Env:JAVA_HOME 'D:\tools\jdk17'; .\gradlew.bat --no-daemon --no-parallel :app:testFullDebugUnitTest --tests '*MsgPresentationTest' --tests '*TogetherPresentationTest'`; expected failure is the missing merge helper and room presentation helper.
- [ ] **Step 3: Implement optimistic message reconciliation.** Create a local stable key from server ID when available and otherwise sender/recipient/text/timestamp; append the local outgoing row after a successful send, then merge the reversed history without deleting pending rows that are not yet returned. Keep the current error/toast behavior.
- [ ] **Step 4: Restyle TogetherScreen.** Replace the pale placeholder cards with dark rounded surfaces matching the queue reference, show member avatars and status badges, keep refresh/invite/leave actions, and make the limitation explicit. Keep private chat navigation labelled as member private chat until a verified room-chat endpoint exists.
- [ ] **Step 5: Run focused tests and compile the affected code.** Re-run both presentation test classes and `:app:compileFullDebugKotlin`.

### Task 4: 集成验证与真机交付

**Files:**
- Modify only if compilation exposes an integration mismatch in the files above.
- Verify: `D:/py/netease-music-lite/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png`, `.../ic_launcher_round.png`

- [ ] **Step 1: Run all relevant unit suites.** Use `Set-Item Env:JAVA_HOME 'D:\tools\jdk17'; .\gradlew.bat --no-daemon --no-parallel :shared:jvmTest :lyric-engine:testDebugUnitTest :app:testFullDebugUnitTest` and require zero failures/errors.
- [ ] **Step 2: Build the arm64-v8a Full Debug APK.** Run `Set-Item Env:JAVA_HOME 'D:\tools\jdk17'; .\gradlew.bat --no-daemon --no-parallel :app:assembleFullDebug` and verify the APK exists at `D:\py\netease-music-lite\app\build\outputs\apk\full\debug\app-full-arm64-v8a-debug.apk`.
- [ ] **Step 3: Install and launch the connected device.** Run `rtk adb -s 10AD7C01B9001FF install -r -d D:\py\netease-music-lite\app\build\outputs\apk\full\debug\app-full-arm64-v8a-debug.apk` then start `com.litemusic.app.full.debug/com.litemusic.app.MainActivity`.
- [ ] **Step 4: Verify UI nodes and crash log.** Dump the UI tree and check `关注`, `推荐`, `接下来播放`, `高潮`, the three-dot song action, and the together-room entry; inspect the crash buffer for `FATAL EXCEPTION` and `AndroidRuntime`.
- [ ] **Step 5: Report exact changed files, tests, APK path and any API-limited actions.** Do not claim real-time together chat or dynamic comments work unless the server response confirms them.
