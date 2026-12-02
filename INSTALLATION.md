# Installation

The debug APK was installed on the connected Pixel 10 Pro XL over USB during the first device test and through paired Wi-Fi ADB while the external monitor was connected. To repeat, build first and use Android Studio or `adb -s <device serial> install -r app/build/outputs/apk/debug/app-debug.apk`. Check `adb devices -l` to select the active transport. Keep device security protections enabled.
