# Tehran Weather Widget

Android app in apps/tehran-widget. Build workflow: .github/workflows/tehran-widget-apk.yml.
Select branch tehran-weather-widget in GitHub Actions, or inspect the push run.
Download the TehranWidget-apk artifact from a successful run, unzip and install app-debug.apk.
Long press home screen > Widgets > Tehran Weather. Tap widget to refresh. Open app for settings.

Weather data: Open-Meteo (Tehran). Internet required for fresh data.
Animation uses ten rendered frames; launcher support varies. Updates may be delayed by battery saving.
Android 10+; build uses JDK 17, Gradle 8.7, Android SDK 34.
Test on device: widget placement, transparency, animation, refresh, periodic update, reboot, offline behavior.
Build success does not establish device compatibility.
