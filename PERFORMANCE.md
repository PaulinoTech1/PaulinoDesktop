# Performance

The aim is to keep every feature and use as little CPU, memory, and battery as practical. These are the changes made so far and what was measured.

## Changes

- **App catalog reload.** Every return to the foreground used to rebuild the whole catalog and decode every icon again. The catalog now keeps each app, label, and icon in a cache keyed by the app's component, user profile, and the modified time of its APK. A return to the foreground lists the apps again but decodes icons only for new or updated apps. Entries for removed apps are dropped. The app list is replaced only when it really changed, so an unchanged catalog does not recompose the screen. The loading indicator shows only while the list is empty.
- **Icon size.** Icons are decoded at 96 px, or 72 px when Android reports a low-RAM device or the app heap limit is under 192 MB.
- **Clock.** The top bar and desktop clock ticked every 15 seconds and replaced its state each time. It now ticks at the start of each minute and keeps the value truncated to the minute.
- **Background work.** The clock and the battery and network status ticks now pause while the app is not visible (between `onStop` and `onStart`). Before, they kept running in the background. The status poll runs every 30 seconds instead of every 15.
- **Gemini Nano.** It does no work until you turn it on in Settings (see README.md).
- **Already in place and checked.** Display, clipboard, and launcher callbacks are registered in `onStart` and removed in `onStop`. Icon decoding runs off the main thread. The coroutine scope is cancelled in `onDestroy`. There are no continuous animations.

## Measured

- Debug APK size: 39,226,406 bytes before this pass, 39,272,034 bytes after (45,628 bytes larger). The increase is new code for screen mirroring and the device section. This pass made no size reduction. Release minification is not enabled and was not measured.
- Unit tests: 53 pass. They cover the clock interval, the icon size rule, the layout rules for screen mirroring, and the device formatting.

## Not measured

No startup, frame-time, search-latency, memory, or battery measurements have been collected, so no performance claims are made. The catalog cache has not been profiled on a phone.