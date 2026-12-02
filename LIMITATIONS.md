# Limitations

- The current APK is a debug build. Release validation has not been done.
- The active project is `PaulinoDesktop`. `Paulino_Desktop` is an older staging copy.
- Some profiles or apps can stay hidden because the manifest does not request `QUERY_ALL_PACKAGES`.
- The external display was used at 1920 x 1080. A narrow window stays a list. A window at least 720 dp wide uses an icon grid. Disconnecting and reconnecting the monitor has not been tried. Search text and the highlighted row are saved if Android recreates the activity.
- Shortcuts work only inside this window, and only after Android has focused that display. They are not global.
- Physical Ctrl+Space, mouse use, and Up, Down, and Enter were confirmed. Monitor disconnect remains unverified.
- With a hardware keyboard connected, catalog and palette typing no longer opens the on-screen keyboard. A phone without a hardware keyboard still uses the normal text field and soft keyboard.
- `ActivityOptions.setLaunchDisplayId()` is a request. Android can leave an existing task on another display.
- Favorites can be reordered from the row menu or by holding and dragging them in the wide-window strip. Rows highlight under the pointer. There is no tooltip.
- Android, not this app, owns window decorations, the taskbar, resizing, and system shortcut policy.
