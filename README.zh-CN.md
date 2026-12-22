<a name="kinpage-mobile邻页移动端"></a>

<div align="center">
  <a href="https://kinpage.eachroot.org/zh/"><img src="native-android/app/src/main/res/drawable-nodpi/kinpage_icon.png" width="72" alt="邻页"></a>
  <h1>KinPage Mobile · 邻页移动端</h1>
  <p><a href="README.md">English</a> · <strong>简体中文</strong></p>
  <h3>离线写稿，交给电脑发布。</h3>
  <p>在 Android 上用 Markdown 写文章，阅读已缓存的订阅文章。想发布时，把稿件交给自己的 <a href="https://github.com/eachroot/kinpage/blob/main/README_zh.md">Windows 版邻页</a>。</p>
  <p><strong><a href="#构建-android-测试版">构建 Android 测试版</a></strong> · <a href="#配对-windows-电脑">配对 Windows 电脑</a> · <a href="https://docs.eachroot.org/zh/kinlink/send.html">查看交稿进度</a></p>
</div>

**支持 Android 7.0 及以上版本，目前需要自行从源码构建。** 手机可以独立写稿和阅读。发布需要在 Windows 版邻页里建好站点，IPFS 节点和发布任务都由电脑运行。

<table>
  <tr>
    <td width="32%" align="center"><img src="docs/android-writing.png" width="182" alt="邻页移动端英文写作台，包含草稿、发布任务、连接桌面版邻页和新建稿件入口"></td>
    <td valign="middle">
      <h3>先试试离线写作</h3>
      <p><strong>写稿。</strong>在写作台点 <strong>+</strong>，写几句话后退出编辑器。断开网络再打开草稿，你刚才输入的内容已经自动保存在手机上。</p>
      <p><strong>阅读。</strong>联网时通过 HTTPS 订阅 RSS、Atom、JSON Feed 或 Planet 站点。打开文章后，已缓存的正文可以离线阅读。刷新后保留已读状态和收藏，图片与外部媒体可到原文查看。</p>
      <p><strong>交稿。</strong>与电脑配对后，选一篇草稿，确认发布到哪个站点。到「写作台 → 发布任务」查看结果。</p>
    </td>
  </tr>
</table>

<a name="构建和运行"></a>

## 构建 Android 测试版

准备 JDK 17 和 Android SDK Platform 37。可以用 Android Studio 打开 [native-android](native-android/) 目录。使用 PowerShell 时，先把 `JAVA_HOME` 和 `ANDROID_HOME` 指向本机安装目录。

