# Pop Cal

Minimal, offline-first Nothing-OS-inspired **Calendar & Days Count** Android widget + companion app.

![Pop Cal widget preview](res/drawable/widget_preview.png)

## Features
- **4×2 resizable home screen widget** pairing a dot-matrix days countdown (or live `TextClock` + days pill, or year-left view) with a crisp monthly calendar grid and zero clipping.
- **Interactive month browsing** right on the widget (`<` / `>` chevrons; tap the month name to jump back to today).
- **Multiple countdowns** with yearly repeat (birthdays/anniversaries, Feb 29 safe) and event markers directly on the calendar grid.
- **Instant customization**: Days Count / Clock + Days / Year mode, Black / Charcoal / Light surface, Red / Amber / Mint / Mono accent, Monday or Sunday week start, dim past days toggle.
- **Zero internet permission, zero third-party dependencies** (pure Java, `aapt2` + `javac` + `d8` + `zipalign` + `apksigner`).

## Build
```bash
bash build.sh
```
Outputs `PopCal-v1.0.0.apk` (Android 8.0+ / API 26–35).

## Self-Check
```bash
mkdir -p build/tests
javac -d build/tests src/com/copwithai/popcal/CountEvent.java src/com/copwithai/popcal/DateMath.java src/com/copwithai/popcal/DotFont.java tests/SelfCheck.java
java -cp build/tests com.copwithai.popcal.SelfCheck
```
