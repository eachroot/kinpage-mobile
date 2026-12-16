# KinPage Mobile（邻页移动端）

**Android · Build from source.** Use JDK 17 and Android SDK 37. Run `gradlew.bat :app:assembleDebug` inside `native-android` for a local test build. [Pair your phone with KinPage on Windows](https://kinlink.eachroot.org/#guide). For the official relay, use `https://kinlink.eachroot.com` on the desktop before pairing. The phone never runs an IPFS node.

目前提供源码构建，调试包供本机测试。正式分发前需核对商店应用标识和发布签名。

KinPage Mobile 是 [EachRoot（森邻）](https://github.com/eachroot) 的 Android 写作与阅读应用。你可以离线写稿、阅读订阅，也可以通过 **KinLink（邻通）** 连接 [KinPage（邻页）桌面端](https://github.com/eachroot/kinpage)，把确认发布的稿件交给自己的电脑。

- 在写作台创建 Markdown 草稿，随输入保存，可从相册选择一张配图并随稿发布。
- 通过 HTTPS 订阅 RSS、Atom、JSON Feed 或 Planet 站点。正文缓存在本机，已读状态和收藏在刷新后仍保留。订阅里的图片和外部媒体可从原文查看。
- 连接桌面版邻页后，选择站点并发布。桌面支持共享任务时，可在手机的「写作台 → 发布任务」查看两端发起的发布、进度和文章链接。

## 构建和运行

应用使用 Kotlin 和 Jetpack Compose，支持简体中文、英文以及跟随系统切换的浅色和深色外观。构建需要 JDK 17 和 Android SDK Platform 37.0。在 Android Studio 中打开 `native-android/` 即可构建。使用命令行时，先将 `JAVA_HOME` 和 `ANDROID_HOME` 指向本机安装目录，再从仓库根目录运行以下 PowerShell 命令。

```powershell
Set-Location native-android
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:installDebug
```

构建产物为 `native-android/app/build/outputs/apk/debug/app-debug.apk`。第二条 Gradle 命令将调试版安装到已连接的模拟器或 USB 调试设备。调试版使用包名 `org.eachroot.kinpage.mobile.debug`，支持 Android 7.0 及以上。正式版使用 `org.eachroot.kinpage.mobile`，需要正式签名。

### 切换到 EachRoot 包名

Android 将 `org.eachroot.kinpage.mobile` 作为独立应用安装。旧包的离线草稿、订阅、配对凭据和待交任务不会自动迁入。请先保留原应用，另存未发布的文字和图片，并在桌面核对在途任务的回执。已经受理的稿件无需再交。新应用可以扫描或粘贴 Windows v0.2.0 的配对码，也可以使用新版桌面生成的 `kinlink://pair`。验证草稿和任务后再决定是否移除旧应用。

正式构建使用 `./gradlew.bat :app:bundleRelease`。请核对生成的 `app/build/outputs/bundle/release/app-release.aab` 的应用 ID 和签名，调试版 APK 不代表正式包通过了验证。

## 连接桌面后发布

[KinLink 设备中继](https://github.com/eachroot/kinlink)的新配对默认地址为 `kinlink.eachroot.com`。手机从桌面生成的二维码读取中继地址。使用自建中继时，请在桌面端选择自己的服务，再扫码配对。

桌面端与移动端共用 [KinPage 官网](https://kinpage.eachroot.org/)。[KinLink 官网](https://kinlink.eachroot.org/zh/) 提供[配对与交稿指南](https://kinlink.eachroot.org/zh/#guide)。旧官方中继已停用。如需更换中继，先核对待交稿件和发布任务，再用桌面端生成的新二维码[重新配对](docs/mobile-publish-tasks.md#连接)。

1. 在 Windows 版邻页的「设置 → 更多设置 → 插件」中启用「手机远程」。打开该插件的设置，连接中继后点「生成配对二维码」。
2. 在手机的「设置 → 桌面连接 → 配对桌面」扫码并授权。也可以粘贴桌面复制的配对链接。已经配对的桌面可在列表中查看在线状态和切换。
3. 写好文章后，在写作台选「发布」，选择站点并确认。桌面端可在「手机远程」撤销某台手机的访问权限。

手机仅在确认发布后提交内容。共享发布先在手机保存已确认的稿件、所选站点和操作 ID，再由桌面受理。离线时可以选择「桌面上线后发布」，待交付操作由系统安排重试。断线后打开「发布任务」，手机会用原操作 ID 找回回执，并按任务 ID 继续查询。

### 手动连接

已有可信 HTTPS 入口转发 `/v0/mobile/*` 的安装可以使用「手动连接」。在 Windows 本地 API 设置中开启 Basic 认证，默认监听 `127.0.0.1:8086`。将 HTTPS 地址、用户名和口令填入手机。下例中的域名、证书和网络访问由使用者配置。

```caddy
kinpage.example.org {
    handle /v0/mobile/* {
        reverse_proxy 127.0.0.1:8086
    }
}
```

原生 Android 需要桌面提供共享任务接口。目标站点须在桌面端具备发布能力。Windows 对接要求见 [移动端共享发布任务接口](docs/mobile-publish-tasks.md)。

草稿、订阅和阅读状态使用本机 SQLite。配对凭据和手动连接口令由 Android Keystore 保护。草稿尚未提交时可离线编辑。
