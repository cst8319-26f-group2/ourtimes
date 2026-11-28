# System Architecture (v2) — Assignment 3

*Completed by Ibrahim Ozbekler*

![Architecture v2](diagrams/architecture-v2.png)

## Overview

OurTimes is a single-Activity Android application written in Java and organized as a layered
Model-View-ViewModel (MVVM) architecture with a Repository, following Google's recommended app
architecture (Android Developers, 2026a). Each layer depends only on the layer below it, which
keeps the user interface independent of how memories are stored. Version 2 of the diagram replaces
the generic categories used in Assignment 2 with the actual classes in our codebase and marks each
component as implemented, in progress, or deferred to Assignment 4.

1. **Presentation layer.** `MainActivity` hosts a `NavHostFragment` that swaps between fragments
   defined in `nav_graph.xml`. `GalleryFragment` displays memories in a two-column `RecyclerView`
   grid, and `EditMemoryFragment` (in progress) will handle both adding and editing a memory.
2. **Presentation logic.** `MemoryViewModel` is scoped to the Activity so that the Gallery and Edit
   screens share one instance. It survives configuration changes such as rotation and exposes UI
   state as `LiveData`: the list of memories, error messages, and the id of the last saved memory.
3. **Data / business layer.** `MemoryRepository` is the single source of truth. Before any write it
   applies the rules in `MemoryValidator`, then runs the write on a background executor and
   delivers the result back on the main thread.
4. **Persistence layer.** Room provides compile-time-checked SQL through `MemoryDao`. The
   `AppDatabase` singleton stores three entities in an on-device SQLite file (Android Developers, 2026b).

## Design decisions and justification

| Decision | Alternatives considered | Why we chose it | Trade-off |
|---|---|---|---|
| MVVM + Repository | MVC, MVP | Recommended by Google; ViewModel survives rotation; layers can be tested separately | More classes than a simple MVC app |
| Room over SQLite | Raw `SQLiteOpenHelper`, Firebase | SQL is checked at compile time; less boilerplate; works fully offline; free | Schema changes need migrations |
| Local-only storage | Cloud database with accounts | Memories are personal, so privacy is better; works offline; no hosting cost | No sync or backup between devices |
| Store photo URIs, not copies | Copy photos into app storage | Saves disk space; photos already exist on the device | A photo deleted from the gallery leaves a broken link (to be handled in A4) |
| Background executor for writes | Writing on the main thread | Room blocks main-thread queries because they freeze the UI | Results arrive asynchronously through callbacks |
| `LiveData` for reads | Manual refresh after each write | The gallery updates by itself whenever the table changes | Values are tied to the Android lifecycle |

## Changes since Assignment 2

| Change | Reason |
|---|---|
| `Photo` table replaced by `AttachmentEntity` + `MemoryAttachmentCrossRefEntity` (many-to-many) | More future-proof: the same attachment model can later support video or audio, and one file can belong to several memories |
| `Location` table folded into a `location` text field on `MemoryEntity` | A separate table added joins without benefit for the MVP. It may return in A4 if we group coordinates into places for filtering |
| `User` table and Jetpack Credential Manager deferred | Credential Manager needs API 34, but our minSdk is 24 so more devices can run the app. A single-device local app does not need accounts yet |
| `MemoryValidator` and a background executor added | Gives one place to enforce business rules and keeps database work off the UI thread |

## Technology stack by layer

| Layer | Technologies |
|---|---|
| Presentation | XML layouts, ViewBinding, Material Components, RecyclerView, Navigation 2.10 |
| Presentation logic | Jetpack Lifecycle 2.10 (ViewModel, LiveData) |
| Data / business | Plain Java 11, `java.util.concurrent` |
| Persistence | Jetpack Room 2.8.5, SQLite |
| Build & delivery | Gradle (Kotlin DSL), GitHub Actions, Android Studio |
| Testing | JUnit 4 (JVM), AndroidX Test with an in-memory Room database |

## Data flow: saving a memory

![Sequence diagram: save memory](diagrams/sequence-save-memory.png)

When the user taps Save, the Edit screen calls `MemoryViewModel.save()`. The repository validates
the memory first. Invalid input returns a message such as "Title is required" without touching the
database. Valid input is inserted on a background thread. Room then notices that the `memory` table
changed and re-emits the `LiveData` list, so the gallery shows the new memory without any manual
refresh.

## Error handling

- **Invalid input:** rejected by `MemoryValidator` before it reaches the database and shown to the
  user through the ViewModel's `errorMessage`.
- **Database failures:** caught in `MemoryRepository`, logged, and turned into user-friendly messages
  instead of crashing the app.
- **Missing navigation host:** `MainActivity` shows a message and closes cleanly.
- **Media permission denied (A4):** the gallery shows an explanation with a link to Settings.

## Test strategy

- **Unit tests (JVM):** `MemoryValidatorTest` covers the business rules and boundaries, and
  `MemoryGalleryItemTest` covers the mapping from database rows to grid items.
- **Instrumented tests:** `MemoryDaoTest` runs insert, update, delete and sort order against an
  in-memory Room database on an emulator (Android Developers, 2026c).
- **Continuous integration:** GitHub Actions builds the app, runs the unit tests and compiles the
  instrumented tests on every push and pull request.
- **Manual testing:** each feature is checked on a Pixel 7 emulator before merging.

## Rollout procedure

1. Work happens on feature branches (`feat/...`) and is merged into `main` through a pull request.
2. CI must pass and a teammate reviews the pull request before merging.
3. Every CI run publishes a debug APK as a downloadable artifact, so anyone can install the latest build.
4. For Assignment 4, sample-data seeding is switched off and a signed release build is produced.

## Definition of Done

A task is done when:

- the code is merged into `main` through a reviewed pull request;
- the CI build and unit tests pass;
- new business logic has unit tests;
- the feature works on the Pixel 7 emulator;
- affected diagrams and the README are updated.

## References

Android Developers. (2026a). *Guide to app architecture*. Google. https://developer.android.com/topic/architecture

Android Developers. (2026b). *Save data in a local database using Room*. Google. https://developer.android.com/training/data-storage/room

Android Developers. (2026c). *Test and debug your database*. Google. https://developer.android.com/training/data-storage/room/testing-db

GitHub. (2026). *GitHub Actions documentation*. https://docs.github.com/actions
