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
| Home | Dashboard: greeting, this week's study time against the weekly goal (progress ring, streak, time per course), pick a course and launch a focus session, assignments and exams due in the next 7 days from Canvas, and the most recent session (opens its course). | AC-01, AC-02, AC-03 |
| Courses | See all of the user's courses (A to Z) with sessions and time studied for each; add a course (name, optional full title, color, optional Canvas course), edit it, or delete it along with its sessions. | AC-03 |
| Course Detail | See the course's total time and session count, start a session for that course, see assignments and exams due in the next 30 days from its linked Canvas course, and see its past sessions (newest first, with time studied and date). Edit or delete the course from the top bar. | AC-01, AC-02, AC-03 |
| Calendar | See upcoming assignments, exams, and sessions by date (M3). | AC-02 |
| Profile | See account details (name, email, join date) and edit the name; see study totals (this week, all time, sessions, day streak); set the weekly study goal used on Home; choose the app's appearance (System default, Light or Dark); see whether Canvas is connected; sign out. Signing out keeps the user's data saved. | AC-03 |
| Weekly Recap | Opened from Home's weekly card or from Profile. Step back week by week (to the week of the first session) and see the week's total, sessions, days studied, goal progress and change from the week before, a bar chart of hours by course, a stacked chart of hours by day, the best day and the daily average. | AC-01, AC-03 |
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
    Home --> Recap["Weekly Recap"]
    Profile --> Recap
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


