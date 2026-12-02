# Performance

The rule is that powerful hardware is not a license to spend more. Every tier gets the same efficient baseline, and every feature works on every tier. The device tiers below are detected and shown, but they do not loosen any budget.

## Shared budget on every tier

| Resource | Budget on every tier |
| --- | --- |
| Icon decode size | The size drawn on this screen: the largest icon is 48 dp, so `ceil(48 dp x screen density)` px, never below 48 px and never above 144 px. Icons are decoded when a row first shows, off the main thread, and kept in a cache of at most 8 MiB (about 100 icons at the 144 px cap). |
| Battery and network status | No timer and no polling. The app listens for battery changes and default-network changes, and only while it is visible. |
| Clock | Updates once at the start of each minute, and only while the app is visible. |
| Clipboard history | 4 entries, newest first, in memory only. |
| Gemini Nano | Off by default. No check, download, or call until you turn it on. |

Icon size depends on screen density because a smaller bitmap would look blurry on a dense screen. It does not depend on the tier. The 144 px cap is the 3x-density size of the largest icon, so a denser screen draws a slightly scaled icon rather than decoding a larger bitmap.

## What was optimized

- **App catalog reload.** Every return to the foreground used to rebuild the whole catalog and decode every icon again. The catalog now keeps each app and label in a cache keyed by the app's component, user profile, and the modified time of its APK. A return to the foreground lists the apps again and reads labels only for new or updated apps. The catalog holds no bitmaps. Entries for removed apps are dropped. The app list is replaced only when it really changed, so an unchanged catalog does not recompose the screen. The loading indicator shows only while the list is empty. The profile label is read once per profile, not once per app.
- **Icon cache.** Icons used to be decoded for every installed app and kept for the life of the process. They are now decoded when a row first shows, two at a time, off the main thread, and kept in a least-recently-used cache capped at 8 MiB. A row shows its letter tile until the icon is ready, and an icon that was evicted is decoded again if you scroll back to it. An updated app gets a new cache key from its APK time, so its old icon ages out.
- **Package change bursts.** Launcher callbacks wait 300 ms and replace any load still running, so installing or updating an app starts one reload and not several.
- **Status.** Battery and network status used to be read on a timer. It is now driven by the system's battery broadcast and default-network callback, registered when the app becomes visible and removed when it stops. With nothing changing, nothing runs.
- **Clock.** It ticked every 15 seconds and replaced its state each time. It now ticks at the start of each minute, keeps the value truncated to the minute, and pauses while the app is not visible.
- **Recomposition.** The app list for the grid, the dock apps, the recent apps, the favorite set, and the profile check are computed once per change in their inputs and not on every recomposition. The color scheme is remembered per theme and the shapes are a single constant. The callbacks passed into the desktop are created once, or remembered per app list, so the desktop tree sees the same inputs when nothing it shows has changed and Compose can skip it.
- **Command palette.** Building the palette rows allocates a closure per app. The last result is reused until the query, apps, favorites, or workspaces change.
- **Drawing.** The wallpaper and the desktop veil build their gradients once per size and not on each draw.
- **Session notification.** It is posted again only when its labels change, and its channel is created once per process.
- **Posted notifications list.** The listener waits 250 ms after a notification event and reads the list once for a burst. Labels are looked up once per package (64 kept) and cleared when the list is refreshed. While the app is not visible the listener reads nothing and only marks the list stale. It reads once when the app becomes visible. The list state is replaced only when its content changes.
- **Orientation.** The orientation request is made only when it changes, not on every settings update.
- **Gemini Nano switched off.** The palette no longer builds its result list on each keystroke for a Nano check that cannot run, and turning the switch off tears Nano down only if it was on.
- **Already in place and checked.** Display, clipboard, and launcher callbacks are registered in `onStart` and removed in `onStop`. Icon decoding runs off the main thread. The coroutine scope is cancelled in `onDestroy`. There are no continuous animations.

- **ML Kit starts only when asked.** ML Kit used to start its init provider with every launch, even with Gemini Nano off. That provider is now removed in the app manifest. The app calls `MlKit.initialize` itself, once, off the main thread, and only when two things are true: the hardware scan has finished, and On-device AI is turned on in Settings. The scan is the tier detection that reads RAM, cores, and the low-RAM flag, and it runs at launch on a background thread. If On-device AI is switched on later, ML Kit is initialized then, and still not before the scan has finished. With the switch off (the default) ML Kit is never initialized and no ML Kit work runs. Turning the switch off cancels any pending model check or download call. ML Kit cannot be shut down once it has started, so it stays loaded but idle until the process ends. The ordering rule is `MlKitInitGate` and it has unit tests. Its component discovery service entry stays in the manifest. It is a passive entry that does nothing until ML Kit is initialized.

