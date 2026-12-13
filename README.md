<img src="./docs/assets/icon/icon.svg" alt="StudyTrace icon" width="96">

# StudyTrace

**An Android app that helps students study with focus and see where their time goes.**

StudyTrace times focused study sessions by course, logs a photo of the work done in each one, and turns that history into weekly goals, streaks, and charts. Upcoming assignments and exams sync in from Canvas, so deadlines and study time live in one place.

<p align="center">
  <img src="./docs/assets/screenshots/home.png" alt="Home dashboard" width="180">
  <img src="./docs/assets/screenshots/session-setup.png" alt="Session setup" width="180">
  <img src="./docs/assets/screenshots/timer.png" alt="Focus timer" width="180">
  <img src="./docs/assets/screenshots/recap.png" alt="Weekly recap" width="180">
  <img src="./docs/assets/screenshots/calendar.png" alt="Calendar" width="180">
</p>

## Features

- **Focus sessions:** pick a course, set a length (25/45/60/90 minutes or custom), and run a countdown timer with pause, resume, and a persistent notification. Finish with a photo of your notes and a review before saving.
- **Home dashboard:** this week's study time against your weekly goal, day streak, time per course, deadlines due in the next 7 days, and your most recent session.
- **Weekly Recap:** step back week by week through your history, with bar charts of hours by course, stacked charts of hours by day, your best day, daily average, and change from the week before.
- **Courses:** add, edit, and delete courses with custom colors. Each course shows its total time, past sessions, and linked Canvas deadlines.
- **Calendar:** assignments, exams, and sessions by date, with reminders before deadlines.
- **Canvas sync:** imports assignments and exams from a Canvas calendar feed in the background.
- **Shared sessions:** study alongside friends by joining a live session with a code.
- **Offline-first:** sessions save to the phone first and sync to the cloud when a connection returns.
- **Profile and appearance:** study totals, weekly goal, and System, Light, or Dark mode.

## Tech Stack

| Area | Technology |
|------|------------|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM with ViewModels, StateFlow, and repositories |
| Navigation | Navigation Compose with type-safe routes |
| Local storage | Room, SharedPreferences |
| Backend | Firebase Authentication, Cloud Firestore |
| Background work | WorkManager |
| Camera | CameraX |
| Testing | JUnit |

## Architecture

```mermaid
flowchart LR
    UI[Compose screens] -->|user events| VM[ViewModels]
    VM -->|StateFlow UI state| UI
    VM --> R[Repositories]
    R --> Room[(Room)]
    R --> FS[(Cloud Firestore)]
    R --> Canvas[Canvas .ics feed]
    Room -.->|WorkManager sync| FS
```

A few key design decisions:

- **Sessions save to Room first** and sync to Firestore with WorkManager, so nothing is lost offline and retries continue after the app closes.
- **Courses read live from Firestore** through a snapshot listener. Firestore's offline cache shows and queues course changes without extra sync code.
- **Session IDs are generated on the device**, so a session has an ID before it ever reaches the server.
- **Deleting a course removes its sessions** from both Firestore and Room in one batched operation, so totals never count time for a course that no longer exists.
- **All study stats are computed in pure Kotlin helpers** (streaks, weekly totals, recap charts), which keeps them easy to unit test.

## Getting Started

**Requirements:** Android Studio and a device or emulator running Android 8.0 (API 26) or later.

```bash
git clone https://github.com/petersandomire/studytrace.git
```

1. Open the `code/StudyTrace` folder in Android Studio, not the repository root.
2. Firebase is already configured, so no extra setup is needed.
3. Select a device and click **Run**.

## Testing

Run these from the `code/StudyTrace` folder:

| Check | Command |
|-------|---------|
| Build | `./gradlew assembleDebug` |
| Unit tests | `./gradlew test` |
| Lint | `./gradlew lint` |

The unit test suite covers streak and weekly-goal math, recap chart data, course validation rules, session time formatting, and appearance settings.

## Team

Built by a team of four:

- Peter Sandomire
- Nick Newcomer
- Shreyansh Jain
- Jiho Han
