<a name="kinpage-mobile邻页移动端"></a>

<div align="center">
  <a href="https://kinpage.eachroot.org/"><img src="native-android/app/src/main/res/drawable-nodpi/kinpage_icon.png" width="72" alt="KinPage"></a>
  <h1>KinPage Mobile</h1>
  <p><strong>English</strong> · <a href="README.zh-CN.md">简体中文</a></p>
  <h3>Write offline. Send drafts to your PC.</h3>
  <p>Write in Markdown and read saved articles on Android. When you’re ready to publish, send the post to <a href="https://github.com/eachroot/kinpage">KinPage on Windows</a>.</p>
  <p><strong><a href="#build-for-android">Build for Android</a></strong> · <a href="#pair-with-windows">Pair with Windows</a> · <a href="https://docs.eachroot.org/kinlink/send.html">Track a post</a></p>
</div>

**Android 7.0 or later · Build from source.** This repository provides the source for a test build. You can write and read without a computer. Publishing requires a Windows desktop with a site. The computer runs IPFS and publishes the site.

<table>
  <tr>
    <td width="32%" align="center"><img src="docs/android-writing.png" width="182" alt="KinPage Mobile writing screen with Drafts, Tasks, Connect to KinPage and the new draft button"></td>
    <td valign="middle">
      <h3>Try it offline</h3>
      <p><strong>Write.</strong> Tap <strong>+</strong> on the floating dock to open the full-bleed Markdown editor with auto-save, undo/redo, quick formatting, live preview, photo attachments, and Android Share Sheet intake. Sync your daily desk artwork, writing calendar, and 3D Trophy Cabinet from Windows.</p>
      <p><strong>Read.</strong> Subscribe to RSS, Atom, JSON Feed, or Planet sites over HTTPS (or import/export OPML). Enjoy the magazine-style feed with cover stories, inline images, search, reading progress, and <strong>Aa</strong> font size &amp; Serif/Sans typography controls. Desktop-published articles also open directly in the same in-app reader.</p>
      <p><strong>Publish.</strong> Pair once, choose a draft, and confirm the target site. Track active tasks, hosting verification, and completed site history under the <strong>Publish</strong> tab, with completion notifications.</p>
    </td>
  </tr>
</table>

<a name="构建和运行"></a>

## Build for Android

Use JDK 17 and Android SDK Platform 37. Open [native-android](native-android/) in Android Studio, or set `JAVA_HOME` and `ANDROID_HOME` to your installed tools and run these commands in PowerShell.

