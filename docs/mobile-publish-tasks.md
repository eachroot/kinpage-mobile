# 移动端共享发布任务接口

KinPage Mobile（邻页移动端）通过 KinLink（邻通）与 KinPage（邻页）桌面端协同发布。桌面端负责记录任务、发布内容并核验托管结果，手机在写作台的「发布任务」中查询两端发起的任务。

## 连接

新配对默认设备中继为 `https://kinlink.eachroot.com`。桌面将所选中继的 HTTPS 源地址编码到 `relay` 参数，手机按该地址发起配对。

旧官方中继已停用。设备中继的请求路径为 `/remote/v1/`。中继源地址参与桌面端 `hostId` 的计算，设备授权也绑定该地址。切换时先核对待交稿件和已受理任务，再由桌面端生成新的配对二维码。手机读取新二维码中的 `relay` 和 `host`，不要直接替换原连接中的主机名或向新地址转发原令牌。自建中继和手动直连独立配置。

二维码格式为 `kinlink://pair?v=1&relay=<HTTPS origin>&host=<hostId>&code=<code>`。手机为配对生成独立的设备凭据，在 `POST /remote/v1/desktops/{hostId}/pair` 中使用 `Authorization: Bearer <device token>`，JSON 请求体为 `{"code":"…","name":"…"}`。桌面返回 `hostId`、`desktopId` 和 `name`。用原来的设备凭据，可以重新取回已保存的配对回执。

配对后，以下 `/v0/mobile/` 路由经 `/remote/v1/desktops/{hostId}/mobile/` 访问，使用同一设备凭据。每次请求都由目标桌面核对授权。`401` 表示需要重新配对，`503` 表示桌面离线。任务请求携带 `X-KinLink-Desktop-Id` 和 `Idempotency-Key`，客户端按中继地址、桌面路由和桌面资料库身份恢复原任务。

手动直连使用 `/v0/mobile/` 并要求本地 API 启用 Basic 认证。代理需保留路径、`Authorization`、`X-KinLink-Desktop-Id` 和 `Idempotency-Key`，为响应设置 `Cache-Control: no-store`。客户端使用可信 HTTPS 并拒绝重定向。

`GET /v0/mobile/workspace` 验证连接并返回桌面身份和可访问站点。桌面端用 UUID 标识身份，重启后这个 ID 不变。站点 ID 沿用桌面资料库中的标识。

```json
{
  "desktopId": "b084f81a-9c58-4cf9-9b37-730c3fd48618",
  "publishTasksVersion": 1,
  "publishImagesVersion": 1,
  "articlesVersion": 1,
  "daily": {
    "date": "2026-12-24",
    "calendarText": "12月24日 · 星期四 · 农历冬月十六",
    "quote": "每天写下几句，时间会替你把它们连成一条线。",
    "imageUrl": "https://daily.eachroot.com/v1/03-atmospheric-wash/12-24.webp",
    "images": [
      "https://daily.eachroot.com/v1/00-classic-watercolor/12-24.webp",
      "https://daily.eachroot.com/v1/01-picture-book-wash/12-24.webp",
      "https://daily.eachroot.com/v1/02-ink-line-white/12-24.webp",
      "https://daily.eachroot.com/v1/03-atmospheric-wash/12-24.webp",
      "https://daily.eachroot.com/v1/04-dramatic-pigment/12-24.webp",
      "https://daily.eachroot.com/v1/05-porcelain-pattern/12-24.webp"
    ]
  },
  "sites": [
    { "id": "293ad59a-15a2-4601-be81-efded07451a2", "name": "Journal", "canPublish": true }
  ]
}
```

Android 客户端要求工作区声明 `publishTasksVersion: 1`。已在本机确认的发布继续使用原桌面、站点和操作 ID。当工作区额外声明 `articlesVersion: 1` 时，Android 会同步桌面端各站点当前正常状态的已发布文章与草稿列表。

可选字段 `daily` 同步桌面写作台的当地日期、日历描述和每日文字。`images` 按固定画风顺序提供当天 6 张插画的公开 HTTPS 地址，`imageUrl` 指向其中的默认图。2 月 29 日复用 2 月 28 日的文案和插画。

手机在写作台「概览」中默认显示 `imageUrl`。点「换一版」依次切换插画，最后一张之后回到第一张。选择只在手机上生效。刷新同一工作区时保留手机选择，桌面身份、日期、默认图或图片列表变化后重新采用桌面默认图。

手机按需读取插画并缓存最近查看的 6 张，图片请求不携带设备或桌面凭据。旧桌面只提供 `imageUrl` 时显示单图。有效图片少于两张时隐藏「换一版」，缺图或加载失败时使用内置插画。

## 写作统计与徽章

通过 KinLink 或手动直连获取 `GET /v0/mobile/workspace` 时，`writingStats` 和 `badges` 与 `daily` 同级。两者来自同一份桌面资料库快照，以 `daily.date` 为当天日期。下例为一篇文章和一篇草稿的统计节选。

