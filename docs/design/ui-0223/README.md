# 0.2.23 UI 与主题效果图

使用内置 image_gen 生图工具生成页面设计图；Canva 生成五主题总览。先打开 index.html，可按设计图、实机图筛选并打开原图。

设计图使用示例内容和无衬线演示排版；实机图沿用手机系统字体。设计图是视觉方案，不能证明所有版式已经写入 APK，也不能用静态图判断滑动、动画与触感。登录图中的二维码为示意图，真实登录由官方网页提供。

## 图片清单

- [首页优化前后与深浅色对照](01-home-comparison.png)
- [首页频道 · 心动 / 音乐 / 播客 / 听书](03-home-channels.png)
- [歌单与榜单 · 浏览 / 排行 / 详情 / 红心](04-playlist-ranking.png)
- [笔记与主页 · 推荐 / 关注 / 详情 / 个人主页](05-notes-profile.png)
- [账号页面 · 我的 / 设置 / 登录 / 签到](06-account-settings-login-v2.png)
- [播放体验 · 唱片 / 歌词 / MV / 音质](07-player-mv-quality.png)
- [发现音乐 · 搜索 / 歌手 / 每日推荐 / 风格筛选](08-search-artist-daily.png)
- [资料与消息 · 本地音乐 / 关注 / 私信 / 聊天](09-local-follows-messages.png)
- [房间与浮层 · 一起听 / 房间 / 队列 / 状态反馈](10-together-queue-states.png)

[Canva 五主题总览](https://www.canva.com/M/MAHWy_Qakb4?utm_source=OC-AaBlKrqBJJNF&utm_campaign=agent_connector_create_image_asset_opened)：跟随系统、经典浅色、经典深色、网易红、AMOLED 纯黑。

## 页面覆盖

| 页面文件 / 状态 | 图组 |
| --- | --- |
| HomeScreen 推荐 | 01-home-comparison |
| HomeScreen 心动 / 音乐 / 播客 / 听书 | 03-home-channels |
| PlaylistHubScreen、ToplistsScreen、PlaylistScreen、LikedSongsScreen | 04-playlist-ranking |
| NotesScreen 推荐 / 关注 / 帖子评论、UserProfileScreen | 05-notes-profile |
| LibraryScreen、SettingsScreen、LoginScreen、SigninScreen | 06-account-settings-login-v2 |
| PlayerScreen 唱片 / 歌词 / 音质、MvScreen | 07-player-mv-quality |
| SearchScreen、ArtistDetailScreen、DailyScreen 默认 / 风格 | 08-search-artist-daily |
| LocalMusicScreen、FollowsScreen、MsgsScreen 列表 / 会话 | 09-local-follows-messages |
| TogetherScreen 连接 / 房间、播放队列、加载 / 空状态 / 气泡 | 10-together-queue-states |

覆盖项目 20 个主要 Screen 文件及若干重要状态，常规页面采用一致浅色方案，播放与日推保留沉浸深色。五主题对照在 Canva 中，实机主题截图在 actual 目录。没有针对每个页面和每种主题的全部组合生成重复图。

## 生成说明

- 第一张图基于旧版首页截图作为结构参考；后续图基于第一张的浅色方案统一视觉。
- 图组 06 的 v2 修正了官网网页登录边界与签到信息。最初版本保留在工作目录用于追溯，不纳入最终图库和 ZIP。
- 完整分组生成要求见 manifest.json 的 groups；具体色值、页型、示例文本均列于其中。
- 第一张公共要求：原版 / 优化浅色 / 优化深色并排；浅色 bg #F4E2EC、surface #FFFFFF、variant #EBE2ED、text #242033、red #B71C2B；深色 bg #081225、surface #192946、variant #293D61、text #F5F7FB、accent #FFB4AB。
- 静态图中的少量示例文案与控件排布为生图模型的设计演示，应以真实功能和实机图为实现依据。