**If you have a previous installation**, keep it and [save your drafts](#changing-apps-or-package-names) before changing packages.

```powershell
git clone https://github.com/eachroot/kinpage-mobile.git
Set-Location kinpage-mobile/native-android
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Start an emulator or connect an Android test device with USB debugging enabled. From the same directory run `.\gradlew.bat :app:installDebug`. The debug APK is `app/build/outputs/apk/debug/app-debug.apk`, with application ID `org.eachroot.kinpage.mobile.debug`. Use it on a device you control.

The app uses Kotlin and Jetpack Compose, with in-app **English / Simplified Chinese** switching and **Light / Dark / System** theme preferences under the top-right **Settings** button. See the [Android build guide](https://docs.eachroot.org/kinlink/android.html).

<a name="连接桌面后发布"></a>

## Pair with Windows

[KinLink](https://github.com/eachroot/kinlink) forwards requests between the phone and your computer. You can use the official relay without running a server. Start with both devices online and create a [site in KinPage](https://docs.eachroot.org/start/first-site.html) if you need one.

1. **Windows** — In **Settings → More Settings → Plugins**, enable **Mobile Remote** and open its settings. On standalone v0.2.0, use **Settings → Mobile Remote**.
2. **Relay** — Select `https://kinlink.eachroot.com` or your own HTTPS relay on Windows. Leave `/remote/v1` off the end. Once connected, generate a pairing QR code. Keep the code and link private.
3. **Android** — Open **Settings → Desktop Connection → Pair Desktop**. Scan the code or paste the link from your computer, check the details and authorize the connection. The phone reads the relay address from the code.
4. **Check** — Select your computer in the paired list. It should appear online and show your intended site. You can switch computers here and revoke a phone’s access from **Mobile Remote** in Windows.

[Pairing guide by desktop version](https://docs.eachroot.org/kinlink/pair.html) · [KinLink website](https://kinlink.eachroot.org/) · [Run a relay](https://docs.eachroot.org/hosting/kinlink.html)

## Send a post once

Use a version of KinPage for Windows that supports shared publishing tasks. Choose a draft. You can attach one photo from your gallery if the desktop supports images. Tap **Publish**, review the destination computer and site, and confirm once. If the computer is offline, **Publish When Desktop Is Online** schedules a retry.

The phone saves the confirmed submission, site and operation ID before delivery. Once Windows accepts it, the computer takes over. **Accepted** means the post is queued. Open the **Publish** tab to monitor site status, track posts started on either device, and open published articles directly in the in-app reader.

| What happened | What to do |
| --- | --- |
| Connection lost after confirmation | Leave the draft unchanged. Reopen **Tasks** with the same computer selected. The phone uses the original operation ID to recover the receipt and the task ID to track progress. A new submission can create a duplicate. |
| Computer offline or `503` | Reopen KinPage on Windows and reconnect the relay. Check the original task. |
| Access expired or `401` | Review device permissions and existing tasks in Windows before pairing again. |
| Wrong desktop or `412` | Check the relay and selected desktop library before continuing. |
| Windows accepted the post but hosting failed | Open the original task. Hosting verification timeout is shown separately from publish failure, and later verified site-wide publishes automatically clear the warning. Check the article link and [verified KinPin copy](https://docs.eachroot.org/kinpin/verify.html). |

[Recover a missing receipt](https://docs.eachroot.org/kinlink/send.html) · [Shared publishing API in Chinese](docs/mobile-publish-tasks.md)

## Data and upgrades

Drafts, subscriptions and reading state live in a local SQLite database. Android Keystore protects pairing credentials and manual connection passwords. The phone sends a draft for publication only after confirmation. A submitted post and its attachments may become public.

<a name="切换到-eachroot-包名"></a>

### Changing apps or package names

Keep your previous app installed. Save unpublished text and photos separately, then check pending submissions and receipts in Windows. Android keeps `org.eachroot.kinpage.mobile` separate from older packages and from the debug app. Drafts, subscriptions, credentials and pending operations do not migrate automatically.

Pair the new installation using a code from KinPage for Windows v0.2.0 or a current `kinlink://pair` link. Verify your drafts and tasks before removing the old app. Do not resend work already accepted by Windows.

<details>
<summary>Changing relay addresses</summary>

The old official relay has been retired. Check pending posts and accepted tasks before switching. Select a working relay in Windows and generate a new code. A change of relay address changes the connection identity. Never forward old credentials to a new relay. [Pair again](https://docs.eachroot.org/kinlink/pair.html).

</details>

<a name="手动连接"></a>

<details>
<summary>Manual HTTPS connection for an existing private gateway</summary>

Use a trusted HTTPS endpoint that already routes `/v0/mobile/*` to your computer. Enable the **Local API** plugin and Basic authentication in KinPage. The default listener is `127.0.0.1:8086`. In **Connect Manually**, enter your HTTPS URL, username and password.

Replace the example hostname with a domain you control. Configure trusted TLS and network access, preserve authorization and task headers, and disable response caching. The app rejects redirects.

```caddy
kinpage.example.org {
    handle /v0/mobile/* {
        header Cache-Control "no-store"
        reverse_proxy 127.0.0.1:8086
    }
}
```

The desktop must expose the [shared publishing API](docs/mobile-publish-tasks.md#连接) and allow publishing to the destination site.

</details>

<details>
<summary>Build a release bundle</summary>

From `native-android/` run `.\gradlew.bat :app:bundleRelease`. Check the application ID and signing of `app/build/outputs/bundle/release/app-release.aab` before distribution. A successful debug install does not verify release signing.

</details>

[EachRoot](https://github.com/eachroot) · [KinPage website](https://kinpage.eachroot.org/) · [Report an issue](https://github.com/eachroot/kinpage-mobile/issues) · [MIT license](LICENSE)