```json
{
  "writingStats": {
    "totalChars": 1200, "totalDrafts": 1, "publishedCount": 1,
    "activeDaysCount": 2, "currentStreak": 2, "bestStreak": 2,
    "activeDates": ["2026-12-23", "2026-12-24"]
  },
  "badges": [
    { "id": "active_days", "kind": "active_days", "value": 2, "tier": 1, "currentGoal": 1, "nextGoal": 7, "progress": 0.2857142857142857, "unlocked": true },
    { "id": "streak", "kind": "streak", "value": 2, "tier": 1, "currentGoal": 2, "nextGoal": 7, "progress": 0.2857142857142857, "unlocked": true },
    { "id": "published", "kind": "published", "value": 1, "tier": 1, "currentGoal": 1, "nextGoal": 5, "progress": 0.2, "unlocked": true },
    { "id": "planet", "kind": "planet", "value": 0, "tier": 0, "currentGoal": 0, "nextGoal": 1, "progress": 0, "unlocked": false }
  ]
}
```

- `totalChars` 累计所有有效站点的已发布文章和已保存草稿正文，按 Unicode 码点计数，跳过半角空格、制表符、回车和换行。已归档站点参与统计，回收站和待删除站点不计。修改已发布文章时，单独保存的草稿另计一份。
- `activeDates` 按桌面本地日期升序去重，包含每篇文章和草稿的创建日及最后修改日，无记录时为 `[]`。`currentStreak` 从今天向前数，今天未写时从昨天开始。连续写作徽章使用历史最长记录 `bestStreak`。
- `value` 为当前值，`tier` 为已达等级。未解锁时 `tier` 和 `currentGoal` 均为 0。`progress` 为当前值除以下一级目标 `nextGoal`，满级时 `nextGoal` 为 0，进度为 1。手机按返回顺序显示，直接使用桌面下发的等级、进度和解锁状态。

| 徽章 ID 与类型 | 统计项 | 各级门槛 |
| --- | --- | --- |
| `active_days` | 累计写作天数 | 1、7、30、100、365 |
| `streak` | 连续写作记录 | 2、7、14、30、100 |
| `published` | 文章发布里程碑 | 1、5、20、50、100 |
| `planet` | 有发布记录的站点数 | 1、3、5、10 |

离线时，手机优先沿用所选桌面上次同步的快照，跨天更新日历和当前连续天数。连接旧版桌面或没有有效快照时，按相同规则统计手机可用的稿件和站点发布记录。同一稿件只计一次。只有摘要时无法精确还原正文字数，旧草稿缺少创建时间时使用升级前的最后修改时间。

## 创建和查询任务

下面的任务路由均要求 `X-KinLink-Desktop-Id`。为支持已发布的 Windows v0.2.0 和旧中继，过渡期手机在同一次请求里附带同值的 `X-Kinpage-Desktop-Id`。新中继和桌面拒绝冲突或重复的目标头。桌面先校验身份和授权，再读取任务或写入资料库。桌面身份校验失败返回 `412`。

| 方法和路径 | 成功响应 |
| --- | --- |
| `POST /v0/mobile/publish-tasks` | 新操作落盘后返回 `202` 和任务对象。已受理的同一操作可返回 `200` 或 `202`，两者都返回原任务对象的最新版本。 |
| `GET /v0/mobile/publish-tasks?limit=50` | 返回 `200` 与 `{"tasks":[]}`。按更新时间从新到旧，包含桌面和手机发起的任务。 |
| `GET /v0/mobile/publish-tasks/{taskId}` | 返回 `200` 和任务对象。已经受理的任务在队列完成或桌面重启后仍可按 ID 读取。 |

`POST` 带有 UUID 格式的 `Idempotency-Key`。手机在首次请求前持久化它和已确认的目标、标题、正文。请求体是同一次操作的固定内容。

```json
{
  "siteId": "293ad59a-15a2-4601-be81-efded07451a2",
  "articleId": "ef62d160-8da1-41fb-b397-8b19c246086d",
  "title": "Field notes",
  "content": "Write offline.\n"
}
```

桌面端在一次原子操作中记录操作键、请求内容和任务标识，并将写入文章的操作与本次受理记录关联起来。重复请求先查受理记录。相同键和内容复用同一个 `taskId` 和 `articleId`，包括并发重试、回执丢失或目标站点后来发生变化的情况。相同键和不同内容返回冲突。桌面界面直接调用同一任务队列，同一站点的任务串行运行。

工作区返回 `publishImagesVersion: 1` 时，手机可以把 `content` 发送为 `{"markdown":"正文","jpeg":"Base64 图片"}`。手机把相册图片转换为不超过 512 KiB 的 JPEG 并随草稿保存。确认和重试使用同一份正文与图片，桌面在同一个发布快照中提供两者。

