# Widget Studio
Android widget editor prototype. Default size 4x1 (launcher grid may vary).
Open Widget Studio, create a text, clock or weather widget, customize title and colors, then request pinning to the home screen. Each placed widget has independent settings. Tap a widget to edit it. Weather uses Open-Meteo and requires internet; updates are scheduled subject to Android battery restrictions. Coordinates default to Tehran. Clock uses Android TextClock.
The launcher must support widget pinning; alternatively add Widget Studio from the system widget picker.
This is an initial implementation, not a full arbitrary-layout editor. Device testing is required.
Build: JDK 17, Android SDK 34, Gradle 8.7. Workflow: .github/workflows/tehran-widget-apk.yml.
