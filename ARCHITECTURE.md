# Architecture

Current application: one resizable `MainActivity` with a Compose application catalog. `LauncherApps` discovers launchable activities across accessible profiles off the UI thread and starts the selected activity. A package-change callback and activity start refresh the catalog. Search uses an in-memory index and does not query packages per keystroke. Android supplies window management. No service, overlay, launcher replacement, or secondary home has been introduced.

The UI uses the current Compose width constraint to switch the header to a stacked layout below 480 dp. Key handling is scoped to this activity. The selected row is highlighted and scrolled into view. No global shortcut or system taskbar integration is claimed.

When Paulino Desktop runs on a secondary display, application launches pass the activity's current display ID through `ActivityOptions.setLaunchDisplayId()`. If Android rejects that request, the launcher retries without a display request and tells the user. Android decides whether to honor the request and may reuse an app's existing task on another display.

Favorites are stored locally with Preferences DataStore. The stored ordered keys identify user-profile and launcher component pairs. Available favorites appear before the rest of the alphabetic catalog when no search is active. Search results retain label ranking. DataStore updates are asynchronous and the UI observes the resulting Flow.

The manifest declares visibility for activities with `ACTION_MAIN` and `CATEGORY_LAUNCHER`. It does not request `QUERY_ALL_PACKAGES`.

Command palette results are an in-memory list of commands, workspace activations, and launchable apps, filtered with the same search helper. Workspace profiles and the theme mode are stored in separate Preferences DataStore files. Ctrl+Space, Ctrl+Shift+W, and Ctrl+1 through Ctrl+3 are handled in `dispatchKeyEvent` and are consumed only while this activity receives the event. Keyboard movement uses the same favorite-first list the UI shows. The app does not declare `SECONDARY_HOME` and does not replace the system launcher.
