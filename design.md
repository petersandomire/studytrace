# Design

**Owns:** how the UI, state, and storage work together to meet the acceptance criteria in [spec.md](./spec.md).
**Does not own:** required behavior (see [spec.md](./spec.md)); tasks and schedule (see [plan.md](./plan.md)).

**Due:** M2 · Update whenever the structure of the app changes.

[Back to INDEX](./INDEX.md)

---

## 1. Architecture Overview

How data moves through the app's architecture layers (for example, MVVM). Replace the example with your actual components.

```mermaid
flowchart LR
    UI[Screens] -->|user events| VM[ViewModels]
    VM -->|UI state| UI
    VM --> R[Repositories]
    R --> DB[(Local storage)]
    R --> API[REST API]
```

## 2. UI

| Screen | Purpose | Acceptance Criteria Supported |
|--------|---------|-------------------------------|
| Sign In | Sign in with email and password through Firebase Authentication, or go to Sign Up. | AC-03 |
| Sign Up | Create an account with a name, email, and password (with strength checks). | AC-03 |
| Home | See weekly progress, pick a course and launch a focus session, see assignments due and the most recent session, and open the profile. | AC-01, AC-03 |
| Courses | See all of the user's courses and open one. | AC-03 |
| Course Detail | See the course's past sessions (newest first, with time studied and date) and start a session for that course. Study plan and grades come later. | AC-01, AC-03, AC-04 (later) |
| Calendar | See upcoming assignments, exams, and sessions by date (M3). | AC-02 |
| Profile | See account details (name and email) and sign out. Signing out keeps the user's data saved. | AC-03 |
| Session Prep | Pick a course, name what the session is for, and choose a length (25/45/60/90 minutes or custom hours and minutes). | AC-01, AC-03 |
| Active Timer | Count down with a progress ring; pause, resume, or end the session. Back asks before discarding. | AC-01, QR-01 |
| Photo Trace | Placeholder for capturing a photo of notes or a whiteboard (camera arrives in M3). | M3 photo capture |
| Session Review | See time studied, planned length, and start time; save or discard. Saving opens the course's detail screen. | AC-01, AC-03 |

**Navigation:**

```mermaid
flowchart TD
    SignIn["Sign In"] <--> SignUp["Sign Up"]
    SignIn --> Home
    SignUp --> Home
    subgraph Tabs["Bottom navigation"]
        Home
        Courses
        Calendar
        Profile
    end
    Courses --> CourseDetail["Course Detail"]
    Home --> Prep["Session Prep"]
    CourseDetail --> Prep
    Prep --> Active["Active Timer"]
    Active --> Photo["Photo Trace"]
    Photo --> Review["Session Review"]
    Review -->|Save| CourseDetail
    Active -.->|Discard| Home
    Photo -.->|Discard| Home
    Review -.->|Discard| Home
    Profile -->|Sign out| SignIn
```

Sign In and Sign Up are removed from the back stack after signing in, so Back on Home exits the app. The bottom bar shows only on the four tabs. Discarding a session returns to wherever it was started (Home or Course Detail).
```

**Wireframes:** [Link to Figma, or images in `docs/wireframes/`]

### App Icon

**Due: M2.** Design an original **adaptive icon**, the launcher icon format Android uses on Android 8.0 and later. It has three layers:

- **Foreground:** your artwork on a 108 × 108 dp canvas. Keep essential content inside the central 66 × 66 dp safe zone, because launchers crop the outer edges into different shapes (circle, rounded square, and so on).
- **Background:** a solid color or simple image, also 108 × 108 dp.
- **Monochrome:** a single-color version of the foreground, used when the user turns on themed icons (Android 13 and later).

Generate the density-specific versions (`mdpi` through `xxxhdpi`) from your layers with a tool rather than resizing them by hand: for example, Android Studio's **Image Asset Studio** (right-click `res` → **New** → **Image Asset**), or the `flutter_launcher_icons` package for Flutter projects. Before submitting, check the icon on an emulator with several launcher shapes and with themed icons on.

Also export a **512 × 512 px, 32-bit PNG** of the icon as `docs/assets/icon/icon.png`, following the requirements in [that folder's README](./docs/assets/icon/README.md).

| Item | Detail |
|------|--------|
| Concept | [What the icon depicts and how it relates to the app] |
| Colors | [e.g., primary and background colors, matching the app theme] |
| Source files | [e.g., `docs/assets/icon/foreground.svg`] |
| 512 × 512 PNG | `docs/assets/icon/icon.png` |
| Generated resources | [Where the generated icon files are in `code/`, e.g., `app/src/main/res/mipmap-*`] |

## 3. State

| State Holder (e.g., ViewModel) | UI State It Exposes | Events It Handles |
|--------------------------------|---------------------|-------------------|
| AuthViewModel | Manages and authenticates accounts | User sign-in / sign-out |
| CourseViewModel | Manages courses with their relevant sessions | Saving and associating a coursw with a session |
| SessionViewModel | Manages session details and time | Sets timer with session, makes sure session persists outside of app  |

## 4. Storage and Data

**Data model:**

| Entity | Key Fields | Source | Stored In |
|--------|------------|--------|-----------|
| [e.g., `Task`] | [e.g., id, title, createdAt] | [e.g., user input] | [e.g., Room] |

**External APIs:**

| API | Purpose | Notes |
|-----|---------|-------|
| [Name] | [What the app uses it for] | [e.g., rate limits, offline fallback] |

## 5. Tech Stack

Libraries and frameworks the app uses. Development tools, language, and SDK versions are listed in the [README](./README.md#setup).

| Purpose | Technology |
|---------|------------|
| UI | [e.g., Jetpack Compose with Material 3; or Flutter widgets] |
| Navigation | [e.g., Navigation Compose; or go_router] |
| State | [e.g., ViewModel, StateFlow] |
| Local storage | [e.g., Room, DataStore] |
| Networking | [e.g., Retrofit] |
| Other SDKs | [e.g., Google Maps SDK, CameraX] |

## 6. Design Decisions

Record significant choices so teammates and reviewers understand why the app is built this way.

| Decision | Alternatives Considered | Reason |
|----------|-------------------------|--------|
| [e.g., Store tasks in Room] | [e.g., DataStore] | [e.g., Tasks need queries and sorting.] |
