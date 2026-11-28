# OurTimes

CST8319 — Assignment 3 (Demo 3), Group 2

## Overview
OurTimes is an Android application for creating, viewing, editing and deleting personal memories. Users can save notes, photos, dates, times, locations and star ratings. Memory records are stored using Room (SQLite), and photos are saved in internal application storage.

## Technologies

Component	Technology

IDE:	Android Studio

Application language:	Java 11 source compatibility

User interface:	XML layouts, Android Views and Material components

Architecture:	Model–View–ViewModel (MVVM) with Repository

Database:	Android Room 2.7.2 / SQLite

UI state and observation:	ViewModel and LiveData 2.9.2

Memory list:	RecyclerView 1.4.0

Navigation:	Android Navigation 2.9.3

Photo selection:	Android Photo Picker

Build configuration:	Gradle Kotlin DSL

Minimum SDK:	API 24 (Android 7.0)

Target SDK:	API 36

Test device:	Pixel 7 Android emulator

Application ID:	com.example.ourtimes


## Architecture and diagrams
The updated architecture diagram (v2), the "save memory" sequence diagram and the design justification are in [docs/architecture.md](docs/architecture.md). Diagram sources are in `docs/diagrams/src/` (HTML and Mermaid). Use case and activity diagrams are in `UML/`.

## Code structure
```
app/src/main/java/com/grouptwo/ourtimes/
├── MainActivity.java            Single Activity, hosts the Navigation graph
├── ui/gallery/                  GalleryFragment, grid adapter and view holder
├── ui/viewmodel/                MemoryViewModel (UI state, LiveData)
└── data/
    ├── AppDatabase.java         Room database singleton + background executor
    ├── MemoryValidator.java     Business rules for a memory
    ├── SampleData.java          Seed data for a fresh install
    ├── dao/MemoryDao.java       SQL queries (Room)
    ├── entity/                  Room entities (tables)
    └── repository/              MemoryRepository (single source of truth)
```

## Testing and CI
- Unit tests: `./gradlew testDebugUnitTest`
- Instrumented tests (needs an emulator): `./gradlew connectedDebugAndroidTest`
- GitHub Actions (`.github/workflows/android-ci.yml`) builds the app and runs the unit tests on every push and pull request. The debug APK can be downloaded from the run's **Artifacts** section.