## Baseline profile

`app/src/main/baseline-prof.txt` is a hand-built baseline profile. It was not recorded on a device. It was generated from the compiled release dex of this app. It lists every method of the classes that run while the desktop starts and draws: the activity, the desktop composables and their lambdas, the stores and repositories, the icon cache, the hardware scan, and the notification listener. These are marked hot, startup, and post-startup. The command palette, settings, workspace dialogs, hardware text, and folder listing are marked hot only. Gemini Nano classes are left out. The entries are literal method signatures, because wildcard entries are only expanded when R8 runs and this build does not run R8. The Android Gradle plugin merges this file with the profiles that the Compose and AndroidX libraries ship and packs the result into release builds as `assets/dexopt/baseline.prof` and `baseline.profm`. Debug builds do not include it. Checked in `app-release-unsigned.apk`: `baseline.prof` is 12,592 bytes (12,249 bytes from libraries alone) and `baseline.profm` is 756 bytes. The profile has not been measured on a device, and no startup improvement is claimed.

What still needs a device: a recorded profile. A Macrobenchmark or `androidx.baselineprofile` module can exercise the real launch, scrolling, and the command palette on a phone or emulator, and would replace the static list with the methods that actually run. The static profile also goes stale as code changes and should be regenerated or replaced then.

## Hardware tiers

The app sorts the phone into one of four tiers from specs it reads locally. The tiers are this app's own and are not official Android or vendor device classes. They use total RAM, the low-RAM flag, and CPU core count only. They never use the maker, brand, or model name. All sizes are in GiB (1 GiB = 1,073,741,824 bytes). Android reports total RAM a little under the marketing figure because some memory is reserved, so a phone sold as 6 GB can read about 5.5 GiB and fall in Moderate.

| Tier | Detected when |
| --- | --- |
| Minimum | Low-RAM device, or total RAM under 4 GiB, or 4 or fewer cores |
| Moderate | Total RAM 4 GiB to under 6 GiB (also used when RAM reads as unknown) |
| Older flagship | Total RAM 6 GiB to under 10 GiB |
| Modern flagship | Total RAM 10 GiB or more |

Rules are checked in this order: low-RAM flag, then 4 or fewer cores, then unknown RAM (Moderate), then the RAM bands. Android version and the app heap limit are shown in Settings but do not change the tier.

The tier changes one thing: on Minimum, Settings notes that on-device AI is not recommended, because the on-device model needs memory a small phone does not have to spare. You can still turn it on. It changes no icon size, timer, or history length, and no feature is withheld on any tier.

Settings, under This device, shows the detected tier with its reason, for example "Moderate: 5.5 GiB RAM, 8 cores". A Hardware tier row lets you pick Auto or one of the four tiers. The pick is saved on the phone. The default is Auto.

## Measured

- Debug APK size: 39,226,406 bytes before the screen mirroring and device-section pass, 39,272,034 bytes after it, 39,297,978 bytes after the hardware tiers, 39,304,794 bytes after the shared-budget pass, and 39,320,738 bytes after the icon cache, notification listener, and stable-inputs pass (15,944 bytes more than the previous build). The increases are new code. No pass has reduced size. Release minification is not enabled.
- Release APK (`app-release-unsigned.apk`, no minification): 29,691,097 bytes, including the baseline profile. Debug APK after the ML Kit start-up change and the profile: 39,326,742 bytes (6,004 bytes more than 39,320,738). The increase is the new gate and its wiring.
- Unit tests: 84 pass, 8 of them new for the ML Kit ordering rule. They add the bounded cache, label cache, and debouncer. They also cover the clock interval, the tier rules and their boundaries, the shared budget, density-based icon sizing and its cap, the clipboard limit, the layout rules for screen mirroring, and the device formatting.

## Not measured

No startup, frame-time, search-latency, memory, or battery measurements have been collected, so no performance claims are made. The catalog cache, the event-driven status, and the memoized lists have not been profiled on a phone.

## Left alone

- Clipboard entries are not length-limited, because cutting an entry would break copying it back.