# SIMPL3 VR

A Quest 3 launcher with Home panel and immersive VR modes. This version requires Android 14 (API 34) and targets Horizon OS 69 or later.

[Download the latest signed APK](https://github.com/N0VALID/SIMPL3-VR/releases/latest) · v0.8.0
The APK has been compiled and signature-checked. On-headset testing is pending.

## First install

1. Follow the [Quest developer setup and SideQuest guide](https://www.vrwiki.cs.brown.edu/vr-development-software/sidequest/sideloading-apks-using-sidequest). Use your own eligible Meta developer account. Enable Developer Mode for the paired Quest 3 in the Meta Horizon mobile app, then restart the headset.
2. Install [SideQuest Advanced Installer](https://sidequestvr.com/setup-howto) on your PC. Connect the Quest with a USB data cable. Allow USB debugging in the headset for your trusted PC.
3. When SideQuest shows a green connection, drag the signed APK onto the connection indicator or use Install APK file from folder. Wait for the task to finish.
4. In the headset open Library, select Unknown Sources and launch SIMPL3 VR. Copying an APK into Downloads alone only stores the file.

## Enter VR

Open **••• → Enter immersive VR** to switch to a curved library in a dark scene. Point and select with the trigger. Push the left stick to move in the direction you’re facing or strafe. Flick the right stick sideways to turn 30° at a time. Use up and down to scroll. Press **Y** or choose **••• → Recenter view** to return to the starting view. Let the sticks return to neutral after a system overlay. Select **••• → Return to Home panel** to switch back. Changing modes opens a new activity, so finish downloads first and expect any open browser page to close.

If the VR library fails to appear, the launcher attempts to return to the Home panel after 20 seconds of active VR startup. If the app stops entirely, reopen the Home panel. **••• → SIMPL3 settings → VR startup report** shows the latest startup step and any recorded error or crash category. This information stays on your device.

## Quick tools

Tap **•••** beside the notification bell. RustDesk, Download Storage, immersive mode, refresh, settings and Discord are here. Press Back, tap × or tap outside the panel to dismiss it. **Browser** stays on the library screen.

To open **Android settings**, select **••• → Android settings**. On the headset's [App info page](https://developer.android.com/reference/android/provider/Settings#ACTION_APPLICATION_DETAILS_SETTINGS), select **Open**. If the page doesn't appear, try **Open** in SIMPL3 for a direct launch, or select **App info** to retry. Some versions of Horizon OS restrict both options. **Quest settings** is a separate button. The cog in **••• → Meta settings** also opens Quest settings. **SIMPL3 settings** controls the launcher itself.

## Library controls

- The clock uses your headset’s time format. The battery icon beside it shows the headset charge and a bolt while charging. Tap the battery for Meta settings.
- Tap **Set weather** under the clock, search for a city and select the matching result. Tap the temperature for conditions, °C or °F, refresh, or to change or remove your city. An asterisk marks a saved reading awaiting an update.
- **••• → SIMPL3 settings → Return to SIMPL3 after closing a game** is off by default. Turn it on to leave the library behind a compatible app you launch from SIMPL3. Games with their own [Android task](https://developer.android.com/guide/components/activities/tasks-and-back-stack) can still exit to Quest Home. This setting cannot detect games opened elsewhere.
- SIMPL3 messages wrap inside the app and stay longer for longer text. Tap a message to dismiss it. Horizon OS controls system notifications.
- Titles without artwork have initial tiles below the **Apps without logos** divider. Sorting and search work inside both groups.

- Tap a card for details and Launch. Enable quick launch in Settings to open directly and hold for details. Rename changes the library title locally. Meta Store search uses the original title. Quest controls which activities are visible and allowed to open.
- Search by name or package in the selected section. Tap the sort button to cycle through alphabetical, reverse and last opened.
- Tap a star to save a favorite. Open details to move a title between Games and Apps if Android's category is missing or inaccurate.
- Recent tracks launches through this panel. Settings has compact cards, a startup animation switch and update checks. Tap the intro to skip.

## Use your computer from Quest

Select **••• → RustDesk**. SIMPL3 shows its animated startup design behind the connection panel. Reduce motion in SIMPL3 settings keeps the background still.

1. Open RustDesk on your computer and find its ID.
2. If RustDesk is missing, tap **Download RustDesk**. SIMPL3 downloads the [official Android ARM64 build](https://github.com/rustdesk/rustdesk/releases/tag/1.5.5) directly and checks its length, SHA-256 checksum, package, version and signing certificate before saving it to Downloads. Use your headset APK installer to finish installation. This build is pinned to RustDesk 1.5.5.
3. Enter your computer’s numeric ID on the SIMPL3 connection screen and tap **Connect**. Approve the connection on your computer. SIMPL3 remembers the ID locally after handing the request to RustDesk. Next time, tap **Connect** again. Use **Forget ID** to clear it on a shared headset.
4. For custom IDs or older clients, choose **Open RustDesk**. RustDesk runs the live desktop and handles authentication. SIMPL3 does not store RustDesk passwords. See [RustDesk’s Android guide](https://rustdesk.com/docs/en/client/android/) for mouse and touch controls.

## Quick controls

Tap the **battery** beside the clock or select **••• → Meta settings**. The cog opens Quest Settings. Each tile shows its destination.

- **Media volume** adjusts the media stream where Quest allows it. **SIMPL3 brightness** dims the launcher and browser from 100% to 20%. Reset restores full brightness. For headset brightness, use the time and battery in [Navigator’s Quick controls](https://www.meta.com/help/quest/133727602066940/).
- Wi-Fi, Bluetooth, microphone privacy, Cast, Battery saver and Accessibility try the matching system settings page. Virtual display, Link, Travel mode and Boundary look for a matching launchable Meta app. Where no direct route is exposed, **All Quest settings** opens the main settings screen. You still make system changes in Meta’s interface.
- **VR** switches between the Home panel and immersive view. **Window manager** opens SIMPL3 browser windows or switches to existing browser tasks when available.
- **Do not disturb** mutes SIMPL3 banners. The setting leaves headset-wide notifications and the update dialog alone. **View captures** opens the Media tab in Files. The Camera shortcut was removed.

## Notifications

Tap the bell beside **•••** for recent SIMPL3 activity. The badge shows unread messages. The latest 30 messages stay on this headset until replaced or cleared. Use **Clear all** to delete the history. **Mute banners** keeps incoming messages in the list. SIMPL3 never requests access to other apps’ notifications.

## Appearance

The app icon uses the ASCII intro at 1.52 seconds. Choose **••• → SIMPL3 settings → Color theme** for Mono (black and gray), Mint, Violet or Ember. The launcher remembers your selection across restarts. The intro and icon remain monochrome. Turn on **Reduce motion** in SIMPL3 settings to stop menu and library transitions, the bell animation, and tab indicator movement.

## Browser and display

Select **Browser** below **•••** to open the animated start page. The library and any open game details are hidden until you close the browser.

Choose **New window** to request a separate resizable window on Quest Home. Horizon OS determines placement and window limits. Hold **New window** or select **••• → Side by side** to open two browsers in one wide panel. In immersive VR, **New window** uses this split directly. Drag the divider to resize or tap to center. Each browser has its own tabs, history and Close button. Favorites sync across windows.

Select **+** to open another tab, or hold a link and choose **Open in new tab**. Keep up to six tabs, each with its own navigation history. Use **×** to close one and **••• → Reopen closed tab** to reopen the last website closed during this browser session. Closing the browser clears the open tabs.

Tap the star while viewing a website to pin it to the favorites bar. Tap a favorite to reopen it, or hold it to rename or remove it. Favorites are saved locally. Select **••• → Browser home** to see the animated logo again. **••• → SIMPL3 settings → Reduce motion** keeps the background still.

Use the address bar to search DuckDuckGo or visit HTTPS websites. The menu switches desktop and mobile views. Desktop view is the default. The integrated browser needs Android System WebView, and some websites can still require a supported browser or app. WebView may keep cookies and site storage. Download prompts use the system Download Manager for direct HTTPS links. Downloads that require a signed-in session may fail.

Use **••• → Join our Discord** or on the browser home screen to open the [community invite](https://discord.gg/2Pt29fCeEE). The button requests the external Quest browser and leaves joining up to you.

Tap the animated ASCII intro to skip, or use Settings to replay or disable it.

## Download Storage

Use ••• → Download Storage → Save file to select a document through a compatible headset picker. Copies are visible in Downloads/SIMPL3 VR. Restore makes another copy in Downloads. Both copies use headset space. These files have no cloud backup. Use the headset file manager to remove unwanted copies. File visibility and picker support vary by headset software.

## Updates and privacy

Weather is optional. The app sends your city search and the selected city’s coordinates to [Open-Meteo](https://open-meteo.com/) over HTTPS. It does not request GPS or a location permission. It saves your city and its latest reading locally, refreshing about every 30 minutes while the widget is visible. Weather data by Open-Meteo and place data by [GeoNames](https://www.geonames.org/) under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The free Open-Meteo API is for noncommercial use.

Library data stays on the headset. Automatic update alerts are on by default. The launcher checks GitHub on opening or resuming and every 15 minutes while active. Failed checks retry after two minutes while active. When a newer release is available, a popup appears inside the launcher with **Download** and **Later**. You can skip the intro to see it sooner. Later suppresses repeated prompts for that version until you leave and reopen the launcher. You can disable alerts in ••• → SIMPL3 settings. No library data is sent. Manual checks are available in Settings.

The popup downloads the [release APK](https://github.com/N0VALID/SIMPL3-VR/releases) directly. SIMPL3 VR verifies its SHA-256 checksum, package ID, version and signing certificate before saving to Downloads. If the GitHub API is unavailable, the app checks the repository’s stable release link and reads the checksum from the matching tag. Keep the app running while the download completes. Use your headset APK installer to finish the update. The direct downloader is available from v0.3.0 onward.

## Tests

Run `gradle testReleaseUnitTest` with the build tools below to exercise the launcher UI in Robolectric. Testing the spatial runtime, input and headset compositor requires a physical headset.

## Build on Windows

Use PowerShell 7, JDK 17, Gradle 8.14.3, Android SDK platform 35 and Build Tools 35.0.1. Set JAVA_HOME and ANDROID_HOME. Use a private signing keystore outside the repository and set SIMPL3_PASS in the process environment to its password. Use the same password for the signing key.

```powershell
./build.ps1 -Key C:\private\simpl3.p12
```

The signed file is written to `build/SIMPL3-VR.apk`. Keep the original signing key and password backed up privately. A different key cannot update an existing install.

For a release, increment versionCode and versionName in build.gradle, set `VERSION` in Updates.java and update the sample tags in the tests. Rebuild, test on Quest, then stage the signed APK in dist using the existing filename pattern alongside matching release notes and a SHA-256 checksum. Pushing a new versioned APK to main triggers the release workflow. Keep private keys out of Git.
