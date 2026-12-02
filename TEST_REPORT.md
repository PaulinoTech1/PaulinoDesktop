# Test report

## 2026-11-03: Physical narrow-window check

The user shrank the freeform window on display 4 to `Rect(58, 55 - 426, 832)`, 368 x 777 px, about 393 dp wide. They confirmed physical Ctrl+Space, mouse use, and Up, Down, and Enter. The compact header had crushed **Settings** into a vertical stack of letters, and long package names wrapped mid-word. Buttons now wrap onto a second row as whole controls, Refresh is included there, and names and package names end in an ellipsis. The same bounds were restored after install. The updated screenshot shows Commands and Workspaces on the first row and Settings and Refresh on the second. `:app:assembleDebug :app:testDebugUnitTest` passed.

## 2026-11-03: External-display recovery session

The active tree is `C:\Users\dalex\AndroidStudioProjects\PaulinoDesktop`. `Paulino_Desktop` is an earlier staging copy and was not modified. Pixel Sentinel was not modified.

**Device:** Pixel 10 Pro XL (`mustang`), Wi-Fi ADB. External monitor `V156F1`, logical display 4, 1920 x 1080 at 150 dpi, 60 Hz. Google Desktop Mode was active (`Desk` task, freeform windows, desktop wallpaper). Paulino Desktop was the top freeform activity. A Telink wireless keyboard and mouse, plus a Logitech wireless mouse, were attached to the phone. Input events below were injected with `adb shell input`. They are synthetic. They are not physical key or button presses.

**Window:** Freeform bounds `Rect(269, 108 - 1651, 885)`, about 1474 x 829 dp. That is the wide header, not the compact layout. The activity window was `NOT_FOCUSABLE` while keyboard focus belonged to the phone display. A tap on display 4 moved `FocusedDisplayId` to 4 and the window became focusable. Android Desktop Mode does not deliver keys to this window until that display is focused.

**Synthetic keyboard, final installed build:** Ctrl+Space opened the command palette. Down moved the highlight from Refresh applications to Show all applications. Earlier in the same session, on the same palette logic: Escape cleared a `settings` query and restored 131 applications; typing `Refresh` filtered the palette; Enter ran Refresh applications and closed the palette; typing `au` filtered the catalog to 9 applications; Ctrl+Shift+W opened the workspace dialog with Security, Development, and Productivity. One later Ctrl+Space did not open the palette while the soft keyboard was already showing.

**Soft keyboard:** Focusing the palette or the search field opened the on-screen keyboard. It covered the lower palette rows, part of the window, and the desktop taskbar, and it panned the freeform window. Attempts to suppress it while a hardware keyboard was present did not dismiss that desktop keyboard. Those attempts were removed. This remains a defect.

**Mouse, resize, disconnect:** A mouse click, wheel scroll, and task resize were attempted while the external display had switched to the clock screensaver. Those three checks are unverified. No hover style or right-click menu is implemented. Monitor disconnect and reconnect were not tested.

**Build:** `:app:assembleDebug :app:testDebugUnitTest` passed. Five unit tests, 0 failures. Debug APK `37,884,302` bytes, SHA-256 `992EDB91AD10AA910936B5BDD6FF00F6F7C6706FE258D523CA69D1B6F9C14A4E`, installed on the Pixel. Keyboard selection now uses the same favorite-first order as the visible list. That ordering change was not given its own device test.

## 2026-11-03: Phase 4 favorites baseline

**Implementation:** Added ordered favorite storage with Preferences DataStore 1.3.0. The catalog places available favorites first when no search is active. Each row has an accessible add/remove control.

**Build/tests:** `:app:assembleDebug :app:testDebugUnitTest` passed; 2 tests, 0 failures. Debug APK installed on the Pixel through paired Wi-Fi ADB while the external display was connected.

**Device test:** Pinned Atlas RF on display 3. It moved to the top and showed a filled star after an app force-stop and relaunch. Removed the pin; alphabetical order and an empty star returned. The test favorite was removed at the end.

**Remaining:** Manual favorite reorder, command palette, recent actions, physical keyboard and mouse checks, and performance measurements.

## 2026-11-03: Phase 3 external-display validation

**Environment:** Pixel 10 Pro XL connected to a 1920 x 1080, 60 Hz external monitor reported as logical display 3. ADB was available through paired Wi-Fi; the USB ADB transport was absent during the display session.