**Wireframes:** [StudyTrace wireframes (Figma)](https://www.figma.com/design/MpTo28InDzujArqKkujHaw/Wireframes-Kit---Free-wireframing-Websites-and-SaaS-UI-UX--Community-?node-id=1140-6414)

### App Icon

**Due: M2.** Design an original **adaptive icon**, the launcher icon format Android uses on Android 8.0 and later. It has three layers:

- **Foreground:** your artwork on a 108 × 108 dp canvas. Keep essential content inside the central 66 × 66 dp safe zone, because launchers crop the outer edges into different shapes (circle, rounded square, and so on).
- **Background:** a solid color or simple image, also 108 × 108 dp.
- **Monochrome:** a single-color version of the foreground, used when the user turns on themed icons (Android 13 and later).

Generate the density-specific versions (`mdpi` through `xxxhdpi`) from your layers with a tool rather than resizing them by hand: for example, Android Studio's **Image Asset Studio** (right-click `res` → **New** → **Image Asset**), or the `flutter_launcher_icons` package for Flutter projects. Before submitting, check the icon on an emulator with several launcher shapes and with themed icons on.

Also export a **512 × 512 px, 32-bit PNG** of the icon as `docs/assets/icon/icon.png`, following the requirements in [that folder's README](./docs/assets/icon/README.md).

| Item | Detail |
|------|--------|
| Concept | The StudyTrace Icon contains a bookmark symbol surrounded by a timer ring symbol. These two symbols represent the time interval in which students complete their studies. This relates to our app because StudyTrace provides tools to support time management and organization for students. |
| Colors | Bookmark - white<br>Ring - light green for time passed,olive green for time remaining, yellow for current time,<br>Background - olive green |
| Source files | [e.g., `docs/assets/icon/foreground.svg`] |
| 512 × 512 PNG | `docs/assets/icon/icon.png` |
| Generated resources | [Where the generated icon files are in `code/`, e.g., `app/src/main/res/mipmap-*`] |

## 3. State

| State Holder (e.g., ViewModel) | UI State It Exposes | Events It Handles |
|--------------------------------|---------------------|-------------------|
| AuthViewModel | Manages and authenticates accounts | User sign-in / sign-out |
| CourseViewModel | The signed-in user's courses (A to Z), time and sessions per course, Canvas course tags, upcoming deadlines per linked course, load error. One instance is shared by every main-app screen. | Add, edit, delete a course; retry loading |
| CalendarViewModel | Manages the dates/deadlines of sessions, assignments, and exams. Associates completed sessions with correct dates. |UI state of calendar display, triggers deadline notification, syncs with Canvas .ics feed |
| SessionViewModel | Manages session details and time | Sets timer with session, makes sure session persists outside of app  |
| DashboardViewModel | Home: first name, this week's study time and goal progress, time per course, streak, assignments due soon, most recent session | Recounts when Home reopens |
| ProfileViewModel | Profile: name, email, join date, weekly goal, study totals, Canvas status, saving state, appearance setting | Edit name, set weekly goal, choose appearance |
| RecapViewModel | Weekly Recap: the chosen week's totals by course and by day, the week before's total, how far back the user can go, weekly goal | Previous/next week; recounts when the screen reopens |

## 4. Storage and Data

**Data model:**

| Entity | Key Fields | Source | Stored In |
|--------|------------|--------|-----------|
| `User` | userId, email, displayName | Sign Up | Firebase Auth |
| Weekly goal | weeklyGoalHours (1–80, default 10) | Profile | Firestore `users/{uid}/private/profile` + SharedPreferences (offline copy) |
| Appearance | themeMode (System, Light, Dark; default System) | Profile | SharedPreferences `app_settings` (per phone, not per account) |
| `Course` | courseId, userId, courseName, courseTitle, color, canvasLabel | Courses tab | Firestore `Course` (Firestore's offline cache on the phone) |
| `Session` | sessionId, courseId, userId, title, durationSeconds, plannedSeconds, startedAtMillis, photoUrls | Timer flow | Firestore + Room (offline copy) |
| `Folder` | folderId, courseId, folderName | User input (planned) | Firestore |
| Photos (M3) | URLs in `Session.photoUrls` | Camera | Firebase Storage (planned) |

**External APIs:**

| API | Purpose | Notes |
|-----|---------|-------|
| Firebase Auth | Sign up / sign in | Needs network to sign in |
| Cloud Firestore | Store courses, sessions, folders | Offline sessions sync later via WorkManager |
| Firebase Storage | Session photos (M3) | Implemented |
| Canvas .ics feed | Syncs assignments/exams to dates | First Implementation Complete |

## 5. Tech Stack

Libraries and frameworks the app uses. Development tools, language, and SDK versions are listed in the [README](./README.md#setup).

| Purpose | Technology |
|---------|------------|
| UI | Jetpack Compose, Material 3 |
| Navigation | Navigation Compose (type-safe routes) |
| State | ViewModel, StateFlow |
| Local storage | Room |
| Networking | Firebase Auth, Cloud Firestore |
| Other SDKs | WorkManager, Notifications, CameraX (planned) |
## 6. Design Decisions

Record significant choices so teammates and reviewers understand why the app is built this way.

| Decision | Alternatives Considered | Reason |
|----------|-------------------------|--------|
| Decision | Alternatives Considered | Reason |
|----------|-------------------------|--------|
| Firebase as backend | Custom REST API | No server to build or host |
| Save sessions to Room first | Firestore only | Sessions aren't lost when offline |
| Sync with WorkManager | Retry in ViewModel | Retries even after the app closes |
| Device-generated session IDs | Firestore auto-IDs | ID exists before going online |
| Store time in seconds/millis | Formatted strings | Easy math and sorting |
| Timer in ViewModel (for now) | Foreground service | Quick for M2; move to a service for QR-01 |
| Courses read live from Firestore | A Room copy like sessions | Firestore's offline cache already shows and queues course changes offline, so no sync code is needed |
| Deleting a course deletes its sessions | Keep them without a course | Home and Profile totals would otherwise count time for a course that no longer exists |
| Session lists filtered by user as well as course | Filter by course only | Another account signed in on the same phone must never see these sessions |
| Appearance saved on the phone | Save it per account in Firestore | The sign-in screens should match it too, and it is a preference for the device |
| Fixed cyan and yellow color scheme, neutral backgrounds | Android dynamic color from the wallpaper | The app keeps its own look on every phone; color is kept to buttons, selected items and progress so screens stay calm |
| Cyan to mint to yellow gradient for accents | Solid primary color | Ties the two brand colors together on the progress ring, goal bar, logo, avatar and the line under the top bar |
