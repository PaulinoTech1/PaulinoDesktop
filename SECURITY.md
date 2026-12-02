# Security

The manifest requests no permissions. It declares a resizable activity and intent-scoped visibility for launchable apps. It does not request `QUERY_ALL_PACKAGES`, replace Home, use privileged APIs, request root, install an accessibility service, or transmit data. Favorites, workspace profiles, and theme mode stay in local Preferences DataStore. `allowBackup` is disabled. Shortcuts are handled inside this activity and are not a global keylogger.
