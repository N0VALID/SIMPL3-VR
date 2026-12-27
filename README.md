# SIMPL3 VR

A lightweight Android panel launcher for Meta Quest 3. Open it from Unknown Sources. Quest Home stays in place.

[Download the latest signed APK](https://github.com/N0VALID/SIMPL3-VR/releases/latest) · v0.3.0
The APK has been compiled and signature-checked. On-headset testing is pending.

## First install

1. Follow the [Quest developer setup and SideQuest guide](https://www.vrwiki.cs.brown.edu/vr-development-software/sidequest/sideloading-apks-using-sidequest). Use your own eligible Meta developer account. Enable Developer Mode for the paired Quest 3 in the Meta Horizon mobile app, then restart the headset.
2. Install [SideQuest Advanced Installer](https://sidequestvr.com/setup-howto) on your PC. Connect the Quest with a USB data cable. Allow USB debugging in the headset for your trusted PC.
3. When SideQuest shows a green connection, drag the signed APK onto the connection indicator or use Install APK file from folder. Wait for the task to finish.
4. In the headset open Library, select Unknown Sources and launch SIMPL3 VR. Copying an APK into Downloads alone only stores the file.

## Library controls

- Tap a card for details and Launch. Enable quick launch in Settings to open directly and hold for details. Rename changes the library title locally. Meta Store search uses the original title. Quest controls which activities are visible and allowed to open.
- Search by name or package in the selected section. Tap the sort button to cycle through alphabetical, reverse and last opened.
- Tap a star to save a favorite. Open details to move a title between Games and Apps if Android's category is missing or inaccurate.
- Recent tracks launches through this panel. Settings has compact cards, a startup animation switch and update checks. Tap the intro to skip.

## Browser and display

Open Browser to search DuckDuckGo or visit HTTPS websites. The menu switches desktop and mobile views. Desktop view is the default. The integrated browser needs Android System WebView, and some websites can still require a supported browser or app. WebView may keep cookies and site storage. Download prompts use the system Download Manager for direct HTTPS links. Downloads that require a signed-in session may fail.

Use **Join our Discord** in Settings or on the browser home screen to open the [community invite](https://discord.gg/2Pt29fCeEE). The button opens the invitation and leaves joining up to you.

Fullscreen requests hidden Android system bars within the current Quest panel. Quest controls the outer panel size. Tap the animated ASCII intro to skip, or use Settings to replay or disable it.

## Download Storage

Use Files → Save file to select a document through a compatible headset picker. Copies are visible in Downloads/SIMPL3 VR. Restore makes another copy in Downloads. Both copies use headset space. These files have no cloud backup. Use the headset file manager to remove unwanted copies. File visibility and picker support vary by headset software.

## Updates and privacy

Library data stays on the headset. With checks enabled, the app contacts the public GitHub Releases API on opening, at most once per process and with six hours between successful automatic checks. No library data is sent. Manual checks are available in Settings.

A newer stable [release](https://github.com/N0VALID/SIMPL3-VR/releases) such as `v0.3.1` prompts you to download the versioned APK. SIMPL3 VR checks the GitHub asset digest, package ID, version and signing certificate before saving to Downloads. Keep the app running while the download completes. Use your headset APK installer to finish the update. The direct downloader is available from v0.3.0 onward.

## Build on Windows

Use PowerShell 7, JDK 17, Android SDK platform 35 and Build Tools 35.0.1. Set JAVA_HOME and ANDROID_HOME. Use a private signing keystore outside the repository and set SIMPL3_PASS in the process environment to its password. Use the same password for the signing key.

```powershell
./build.ps1 -Key C:\private\simpl3.p12
```

The signed file is written to `build/SIMPL3-VR.apk`. Keep the original signing key and password backed up privately. A different key cannot update an existing install.

For a release, increment versionCode and versionName in AndroidManifest.xml, update the displayed version in Main.java and the version tuple and user agent in Updates.java. Rebuild, test on Quest, then stage the signed APK in dist using the existing filename pattern alongside matching release notes and a SHA-256 checksum. Pushing a new versioned APK to main triggers the release workflow. Keep private keys out of Git.
