# Plan

**Owns:** the current task and what comes next.
**Does not own:** required behavior (see [spec.md](./spec.md)); how the app is built (see [design.md](./design.md)).

**Only this file activates work.** A task may be started, by a teammate or an AI assistant, only when it appears under **Active Tasks**.

**Due:** M1 · Update whenever a task starts, finishes, or is blocked.

[Back to INDEX](./INDEX.md)

---

## Current Milestone

**M3**, due **November 20th** · Coordinator and Product Owner: see [docs/ROLES.md](./docs/ROLES.md)

**Goal:** Display notifications, capture photos of completed work, implement calendar, implement home dashboard and profile screen, and display saved study data.

## Active Tasks

Keep this list short. Each team member should have no more than [one or two] active tasks.

| ID   | Task                 | Implements | Owner     | Issue / Branch |
|------|----------------------|------------|-----------|----------------|
| T-20 | Complete TESTING.md  | DOC-02     | Everyone  | #20            |
| T-29 | Session Sharing      | SS-01      | Shreyansh | #29            |
| T-37 | Update all .md files | DOC-01     | Nick      | #37            |

## Next

| ID   | Task                                                  | Implements | Owner      |
|------|-------------------------------------------------------|------------|------------|
| T-33 | Optimized Recap Queries (M4)                          | RD-01      | unassigned |
| T-34 | Implement Accessibility Requirements (M4)             | AR-01      | unassigned |
| T-35 | Implement/polish error, empty and loading states (M4) | EP-01      | everyone   |
| T-36 | Implement DND API (M4)                                | NT-03      | unassigned |

## Blocked

| ID | Blocked By | What Is Needed, From Whom |
|----|------------|---------------------------|
| -  | N/A        | -                         |

## Milestones

Align these with the project deadlines on Canvas.

| Milestone | Due   | Goal | Acceptance Criteria Targeted | Status |
|-----------|-------|------|------------------------------|--------|
| M1 | 10/30 | Foundation & navigation: all screens exist with bottom nav (Home, Courses, Calendar, Profile); real sign in/sign up via Firebase Auth; course add/rename/delete; DB structure for users, courses, sessions; GitLab repo with issue board and MRs | T-01 to T-04 | Achieved |
| M2 | 11/06 | Timer & sessions: timer as a foreground service in the notification bar; sessions tied to a course, saved to Firebase on stop; Room local backup with offline sync; past sessions shown per course; first round of timer/session tests | T-07 to T-12 | Achieved, except the timer still runs in the ViewModel rather than a foreground service |
| M3 | 11/20 | Camera & calendar: CameraX photo capture (gallery/skip options) attached to sessions; Firebase Storage with per-user rules; camera permission handling incl. denial; calendar listing sessions by date, so all four tabs are functional | T-21 to T-31 | Achieved, except gallery picking and Firebase Storage (photos are saved on the device for now) |
| M4 | 12/4 | Weekly recap & polish: recap charts of hours by course; optimized recap queries; accessibility pass; error, empty, and loading states; bug fixes, poster, demo prep | T-32 to T-38 | Not started |
| Final | N/A | Polished app and full walkthrough demo for finals | | Not started |

## Done

Move tasks here when they are merged. Record AI assistance for each task as required by the CS407 Use of Generative AI Policy; cite AI-assisted code in the code itself using the policy's required format.

| ID     | Task                                   | Completed | Merge Request | AI Assistance                            |
|--------|----------------------------------------|-----------|---------------|------------------------------------------|
| [T-01] | Auth                                   | 10/28     | !7,!6         | None                                     |
| [T-02] | FirebaseSetup                          | 10/28     | !10           | None                                     |
| [T-03] | Navigation Setup                       | 10/28     | !4            | None                                     |
| [T-04] | ViewModel                              | 10/29     | !13           | Implemented first, used gemini for debug |
| [T-07] | Polish UX                              | 11/19     | -             | [owner to fill in]                       |
| [T-08] | Shared Session Code                    | 11/10     | !26           | Gemini to review the Session model and suggest the timer fields; cited in the code                     |
| [T-09] | Timer Notification                     | 11/10     | !22, !23      | Gemini used for debugging and implementation suggestions all code                      |
| [T-10] | Session Workflow                       | 11/10     | !24           | None                                     |
| [T-11] | Room-database                          | 11/10     | !26           | Gemini used for the Room entity, DAO, and repository setup                      |
| [T-12] | Session-database                       | 11/10     | !29           | [owner to fill in]                       |
| [T-18] | Timer with time selection              | 11/10     | !22           | Gemini used for the debugging and timer implementation suggestions for all code.                       |
| [T-21] | Screen 1 - Profile                     | 11/19     | !36, !45      | Claude used for minor debugging, implementation suggestions, and documentation (MR descriptions, code comments) |
| [T-22] | Screen 2 - Dashboard                   | 11/19     | !36, !45      | Claude used for minor debugging, implementation suggestions, and documentation (MR descriptions, code comments) |
| [T-23] | Calendar notifications                 | 11/19     | !38           | Gemini used for debugging and implementation sugggestions for all code                       |
| [T-24] | Notification blocker during sessions   | 11/19     | !35, !38      | Gemini used for debugging and implementation suggestions for all code                       |
| [T-26] | Screen 5 - Calendar                    | 11/19     | !34, !44      | [owner to fill in]                       |
| [T-27] | CameraX                                | 11/19     | !37           | [owner to fill in]                       |
| [T-28] | Storage for photos (on device)         | 11/19     | !37           | [owner to fill in]                       |
| [T-30] | Fix timer notifications                | 11/19     | !38           | Gemini used for debugging and implementation suggestions for timer                      |
| [T-31] | Canvas sync worker                     | 11/19     | !34           | [owner to fill in]                       |
| [T-32] | Recap charts of hours by course        | 12/02     | !53           | Claude used for minor debugging, implementation suggestions, and documentation (MR descriptions, code comments) |
| [T-38] | Course Hub finished (includes T-25)    | 12/02     | !53           | Claude used for minor debugging, implementation suggestions, and documentation (MR descriptions, code comments) |
| [T-39] | Implement dark mode                    | 12/05     | !58           | None                                     |
| [T-40] | Cyan and yellow color scheme           | 12/05     | !59           | None                                     |