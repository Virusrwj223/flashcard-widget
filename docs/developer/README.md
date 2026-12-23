# Developer guide

## Build

Use JDK 17 and Android SDK 36. Open the project root in Android Studio and sync Gradle. For command-line setup, copy [local.properties.example](../../local.properties.example) to `local.properties` and set `sdk.dir`.

| Task | Windows PowerShell | macOS / Linux |
| --- | --- | --- |
| Build debug APK | `.\gradlew.bat assembleDebug` | `sh gradlew assembleDebug` |
| Install on a USB debugging device | `.\gradlew.bat installDebug` | `sh gradlew installDebug` |

The APK is in `app/build/outputs/apk/debug/`.

## Optional Gemini import

Copy [gemini.properties.example](../../gemini.properties.example) to `gemini.properties` in the project root. Set `GEMINI_API_KEY` using [Google AI Studio](https://aistudio.google.com/apikey) and rebuild.

**Keep configured APKs private.** The build embeds the key. For public releases, build without a key or move Gemini calls to a backend.

## Code and checks

Under [the app package](../../app/src/main/java/com/example/hanziwallpaper/), `ui/` handles Compose screens, `data/` handles local storage, imports and duplicate matching, and `wallpaper/` renders cards.

Run the offline checks from the project root with Kotlin and Java on your PATH. In PowerShell use

```powershell
$d = "app/src/main/java/com/example/hanziwallpaper/data"
kotlinc "$d/LanguageInfo.kt" "$d/WordEntry.kt" "$d/CardChanges.kt" "$d/VocabularyRow.kt" checks/ImportChecks.kt -include-runtime -d "$env:TEMP/import-checks.jar"
java -jar "$env:TEMP/import-checks.jar"
```

Before pushing, review `git status --short` and `git diff --cached --stat`. Commit the example files and keep credentials, signing keys and build artifacts local.
