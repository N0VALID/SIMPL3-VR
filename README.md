# SIMPL3 VR

A Quest 3 launcher with Home panel and immersive VR modes. This version requires Android 14 (API 34) and targets Horizon OS 69 or later.

[Download the latest signed APK](https://github.com/N0VALID/SIMPL3-VR/releases/latest) · v0.6.1
The APK has been compiled and signature-checked. On-headset testing is pending.

## First install

1. Follow the [Quest developer setup and SideQuest guide](https://www.vrwiki.cs.brown.edu/vr-development-software/sidequest/sideloading-apks-using-sidequest). Use your own eligible Meta developer account. Enable Developer Mode for the paired Quest 3 in the Meta Horizon mobile app, then restart the headset.
2. Install [SideQuest Advanced Installer](https://sidequestvr.com/setup-howto) on your PC. Connect the Quest with a USB data cable. Allow USB debugging in the headset for your trusted PC.
3. When SideQuest shows a green connection, drag the signed APK onto the connection indicator or use Install APK file from folder. Wait for the task to finish.
4. In the headset open Library, select Unknown Sources and launch SIMPL3 VR. Copying an APK into Downloads alone only stores the file.

## Enter VR

Open **Menu → Enter immersive VR** to switch to a curved library in a dark scene. Point and select with the trigger. Push the left stick to move in the direction you’re facing or strafe. Flick the right stick sideways to turn 30° at a time. Use up and down to scroll. Press **Y** or choose **Menu → Recenter view** to return to the starting view. Let the sticks return to neutral after a system overlay. Select **Menu → Return to Home panel** to switch back. Changing modes opens a new activity, so finish downloads first and expect any open browser page to close.

If the VR library fails to appear, the launcher attempts to return to the Home panel after 20 seconds of active VR startup. If the app stops entirely, reopen the Home panel. **Menu → SIMPL3 settings → VR startup report** shows the latest startup step and any recorded error or crash category. This information stays on your device.

**Menu → Android settings** looks for the Android Settings app and its available settings activities. If the headset rejects those requests, SIMPL3 offers a separate button for **Quest settings**. You can also open Quest settings from **Menu → Meta settings**. **SIMPL3 settings** controls the launcher itself.

## Library controls

- The clock uses your headset’s time format. The battery icon beside it shows the headset charge and a bolt while charging. Tap the battery for Meta settings. Browser and RustDesk sit together below Menu.
- Tap **Set weather** under the clock, search for a city and select the matching result. Tap the temperature for conditions, °C or °F, refresh, or to change or remove your city. An asterisk marks a saved reading awaiting an update.
- **Menu → SIMPL3 settings → Return to SIMPL3 after closing a game** is off by default. Turn it on to leave the library behind a compatible app you launch from SIMPL3. Games with their own [Android task](https://developer.android.com/guide/components/activities/tasks-and-back-stack) can still exit to Quest Home. This setting cannot detect games opened elsewhere.
- SIMPL3 messages wrap inside the app and stay longer for longer text. Tap a message to dismiss it. Horizon OS controls system notifications.
- Titles without artwork have initial tiles below the **Apps without logos** divider. Sorting and search work inside both groups.

- Tap a card for details and Launch. Enable quick launch in Settings to open directly and hold for details. Rename changes the library title locally. Meta Store search uses the original title. Quest controls which activities are visible and allowed to open.
- Search by name or package in the selected section. Tap the sort button to cycle through alphabetical, reverse and last opened.
- Tap a star to save a favorite. Open details to move a title between Games and Apps if Android's category is missing or inaccurate.
- Recent tracks launches through this panel. Settings has compact cards, a startup animation switch and update checks. Tap the intro to skip.

## Use your computer from Quest

Select **RustDesk** beside Browser. SIMPL3 shows its animated startup design behind the connection panel. Reduce motion in SIMPL3 settings keeps the background still.

1. Open RustDesk on your computer and find its ID.
2. If RustDesk is missing on Quest, select **Get RustDesk**. On the [official release page](https://github.com/rustdesk/rustdesk/releases/latest), choose **Android** in the **AArch64 (ARM64)** row. Install that APK with your Quest installer.
3. Return to the panel. Enter your computer’s numeric ID and press **Connect**. Approve the request on your computer. Only approve connections you initiate.
4. For custom IDs or older versions, select **Open RustDesk** and connect from the client. If the headset blocks launching from immersive mode, try the Home panel.

SIMPL3 passes the ID and an approval request directly to RustDesk. SIMPL3 does not save the ID or ask for passwords. RustDesk runs the desktop session in its own app. See [RustDesk’s Android guide](https://rustdesk.com/docs/en/client/android/) for mouse and touch controls.

## Meta settings and capture

Tap the **battery** beside the clock or select **Menu → Meta settings**.

- **Media volume** adjusts the headset media stream where available. The volume buttons still work if Quest manages the level.
- **SIMPL3 brightness** requests a brightness level for this window. **Reset** follows the system again. Quest can ignore app brightness requests. For headset-wide brightness and audio, press Meta and select the time and battery in [Navigator’s Quick controls](https://www.meta.com/help/quest/133727602066940/).
- **Open Quest settings** opens the system settings. **View captures** opens the Media tab in Files.
- **Camera** tries the system camera and shows the controller guide if it’s unavailable. For [native recording](https://developers.meta.com/vr/resources/playtest-feedback-best-practices/), hold Meta and long-press the right trigger. Repeat to stop. For a screenshot, hold Meta and tap the right trigger. SIMPL3 does not record your screen.

## Appearance

The app icon uses the ASCII intro at 1.52 seconds. Choose **Menu → SIMPL3 settings → Color theme** for Mono (black and gray), Mint, Violet or Ember. The launcher remembers your selection across restarts. The intro and icon remain monochrome.

## Browser and display

Select **Browser** below Menu to open the animated start page. The library and any open game details are hidden until you close the browser.

Select **+** to open another tab, or hold a link and choose **Open in new tab**. Keep up to six tabs, each with its own navigation history. Use **×** to close one and **••• → Reopen closed tab** to reopen the last website closed during this browser session. Closing the browser clears the open tabs.

Tap the star while viewing a website to pin it to the favorites bar. Tap a favorite to reopen it, or hold it to rename or remove it. Favorites are saved locally. Select **••• → Browser home** to see the animated logo again. **Menu → SIMPL3 settings → Reduce motion** keeps the background still.

Use the address bar to search DuckDuckGo or visit HTTPS websites. The menu switches desktop and mobile views. Desktop view is the default. The integrated browser needs Android System WebView, and some websites can still require a supported browser or app. WebView may keep cookies and site storage. Download prompts use the system Download Manager for direct HTTPS links. Downloads that require a signed-in session may fail.

Use **Join our Discord** in Menu or on the browser home screen to open the [community invite](https://discord.gg/2Pt29fCeEE). The button requests the external Quest browser and leaves joining up to you.

Tap the animated ASCII intro to skip, or use Settings to replay or disable it.

## Download Storage

Use Menu → Download Storage → Save file to select a document through a compatible headset picker. Copies are visible in Downloads/SIMPL3 VR. Restore makes another copy in Downloads. Both copies use headset space. These files have no cloud backup. Use the headset file manager to remove unwanted copies. File visibility and picker support vary by headset software.

## Updates and privacy

Weather is optional. The app sends your city search and the selected city’s coordinates to [Open-Meteo](https://open-meteo.com/) over HTTPS. It does not request GPS or a location permission. It saves your city and its latest reading locally, refreshing about every 30 minutes while the widget is visible. Weather data by Open-Meteo and place data by [GeoNames](https://www.geonames.org/) under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The free Open-Meteo API is for noncommercial use.

Library data stays on the headset. Automatic update alerts are on by default. The launcher checks GitHub on opening or resuming and every 15 minutes while active. Failed checks retry after two minutes while active. When a newer release is available, a popup appears inside the launcher with **Download** and **Later**. You can skip the intro to see it sooner. Later suppresses repeated prompts for that version until you leave and reopen the launcher. You can disable alerts in Menu → SIMPL3 settings. No library data is sent. Manual checks are available in Settings.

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
