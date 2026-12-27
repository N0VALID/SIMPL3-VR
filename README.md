# SIMPL3 VR

A lightweight Android panel launcher for Meta Quest 3. Open it from Unknown Sources. Quest Home stays in place.

[Download the latest signed APK](https://github.com/N0VALID/SIMPL3-VR/releases/latest) · v0.2.0  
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

## Download Storage

Use Files → Save file to select a document through a compatible headset picker. Copies are visible in Downloads/SIMPL3 VR. Restore makes another copy in Downloads. Both copies use headset space. These files have no cloud backup. Use the headset file manager to remove unwanted copies. File visibility and picker support vary by headset software.

## Updates and privacy

Library data stays on the headset. With checks enabled, the app contacts the public GitHub Releases API on opening, at most once per process and with six hours between successful automatic checks. No library data is sent. Manual checks are available in Settings.

A newer stable [release](https://github.com/N0VALID/SIMPL3-VR/releases) tagged like `v0.2.1` triggers an in-app alert linking to GitHub. Commits alone do not trigger alerts. Install the new signed APK over the existing app through SideQuest to keep preferences.

## Build on Windows

Use PowerShell 7, JDK 17, Android SDK platform 35 and Build Tools 35.0.1. Set JAVA_HOME and ANDROID_HOME. Use a private signing keystore outside the repository and set SIMPL3_PASS in the process environment to its password. Use the same password for the signing key.

```powershell
./build.ps1 -Key C:\private\simpl3.p12
```

The signed file is written to `build/SIMPL3-VR.apk`. Keep the original signing key and password backed up privately. A different key cannot update an existing install.

For a release, increment versionCode and versionName in AndroidManifest.xml, update the displayed version in Main.java and the version tuple and user agent in Updates.java. Rebuild, test on Quest, then stage the signed APK in dist using the existing filename pattern alongside matching release notes and a SHA-256 checksum. Pushing a new versioned APK to main triggers the release workflow. Keep private keys out of Git.
