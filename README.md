# OurTimes

[![Android CI](https://github.com/cst8319-26f-group2/ourtimes/actions/workflows/android-ci.yml/badge.svg)](https://github.com/cst8319-26f-group2/ourtimes/actions/workflows/android-ci.yml)

**OurTimes** is an offline Android app for keeping a personal journal of memories. Each memory has a
title, notes, a date, a location, a 1–5 star rating and an optional photo from the device's gallery.
All data stays on the phone: there is no account, server or internet connection involved.

*· CST8319 Software Development Project · Group 2 · Final build (Assignment 4)*

---

## Contents

1. [Team](#1-team)
2. [Features](#2-features)
3. [Install and run the app (end users)](#3-install-and-run-the-app-end-users)
4. [Using OurTimes](#4-using-ourtimes)
5. [Development environment setup](#5-development-environment-setup)
6. [Build, test and release](#6-build-test-and-release)
7. [Configuration](#7-configuration)
8. [Project structure](#8-project-structure)
9. [Architecture and technology stack](#9-architecture-and-technology-stack)
10. [Data storage and privacy](#10-data-storage-and-privacy)
11. [Troubleshooting](#11-troubleshooting)
12. [Version control and workflow](#12-version-control-and-workflow)

---

## 1. Team
- Julong Cheng - 041052505
- Dimitrios Kallikragas - 041017065
- Marcus Moquin - 041001118
- Ibrahim Ozbekler - 041188109
- Tehgan Porter - 041075007

## 2. Features

### Implemented (MVP)

| Feature | Details |
|---|---|
| Memory gallery | Two-column scrollable grid of memory cards (photo thumbnail, title, date, location, star rating), newest first |
| Create a memory | **+** button opens the edit screen |
| View a memory | Tap a card to open the detail screen with the full photo, notes, date, location and rating |
| Edit a memory | Detail screen → **⋮** → **Edit** |
| Delete a memory | Detail screen → **⋮** → **Delete** |
| Date picker | Tap the date on the edit screen to choose when the memory happened |
| Star rating | 1–5 stars using a rating bar |
| Photo attachment | Tap the image on the edit screen to choose a photo from the device gallery. The app stores a reference to the photo (MediaStore URI), not a copy |
| Input validation | Title required (max 100 characters), rating 1–5, date required, notes max 2000 characters, location max 200 characters |
| Photo permission handling | Asks for photo access on first launch. If access is denied, a banner explains why it is needed and links to the app's settings. Photos fall back to a placeholder instead of crashing |
| Offline persistence | Memories are saved in an on-device Room (SQLite) database and survive app restarts and screen rotation |
| Database migration | Databases from the Assignment 3 build (schema v1) upgrade automatically to v2 without losing memories |
| Search | Users can search by inputting a query in the top edit box in the gallery view. It will return memories where the title, description, or location has a match with the query. |
| Filter | Users are able to filter memories by Rating by clicking on the Filter icon in the search bar and selecting the ratings they want to filter. Individual ratings can be removed from filter by clicking the **x** next to the rating beneath the search bar. |

### Not in this release

These items were in our requirements document but did not make the final build:

| Feature | Status |
|---|---|
| Several photos per memory | One photo per memory. The planned many-to-many attachment table was simplified to a single `attachment_uri` column |
| Map / GPS location | Location is a free-text field |
| Sign-in (Jetpack Credential Manager) | Not implemented. It requires Android 14, while the app supports Android 7.0 and up, and a single-device offline app does not need an account |

---

## 3. Install and run the app (end users)

### Requirements

- An Android phone, tablet or emulator running **Android 7.0 (API 24) or newer**

### Option A: Install the APK (recommended)

1. Get the APK in one of these ways:
   - If a release has been published, download the APK from the project's
     **[Releases page](https://github.com/cst8319-26f-group2/ourtimes/releases)**.
   - Otherwise, open the **[Actions tab](https://github.com/cst8319-26f-group2/ourtimes/actions/workflows/android-ci.yml?query=branch%3Amain+is%3Asuccess)**
     (sign in to GitHub), open the latest green run on `main`, download the **ourtimes-debug-apk** artifact and unzip it.
     You will get `app-debug.apk`. (Artifacts are kept for 14 days after each run.)
2. Copy the APK to your Android device and open it. Android will ask you to allow installs from this source.
   Tap **Settings**, turn on **Allow from this source**, then go back.
3. Tap **Install**, then **Open**.
4. On first launch, OurTimes asks for permission to read your photos. Tap **Allow** so you can attach photos to memories.
   (You can still use the app without it; photos will show a placeholder.)

> **Why the warning?** The APK is distributed outside the Google Play Store, so Android shows its standard
> "unknown app" prompt. The app has no internet permission and keeps all data on your device.

### Option B: Install from a computer with ADB

If you have the Android SDK platform-tools installed and USB debugging enabled on the phone:

```bash
adb install app-debug.apk
```

### Option C: Run on an emulator (no Android phone)

1. Install [Android Studio](https://developer.android.com/studio) and open **Device Manager**.
2. Create a virtual device (for example a **Pixel 7**) with any system image from **API 24 or newer**, then start it.
3. Drag the APK file onto the emulator window to install it.

### Uninstall

Long-press the OurTimes icon → **Uninstall**. This deletes all memories stored by the app. Your photos are not affected,
because OurTimes only references them.

---

## 4. Using OurTimes

| To… | Do this |
|---|---|
| Add a memory | Tap **+** in the bottom-right corner, fill in the fields, then **⋮** → **Save** |
| Attach a photo | On the edit screen, tap the image area and pick a photo |
| Change the date | On the edit screen, tap the date |
| Discard changes | **⋮** → **Cancel** |
| Open a memory | Tap its card in the gallery |
| Edit or delete | Open the memory, then **⋮** → **Edit** or **Delete** |
| Fix missing photos | If the gallery shows a banner about photo access, tap its settings button and allow **Photos and videos** (or **Storage** on older Android) |

A fresh install starts with six sample memories so the gallery is not empty. They can be edited or deleted like any
other memory (see [Configuration](#6-configuration) to turn them off).

---

## 5. Development environment setup

### Prerequisites

| Tool | Version | Notes |
|---|---|---|
| Android Studio | Latest stable | Must support **Android Gradle Plugin 9.5.1** (Android Studio will ask to update otherwise) |
| Android SDK Platform | **API 37** (`compileSdk 37`) | Install from Android Studio → **Settings → Languages & Frameworks → Android SDK** |
| JDK | **25** for the Gradle daemon | Downloaded automatically by Gradle on first sync via the Foojay toolchain resolver. No manual install needed |
| Git | Any recent version | macOS: `xcode-select --install`. Windows: [git-scm.com](https://git-scm.com) |
| Emulator or device | Android 7.0 (API 24)+ | We tested on a Pixel 7 emulator and an Android 7.0 (API 24) emulator |

Gradle **9.6.0** comes with the project through the Gradle wrapper (`gradlew`), so it does not need to be installed separately.

### Get the code

```bash
git clone https://github.com/cst8319-26f-group2/ourtimes.git
cd ourtimes
```

### Open and run in Android Studio

1. **File → Open** and select the `ourtimes` folder (the one that contains `settings.gradle.kts`).
2. Wait for **Gradle Sync** to finish. The first sync downloads Gradle 9.6.0, JDK 25 and all dependencies, which can take several minutes.
   Android Studio creates `local.properties` with your SDK path automatically.
3. If prompted, install any missing SDK components (usually **Android SDK Platform 37**).
4. Create or start an emulator in **Device Manager**, or connect a phone with USB debugging enabled.
5. Select the **app** run configuration and press **Run ▶** (Shift+F10 on Windows, Ctrl+R on macOS).

### Command line (without Android Studio)

You need the Android SDK installed and either the `ANDROID_HOME` environment variable set or a `local.properties` file in the project root:

```properties
sdk.dir=/Users/<you>/Library/Android/sdk
```

Then:

```bash
./gradlew assembleDebug     # build app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug      # build and install on the connected device/emulator
```

On Windows use `gradlew.bat` instead of `./gradlew`.

### Dependencies

All dependencies are resolved by Gradle from Google's Maven repository and Maven Central. Nothing has to be installed by hand.
Versions are pinned in `gradle/libs.versions.toml` and `app/build.gradle.kts` (see [section 8](#8-architecture-and-technology-stack)).
**Please don't bump them without testing**: newer versions have broken the build before.

---

## 6. Build, test and release

| Task | Command | Output |
|---|---|---|
| Debug build | `./gradlew assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk` |
| Install on device | `./gradlew installDebug` | App installed on the connected device |
| Unit tests (JVM) | `./gradlew testDebugUnitTest` | `app/build/reports/tests/testDebugUnitTest/index.html` |
| Instrumented tests (needs a running emulator/device) | `./gradlew connectedDebugAndroidTest` | `app/build/reports/androidTests/connected/` |
| Release build (R8 optimized) | `./gradlew assembleRelease` | `app/build/outputs/apk/release/app-release-unsigned.apk` |

### Tests

- `MemoryValidatorTest`: business rules (required title, rating range, date, field lengths)
- `MemoryGalleryItemTest`: mapping from database rows to gallery items
- `MemoryDaoTest`: insert, update, delete and sort order against an in-memory Room database (instrumented)

### Continuous integration

[GitHub Actions](.github/workflows/android-ci.yml) runs on every push and pull request to `main`, `feat/**` and `fix/**`:
it builds the debug APK, runs the unit tests and compiles the instrumented tests.
The APK and the test report can be downloaded from each run's **Artifacts** section on the
[Actions tab](https://github.com/cst8319-26f-group2/ourtimes/actions).

### Publishing a release

The release build is not signed, so Android will not install it as-is. Releases are published with the debug-signed APK:

1. Make sure the latest CI run on `main` is green.
2. Build it with `./gradlew assembleDebug` (or download `ourtimes-debug-apk` from that CI run) and rename it to `OurTimes-vX.Y.apk`.
3. On GitHub: **Releases → Draft a new release**, create a tag (e.g. `v1.0`), add release notes and attach the APK.

---

## 7. Configuration

OurTimes needs no API keys, accounts or environment variables. The settings developers may want to change:

| Setting | Location | Default | Purpose |
|---|---|---|---|
| `SEED_SAMPLE_DATA` | `data/AppDatabase.java` | `true` | Adds six sample memories when the database is first created. Set to `false` for a clean install |
| `MIN_RATING`, `MAX_RATING`, `MAX_*_LENGTH` | `data/MemoryValidator.java` | 1, 5, 100/2000/200 | Validation limits for memories |
| `DATE_FMT` | `Constants.java` | `MMM d, yyyy` | Date format shown in the app |
| `minSdk` / `targetSdk` / `compileSdk` | `app/build.gradle.kts` | 24 / 37 / 37 | Supported Android versions |
| `org.gradle.jvmargs` | `gradle.properties` | `-Xmx2048m` | Memory for the Gradle daemon. Raise it if builds run out of memory |

Changing the database schema (`MemoryEntity`) requires increasing `version` in `@Database` and adding a
`Migration`, like the existing `MIGRATION_1_2`. Otherwise existing installs will crash on upgrade.

---

## 8. Project structure

```
ourtimes/
├── app/
│   ├── build.gradle.kts                  App module: SDK levels, dependencies, build types
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml       Photo permissions, launcher activity
│       │   ├── java/com/grouptwo/ourtimes/
│       │   │   ├── MainActivity.java     Single Activity: navigation host, permission requests, system-bar insets
│       │   │   ├── Constants.java        Shared constants (date format)
│       │   │   ├── data/
│       │   │   │   ├── AppDatabase.java      Room database (v2), migration 1→2, background executor, sample seed
│       │   │   │   ├── MemoryValidator.java  Business rules for a memory
│       │   │   │   ├── SampleData.java       Sample memories for a fresh install
│       │   │   │   ├── dao/MemoryDao.java    SQL queries
│       │   │   │   ├── entity/MemoryEntity.java  The `memory` table
│       │   │   │   └── repository/MemoryRepository.java  Single source of truth; validation, threading, errors
│       │   │   └── ui/
│       │   │       ├── DetailEditBase.java   Shared base class for the detail and edit screens
│       │   │       ├── gallery/              GalleryFragment, MemoryGalleryItem, grid adapter and view holder
│       │   │       ├── detail/               DetailFragment (view, delete)
│       │   │       ├── edit/                 EditFragment (create, edit, photo picker, date picker)
│       │   │       └── viewmodel/            MemoryViewModel, PermissionViewModel
│       │   └── res/                      Layouts, navigation graph, menus, drawables, strings, themes
│       ├── test/                         JVM unit tests
│       └── androidTest/                  Instrumented tests (Room DAO)
├── docs/                                 Architecture write-up and diagrams
├── UML/                                  Use case, activity and entity-relationship diagrams
├── .github/workflows/android-ci.yml      CI pipeline
├── gradle/libs.versions.toml             Dependency versions
└── settings.gradle.kts                   Repositories, toolchain resolver, modules
```

---

## 9. Architecture and technology stack

OurTimes is a single-Activity app using **MVVM with a Repository**, following Google's
[Guide to app architecture](https://developer.android.com/topic/architecture):

```
Fragments (Gallery / Detail / Edit)  ──observe LiveData──▶  MemoryViewModel
                                                               │
                                                     MemoryRepository  (validation, background thread)
                                                               │
                                                     MemoryDao  →  Room  →  SQLite (ourtimes.db)
```

| Layer | Technology | Version |
|---|---|---|
| Language | Java (source/target compatibility 11) | — |
| UI | XML layouts, ViewBinding, Material Components, RecyclerView | Material 1.10.0, AppCompat 1.6.1, ConstraintLayout 2.1.4 |
| Navigation | Jetpack Navigation + Safe Args | 2.10.2 |
| UI state | Jetpack Lifecycle (ViewModel, LiveData) | 2.10.0 |
| Persistence | Jetpack Room on SQLite (schema version 2) | 2.8.5 |
| Build | Gradle (Kotlin DSL), Android Gradle Plugin | Gradle 9.6.0, AGP 9.5.1 |
| Android versions | minSdk / targetSdk / compileSdk | 24 / 37 / 37 |
| Testing | JUnit 4, AndroidX Test, Espresso | 4.13.2, 1.1.5, 3.5.1 |
| CI | GitHub Actions | — |

The full architecture diagram, the "save a memory" sequence diagram and the design decisions are in
[docs/architecture.md](docs/architecture.md). The current entity-relationship and use case diagrams are in [UML/](UML/).

---

## 10. Data storage and privacy

- Memories are stored in `ourtimes.db` in the app's private storage. Other apps cannot read it.
- Photos are **not copied**. OurTimes stores the photo's MediaStore URI and reads it when needed, so it uses almost no extra space.
  If a photo is deleted from the gallery, or photo access is revoked, the memory shows a placeholder image instead.
- The app does not request internet access and sends no data anywhere.
- Uninstalling the app deletes all memories.

---

## 11. Troubleshooting

| Problem | Fix |
|---|---|
| Gradle sync fails with a JDK / toolchain error | Check your internet connection (Gradle downloads JDK 25 on first sync), then **File → Sync Project with Gradle Files** |
| `Plugin 'org.gradle.toolchains.foojay-resolver-convention' was not found` | Usually a temporary network problem reaching the Gradle Plugin Portal. Sync again |
| `Failed to find target with hash string 'android-37'` | Install **Android SDK Platform 37** in the SDK Manager |
| `SDK location not found` (command line) | Set `ANDROID_HOME` or create `local.properties` with `sdk.dir=…` |
| "App not installed" when opening the APK | Uninstall any older OurTimes build first (a build signed with a different key cannot update it) |
| Photos show a placeholder | Photo access is off. Use the banner's settings button, or Android **Settings → Apps → OurTimes → Permissions** |
| Sample memories reappear | They are added whenever the database is created (fresh install or cleared storage). Set `SEED_SAMPLE_DATA = false` |
| The app crashes after changing `MemoryEntity` | Increase the database `version` and add a `Migration` (see [Configuration](#6-configuration)), or uninstall the app to start fresh |

---

## 12. Version control and workflow

- **Commit history:** <https://github.com/cst8319-26f-group2/ourtimes/commits/main>
- **Pull requests:** <https://github.com/cst8319-26f-group2/ourtimes/pulls?q=is%3Apr>
- Features are developed on branches (`feat/…`, `attachments`, `architecture`) and merged into `main` through pull requests.
- Commit messages describe the change and the reason (e.g. `feat(data): add MemoryRepository with input validation and error handling`).
- **Definition of Done:** merged through a reviewed pull request, CI green, new logic covered by tests,
  checked on an emulator, and documentation updated.


GitHub. (2026). *GitHub Actions documentation*. https://docs.github.com/actions
