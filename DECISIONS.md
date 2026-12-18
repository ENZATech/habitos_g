# HabitOS Decisions Log

- **Package name:** Used lowercase `com.enzatech.habitos` instead of `com.enzatech.HabitOS` to follow Android/Kotlin package naming conventions and avoid case-sensitivity issues on Linux CI runners.
- **Launcher icon:** Wired the user's custom HabitOS adaptive vector drawables (`ic_launcher_background.xml` and `ic_launcher_foreground.xml`) directly in Phase 0 instead of a temporary placeholder.
- **Compose BOM & AndroidX versions:** Pinned Compose BOM `2026.06.01`, `core-ktx 1.17.0`, and `activity-compose 1.12.4` because newer releases bump minimum requirements to `compileSdk 37` and AGP 9.x, whereas v1 is fixed on AGP `8.13.2` and `compileSdk 36`.