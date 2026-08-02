# Hanzi Wallpaper

A native Android live wallpaper that turns your own Chinese vocabulary list into passive flashcards.

## Behaviour

- Add, edit, delete, enable, or disable custom words in the companion app.
- The wallpaper initially shows only the Chinese word.
- Tap the card to reveal its pinyin and English meaning.
- Leave the Home Screen and return to receive the next shuffled word.
- Swiping between Home Screen pages also advances when the launcher reports wallpaper offsets.
- Locking and unlocking normally advances the card when the wallpaper becomes hidden and visible again.

The app uses a shuffle bag rather than independent random selection. Every active word appears once before the list is reshuffled, and consecutive duplicates are avoided when possible.

## Project structure

```text
app/src/main/java/com/example/hanziwallpaper/
├── MainActivity.kt                       Opens the editor and wallpaper picker
├── data/
│   ├── WordEntry.kt                      Vocabulary data model
│   └── WordRepository.kt                 JSON persistence in SharedPreferences
├── ui/
│   └── VocabularyEditorApp.kt            Jetpack Compose editor UI
└── wallpaper/
    └── VocabularyWallpaperService.kt     Canvas rendering and interactions
```

## Requirements

- Current stable Android Studio
- Android SDK Platform 36
- A phone running Android 8.0 / API 26 or newer
- JDK 17; Android Studio's embedded JDK is suitable

The project uses:

- Android Gradle Plugin 8.13.2
- Gradle 8.13
- Kotlin 2.3.21
- Compose BOM 2026.06.00

## Open and build in Android Studio

1. Extract the project ZIP.
2. Open Android Studio.
3. Select **Open** and choose the `HanziWallpaper` folder.
4. Let Gradle sync finish.
5. If prompted, install **Android SDK Platform 36**.
6. Build with **Build > Make Project**.

The project intentionally avoids Room, KSP, networking, and accounts. The custom list is stored locally as JSON, which keeps the first build simple and makes changes immediately visible to the wallpaper service.

## Run on a physical Android phone

### Enable USB debugging

1. Open **Settings > About phone**.
2. Tap **Build number** seven times.
3. Open **Developer options**.
4. Enable **USB debugging**.
5. Connect the phone to the computer using a data-capable USB cable.
6. Accept the RSA debugging prompt on the phone.

### Install from Android Studio

1. Select the phone in Android Studio's device selector.
2. Press **Run ▶**.
3. Android Studio builds and installs the debug app.

### Install from the command line

On macOS or Linux:

```bash
./gradlew assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

The APK is created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

With the phone connected and `adb` available:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Activate and test the wallpaper

1. Open **Hanzi Wallpaper**.
2. Add or edit your words.
3. Keep at least one word enabled.
4. Press **Set live wallpaper**.
5. Select **Hanzi Recall** and apply it to the Home Screen, or to both Home and Lock Screens if your device offers that option.
6. Return to the Home Screen.
7. Tap the large card in an empty area to reveal pinyin and meaning.
8. Open another app and return; a different shuffled word should appear hidden.
9. Lock and unlock the phone; on most devices, the next word appears.
10. Swipe between launcher pages; launchers that expose wallpaper offsets will advance the word.

## Device-dependent limitations

Android exposes wallpaper visibility, touch, and offset callbacks, but launchers and manufacturers may handle them differently:

- Taps over app icons can be consumed by the launcher. Keep the card in an empty area of the Home Screen.
- Some launchers do not report page-offset changes, so swiping pages may not advance.
- Some phones use different Home and Lock Screen wallpaper engines.
- A manufacturer may keep the wallpaper marked visible while showing certain system overlays.

The reliable baseline is: open another app, then return to the Home Screen.

## Changing the package name

The current package is:

```text
com.example.hanziwallpaper
```

Before publishing, replace it in:

- `app/build.gradle.kts`
- the Kotlin directory path
- every Kotlin `package` declaration

Android Studio's **Refactor > Rename** can perform this safely.

## Suggested next improvements

- CSV import and export
- User-adjustable card position and colours
- Optional audio playback after reveal
- Familiarity ratings and spaced repetition
- Traditional Chinese field
- Backup and restore
