# CampusPlanner

CampusPlanner is an offline Android app for students to organise assignments by module, keep track of deadlines and run a focus timer. Assignments and study-note photos are stored on the device.

## Features

- **Dashboard** shows pending, completed and overdue assignments, plus upcoming deadlines.
- **Assignments and modules** can be added, edited and deleted. Search for assignments by title, filter by module or completion status, and mark work complete. A module can be deleted once its assignments are moved or removed.
- **Deadline reminders** use WorkManager to notify you about incomplete assignments due today. Android controls when eligible work runs.
- **Study-note photos** can be taken from an assignment using the in-app CameraX preview and viewed again on the assignment detail screen.
- **Study environment** combines a focus timer with ambient-light advice and movement feedback on devices with the relevant sensors.
- **Interface** supports portrait and landscape layouts and follows the system light or dark theme.

## Run locally

1. Open this repository in Android Studio and sync Gradle. The build uses **Android SDK 37** and **JDK 25** for Gradle. The project includes the Gradle wrapper.
2. Select the `app` run configuration and an emulator or Android device running **Android 8.0 (API 26)** or newer. Click **Run**.
3. Create a module first, then add an assignment with a due date in `YYYY-MM-DD` format. Allow camera access or notifications when using those features. A physical phone with a camera, an ambient light sensor and an accelerometer is best for trying the hardware features.

## Code structure

The app uses Kotlin, Jetpack Compose, Material 3 and Navigation Compose. The UI sends user actions to ViewModels and collects their `StateFlow` state. The planner repository writes to Room, and observable Room queries deliver updated rows back to the UI.

| Package                                                                                                                                                                                                | Responsibility                                                            |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------- |
| [`ui`](app/src/main/java/com/example/campusplanner/ui)                                                                                                                                                 | Screens, navigation and theming                                           |
| [`state`](app/src/main/java/com/example/campusplanner/state)                                                                                                                                           | ViewModels, form validation and focus-session state                       |
| [`data`](app/src/main/java/com/example/campusplanner/data)                                                                                                                                             | Room entities, DAO, database and repository                               |
| [`reminders`](app/src/main/java/com/example/campusplanner/reminders), [`photos`](app/src/main/java/com/example/campusplanner/photos), [`sensors`](app/src/main/java/com/example/campusplanner/sensors) | Deadline notifications, photo storage and processing, and sensor readings |

## Tests

Run these commands from the repository root in PowerShell.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

The second command requires a running emulator or a connected Android device. The [unit tests](app/src/test) cover validation, deadline rules and sensor feedback. The [instrumented tests](app/src/androidTest) cover Compose navigation and form restoration, Room operations and photo handling.

The recorded verification run passed 11 unit tests and 9 instrumented tests. The device run used a side-by-side debug install on a POCO X8 Pro Max running Android 16.
