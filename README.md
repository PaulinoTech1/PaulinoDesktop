# Paulino Desktop

Native Android desktop workspace for Google Desktop Mode. The app lists and launches apps, pins favorites, remembers recent launches, and keeps workspace groups on the device. A wide window uses an icon grid and a favorite strip. Ctrl+Space opens the command palette. Ctrl+1, Ctrl+2, and Ctrl+3 launch the workspaces you assign. Search prefers favorites and name prefixes, and a one-letter typo can still find an app name. With a hardware keyboard connected, typing does not open the on-screen keyboard.

On-device Gemini Nano, which runs on the Tensor TPU, is an optional feature. It is off until you turn on On-device AI (Gemini Nano) in Settings. Turned on, it lets the command palette act on a typed sentence and lets the desktop suggest a workspace. Turned off, the app does not check, download, or call the model, and shows no Gemini Nano status. App search, the app grid, the dock, workspaces, and the session tools all work fully without it.

Paulino Desktop aims to be hardware-agnostic. It declares no required device features, does not check the device maker or model, and does not need Google hardware. External-display support is a core capability and is not optional. Google-specific on-device AI (Gemini Nano on the Tensor TPU) is an optional trait that stays off until you turn it on.

The independent project lives at `C:\Users\dalex\AndroidStudioProjects\PaulinoDesktop`. It does not modify Pixel Sentinel or Pixel Desktop+. An earlier staging copy remains in `Paulino_Desktop`.

See [BUILD.md](BUILD.md) and [TEST_REPORT.md](TEST_REPORT.md) for the observed build and device results.