| HTTP 状态 | 语义 |
| --- | --- |
| `401` / `403` | 凭据无效或本地 API 未启用认证。 |
| `404` | 路由或所查任务不存在。 |
| `409` | 操作键对应不同内容，或现有文章与提交冲突，需要核对稿件。 |
| `410` | 新操作的目标站点已移除或已不可发布。 |
| `412` | 请求所指定的桌面身份与服务端不匹配。 |
| `422` | 新操作的稿件或请求参数无法受理。 |

桌面以 `409`、`410` 或 `422` 拒绝一项新操作时，手机保留稿件并标为「待处理」。已受理后遇到的发布或托管错误写进原任务的 `failure`。遇到网络错误或请求超时时，手机会保留待确认的操作。恢复连接后，手机会在任务页用原操作键重试。

## 任务对象

```json
{
  "taskId": "5ae2f836-e5d4-4359-be7d-4d9927219768",
  "desktopId": "b084f81a-9c58-4cf9-9b37-730c3fd48618",
  "siteId": "293ad59a-15a2-4601-be81-efded07451a2",
  "siteName": "Journal",
  "articleId": "ef62d160-8da1-41fb-b397-8b19c246086d",
  "title": "Field notes",
  "source": "mobile",
  "status": "completed",
  "version": 4,
  "updatedAt": 1787630400000,
  "result": {
    "cid": "bafybeihdwdcefgh4dqkjv67uzcmw7ojee6xedzdetojuzjevtenxquvyku",
    "articleUrl": "https://gateway.example.org/ipns/k51qzi5uqu5dlvj2baxnqndepeb86cbk3ng7n3i46uzyxzyqj2xjonzllnv0v8/field-notes/",
    "hosted": {
      "cid": "bafybeihdwdcefgh4dqkjv67uzcmw7ojee6xedzdetojuzjevtenxquvyku",
      "verifiedAt": 1787630400000
    }
  }
}
```

- `taskId`、`desktopId`、`siteId` 和可选的 `articleId` 是 UUID。移动端发起的任务始终带回请求中的文章 ID。桌面发起整站发布时可以省略文章 ID。
- `source` 为 `desktop` 或 `mobile`。`version` 从 1 开始，状态或结果每变化一次就加 1。时间字段使用 Unix 毫秒。
- `status` 为 `accepted`、`publishing`、`verifying`、`completed` 或 `failed`。完成和失败为终态。失败时必须提供 `failure` 对象，内含机器可读的 `code` 和面向用户的 `message`。
- `result` 在有发布结果时提供。桌面为文章生成 HTTPS 分享地址，有站点 IPNS 时使用该站点的 IPNS 入口。KinPin 核验通过后也优先使用这个入口。桌面比较本次发布 CID 与远端核验快照，匹配后提供 `hosted`。`hosted.cid` 与 `result.cid` 使用相同格式。

## 同步站点正常状态文章列表

当 `GET /v0/mobile/workspace` 返回 `articlesVersion: 1` 时，Android 在刷新工作区后调用：

- `GET /v0/mobile/articles`（携带 `Authorization` 与 `X-KinLink-Desktop-Id`）

桌面端返回 `200` 与 `{"articles":[]}`，**仅包含当前正常状态（未删除、未移入回收站）的已发布文章和草稿**，按 `updatedAt` 从新到旧排序。已删除的文章、已删除站点的文章不得出现在返回列表中。

```json
{
  "articles": [
    {
      "articleId": "ef62d160-8da1-41fb-b397-8b19c246086d",
      "siteId": "293ad59a-15a2-4601-be81-efded07451a2",
      "siteName": "Journal",
      "title": "Field notes",
      "preview": "Write offline.",
      "status": "published",
      "updatedAt": 1787630400000,
      "publishedAt": 1787630400000,
      "articleUrl": "https://gateway.example.org/ipns/.../field-notes/"
    }
  ]
}
```

- `status` 仅允许 `"published"` 或 `"draft"`；手机端会忽略任何其他状态。
- 手机端每次收到成功响应后以桌面返回结果**全量替换**该桌面的本地镜像缓存：桌面删除的文章在手机下次刷新后立即消失，两端保持一致。

## 联调验收

1. 连接实现了工作区和任务接口的 Windows 构建。从桌面发起发布，在手机的「写作台 → 发布任务」打开该条目，核对任务 ID 和阶段。
2. 从手机确认发布。桌面落盘后故意丢弃首次 HTTP 回执，再关闭并重开手机 App。打开发布任务，从原操作恢复回执，核对桌面只有一条任务和一篇文章。
3. 在手机查看进行中的任务时切断连接，重新连线或回到 App 前台后查看同一 ID 的进度。切换到另一个桌面时，原操作仍指向最初的桌面和站点。
4. 对已配置 KinPin 的站点先返回上一次核验的 CID，再返回本次 CID。手机应先显示「托管核验」，匹配后才显示「已托管」及可打开的 HTTPS 文章地址。

在 `native-android/` 运行 Gradle 的 `:app:testDebugUnitTest` 可检查配对链接、桌面身份校验、丢失回执后的重复提交和托管版本匹配。使用启用了工作区和 KinPin 的 Windows 构建完成两端联调。
