# Keep AccessibilityService and overlay entry points intact under R8
-keep class com.paulinotech.paulinocompanion.GlobalShortcutService { *; }
-keep class com.paulinotech.paulinocompanion.QuickDockService { *; }
-keep class com.paulinotech.paulinocompanion.TouchpadActivity { *; }
