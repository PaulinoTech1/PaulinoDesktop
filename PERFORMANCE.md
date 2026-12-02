# Performance

The aim is to keep every feature and use as little CPU, memory, and battery as practical. These are the changes made so far and what was measured.

## Changes

- **App catalog reload.** Every return to the foreground used to rebuild the whole catalog and decode every icon again. The catalog now keeps each app, label, and icon in a cache keyed by the app's component, user profile, and the modified time of its APK. A return to the foreground lists the apps again but decodes icons only for new or updated apps. Entries for removed apps are dropped. The app list is replaced only when it really changed, so an unchanged catalog does not recompose the screen. The loading indicator shows only while the list is empty.
- **Icon size.** Icons are decoded at a size set by the hardware tier (48, 72, or 96 px). See Hardware tiers below.
- **Clock.** The top bar and desktop clock ticked every 15 seconds and replaced its state each time. It now ticks at the start of each minute and keeps the value truncated to the minute.
- **Background work.** The clock and the battery and network status ticks now pause while the app is not visible (between `onStop` and `onStart`). Before, they kept running in the background. The status poll interval is set by the hardware tier, 30 to 60 seconds instead of every 15.
- **Gemini Nano.** It does no work until you turn it on in Settings (see README.md).
- **Already in place and checked.** Display, clipboard, and launcher callbacks are registered in `onStart` and removed in `onStop`. Icon decoding runs off the main thread. The coroutine scope is cancelled in `onDestroy`. There are no continuous animations.

## Hardware tiers

The app sorts the phone into one of four tiers from specs it reads locally, and the tier sets a resource budget. The tiers are this app's own and are not official Android or vendor device classes. They use total RAM, the low-RAM flag, and CPU core count only. They never use the maker, brand, or model name, so a phone from any maker lands in the same tier as another phone with the same specs. All sizes are in GiB (1 GiB = 1,073,741,824 bytes). Android reports total RAM a little under the marketing figure because some memory is reserved, so a phone sold as 6 GB can read about 5.5 GiB and fall in Moderate. The override in Settings covers that case.

Every feature is available on every tier. A tier changes only what the app spends.

| Tier | Detected when | Icon size | Status poll | Clipboard history | Gemini Nano |
| --- | --- | --- | --- | --- | --- |
| Minimum | Low-RAM device, or total RAM under 4 GiB, or 4 or fewer cores | 48 px | 60 s | 4 entries | Off by default. Settings notes it is not recommended. You can still turn it on. |
| Moderate | Total RAM 4 GiB to under 6 GiB (also used when RAM reads as unknown) | 72 px | 45 s | 6 entries | Off by default, you choose |
| Older flagship | Total RAM 6 GiB to under 10 GiB | 96 px | 30 s | 8 entries | Off by default, you choose |
| Modern flagship | Total RAM 10 GiB or more | 96 px | 30 s | 8 entries | Off by default, you choose |

Rules are checked in this order: low-RAM flag, then 4 or fewer cores, then unknown RAM (Moderate), then the RAM bands. Android version and the app heap limit are shown in Settings but do not change the tier.

Settings, under This device, shows the detected tier with its reason, for example "Moderate: 5.5 GiB RAM, 8 cores". A Hardware tier row lets you pick Auto or one of the four tiers. The pick is saved on the phone and its budget is applied at once. The default is Auto.

## Measured

- Debug APK size: 39,226,406 bytes before the screen mirroring and device-section pass, 39,272,034 bytes after it, and 39,297,978 bytes after the hardware tiers (25,944 bytes more than the previous build). The increases are new code. No pass has reduced size. Release minification is not enabled and was not measured.
- Unit tests: 62 pass. They cover the clock interval, the tier rules and their boundaries, the tier budgets and override, the layout rules for screen mirroring, and the device formatting.

## Not measured

No startup, frame-time, search-latency, memory, or battery measurements have been collected, so no performance claims are made. The catalog cache has not been profiled on a phone.