**Window tests:** Paulino Desktop was the top activity on display 3 in a freeform task. The initial task bounds were `Rect(269, 108 - 1651, 885)`. A task resize to 400 px width (`Rect(269, 108 - 669, 808)`) produced the compact stacked header, visible search field, and a list without horizontal overflow. After APK reinstall, Android presented the task fullscreen; this was a platform window-state change, not a requested app layout.

**Keyboard tests:** ADB-generated Ctrl+Space focused search on display 3. Searching for `Authenticator` produced four results, and Down moved the visible highlight to the second row. Escape cleared search. Searching for `3DMark` and pressing Enter launched `com.futuremark.dmandroid.application/.MainActivity` as the top activity on display 3 after the launcher began requesting its current display through `ActivityOptions`. A previous `Settings` test did not move its already-open task from the phone, so display targeting is not guaranteed for existing tasks.

**Build/tests:** `:app:assembleDebug :app:testDebugUnitTest` passed; 2 unit tests, 0 failures. The debug APK installed on the Pixel. Physical keyboard/mouse, 1440p/4K output, monitor disconnect/reconnect, and prolonged use remain unverified. No performance measurements were collected.

## 2026-11-03: Phase 3 keyboard and compact layout update

**Build:** `:app:assembleDebug` passed. The latest debug APK installed over USB. **Unit tests:** 2 passed, 0 failures.

**Device checks:** Synthetic Ctrl+Space focused the search field; entering `Settings` showed one matching app. Synthetic Escape cleared a test query and restored the full catalog. The phone width exercised the compact header. An Enter launch check was inconclusive because an unrelated activity was foreground when inspected; physical keyboard use, narrow freeform resizing, and external-display behavior remain unverified. `dumpsys display` showed only the built-in display.

**Next:** Verify Enter and arrow navigation with a physical keyboard, then test small and expanded freeform windows and an external display when connected.

## 2026-11-03: Phase 1 and Phase 2 update

**Build:** `:app:assembleDebug` succeeded in `PaulinoDesktop`. Debug APK exists and was installed on the connected Pixel 10 Pro XL using the USB ADB transport. Activity launch succeeded and its process was observed.

**Unit tests:** `:app:testDebugUnitTest` passed, 2 tests, 0 failures, 0 errors. Tests cover case-insensitive search and prefix ranking.

**Device tests:** UI hierarchy showed a search field and 131 application entries after adding intent-scoped manifest visibility. Searching for `Settings` returned one result. Tapping it opened `com.android.settings/.SubSettings`, observed as the top resumed activity. No external-display, resizing, keyboard-only, or mouse test has been performed.

**Performance:** unmeasured. **Security:** no permissions requested. **Known limitations:** favorites, keyboard selection, workspaces, and deeper desktop integration are not implemented.

## Engineering status report — current

PAULINO DESKTOP — ENGINEERING STATUS REPORT

- PROJECT DIRECTORY: `C:\Users\dalex\AndroidStudioProjects\PaulinoDesktop`
- CURRENT PHASE: external-display keyboard recovery
- IMPLEMENTATION STATUS: PARTIALLY COMPLETE
- BUILD STATUS: COMPLETE, debug APK generated and installed
- FEATURES IMPLEMENTED: app catalog, icons, search, launch on the current display, favorites, command palette, workspace profiles, theme setting, in-app shortcuts, compact header below 480 dp
- TESTS EXECUTED: Gradle build, 5 unit tests, display and input dumps, external-display screenshots, synthetic keyboard shortcuts
- TEST RESULTS: build and unit tests passed; Ctrl+Space, palette Down, search, Escape, and Ctrl+Shift+W observed on display 4
- DEVICE VALIDATION: PARTIALLY COMPLETE. Synthetic input only. Physical key and mouse-button presses unverified
- ANDROID PLATFORM LIMITATIONS: the freeform window receives keys only after its display is focused; Android may ignore launch-display requests; the soft keyboard still opens over the desktop window
- SECURITY FINDINGS: no permissions; favorites, workspaces, and theme stay in local DataStore; `allowBackup` is false
- PERFORMANCE MEASUREMENTS: none
- KNOWN DEFECTS: soft keyboard covers the desktop window; no hover or context menu; favorite reorder is not implemented
- NEXT PRIORITY: keep the soft keyboard from covering the desktop window, then retest arrow selection in the catalog and a narrow freeform resize

## Earlier environment restriction

The first, restricted session could not download `org.jetbrains.kotlin:kotlin-build-tools-impl:2.2.10`, so the initial offline build failed. This was resolved when normal repository access became available. The current build and device results are recorded above.