**已经安装过旧版的用户，请先保留原应用**，切换包名前[另存未发布的草稿](#切换应用或包名)。

```powershell
git clone https://github.com/eachroot/kinpage-mobile.git
Set-Location kinpage-mobile/native-android
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

启动模拟器或连接已启用 USB 调试的 Android 测试设备，在同一目录运行 `.\gradlew.bat :app:installDebug`。调试包位于 `app/build/outputs/apk/debug/app-debug.apk`，包名为 `org.eachroot.kinpage.mobile.debug`。请仅在自己控制的设备上测试。

应用使用 Kotlin 和 Jetpack Compose，支持简体中文和英文，浅色与深色外观跟随系统。详见 [Android 构建指南](https://docs.eachroot.org/zh/kinlink/android.html)。

<a name="连接桌面后发布"></a>

## 配对 Windows 电脑

[KinLink（邻通）](https://github.com/eachroot/kinlink) 在手机和电脑之间转发请求。使用官方中继就可以配对，无需自建服务器。先让两台设备联网，在 Windows 版邻页里[创建站点](https://docs.eachroot.org/zh/start/first-site.html)。

1. **在电脑上启用插件。** 打开「设置 → 更多设置 → 插件」，启用「手机远程」并进入插件设置。独立版 v0.2.0 的入口在「设置 → 手机远程」。
2. **选择中继。** 在电脑上填入 `https://kinlink.eachroot.com` 或自建中继的 HTTPS 地址，末尾不加 `/remote/v1`。首次连接时点击「连接中继」，显示「在线」后点「生成配对二维码」。请妥善保管二维码和配对链接。
3. **在手机上授权。** 打开「设置 → 桌面连接 → 与电脑配对」，点「打开相机扫码」。也可以粘贴从电脑上复制的配对链接，再点「解析配对链接」。确认配对码来自自己的电脑，核对中继地址和手机名称后，点「授权这台手机」。
4. **核对站点。** 选中已配对的电脑，确认它显示在线且能看到目标站点。可在手机上切换电脑，也可在电脑上打开「手机远程」设置，找到相应的手机，点击「撤销访问」。

[按桌面版本查看配对指南](https://docs.eachroot.org/zh/kinlink/pair.html) · [邻通官网](https://kinlink.eachroot.org/zh/) · [自建中继](https://docs.eachroot.org/zh/hosting/kinlink.html)

## 提交稿件与查看回执

确认 Windows 版邻页支持共享发布任务，再打开草稿。如果电脑支持接收图片，可从相册选一张配图。点「发布」，核对电脑和目标站点，确认一次即可。电脑离线时，可以选择「桌面上线后发布」，系统会安排重试。

手机先保存已确认的稿件、站点和操作 ID，再交给电脑。看到「已接收」说明电脑已经接手，发布可能还在进行。打开「写作台 → 发布任务」查看手机和电脑发起的任务，完成后打开文章链接。

| 遇到的情况 | 建议操作 |
| --- | --- |
| 确认后断线 | 保持原稿不变，选回同一台电脑，重新打开「发布任务」。手机会用原操作 ID 找回回执，再按任务 ID 查询进度。重新提交可能生成重复文章。 |
| 电脑离线或提示 `503` | 在电脑上打开邻页并重连中继，再查看原任务。 |
| 授权失效或提示 `401` | 先在电脑上核对设备权限和已有任务，再重新配对。 |
| 电脑不匹配或提示 `412` | 先核对中继地址、所选电脑及其资料库，再继续操作。 |
| 已受理但托管失败 | 打开原任务，分别检查文章链接和[邻存核验结果](https://docs.eachroot.org/zh/kinpin/verify.html)。 |

[找回发布回执](https://docs.eachroot.org/zh/kinlink/send.html) · [移动端共享发布任务接口](docs/mobile-publish-tasks.md)

## 数据与升级

草稿、订阅和阅读状态保存在手机的 SQLite 数据库中。Android Keystore 保护配对凭据和手动连接口令。手机只在你确认发布后才提交稿件。发布后的正文和附件可能被公开访问。

<a name="切换到-eachroot-包名"></a>

### 切换应用或包名

保留原应用，另存未发布的文字和图片，并在电脑上核对待交稿件及未完成任务的回执。Android 将 `org.eachroot.kinpage.mobile` 与旧包、调试包视为不同应用。草稿、订阅、配对凭据和待交任务不会自动迁移。

新应用可以使用 Windows 版邻页 v0.2.0 的配对码，也支持新版邻页桌面端生成的 `kinlink://pair` 链接。核实草稿和任务后再决定是否移除旧应用。电脑已经受理的稿件无需再交。

<details>
<summary>更换中继地址</summary>

旧官方中继已经停用。先核对待交稿件和已受理任务，再在电脑上选择可用的中继并生成新二维码。改用其他中继地址后，原来的连接身份不再适用，请勿向新地址转发原凭据，按[配对指南](https://docs.eachroot.org/zh/kinlink/pair.html)重新扫码。

</details>

<a name="手动连接"></a>

<details>
<summary>已有可信 HTTPS 网关时手动连接</summary>

如果已有可信的 HTTPS 入口能将 `/v0/mobile/*` 转发到电脑，可在邻页启用「本地 API」插件并开启 Basic 认证。默认监听 `127.0.0.1:8086`。在手机的「手动连接」里填写 HTTPS 地址、用户名和口令。

将示例域名替换为自己控制的域名。配置可信 TLS 证书和网络访问，保留认证及任务请求头，关闭响应缓存。客户端会拒绝重定向。

```caddy
kinpage.example.org {
    handle /v0/mobile/* {
        header Cache-Control "no-store"
        reverse_proxy 127.0.0.1:8086
    }
}
```

电脑需要提供[共享发布任务接口](docs/mobile-publish-tasks.md#连接)，且目标站点允许发布。

</details>

<details>
<summary>构建正式发布包</summary>

在 `native-android/` 目录运行 `.\gradlew.bat :app:bundleRelease`。正式分发前，核对 `app/build/outputs/bundle/release/app-release.aab` 的应用 ID 和签名。成功安装调试版不能验证正式包签名。

</details>

[EachRoot（森邻）](https://github.com/eachroot) · [邻页官网](https://kinpage.eachroot.org/zh/) · [反馈问题](https://github.com/eachroot/kinpage-mobile/issues) · [MIT 许可证](LICENSE)
