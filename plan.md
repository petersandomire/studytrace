# Plan

**Owns:** the current task and what comes next.
**Does not own:** required behavior (see [spec.md](./spec.md)); how the app is built (see [design.md](./design.md)).

**Only this file activates work.** A task may be started, by a teammate or an AI assistant, only when it appears under **Active Tasks**.

**Due:** M1 · Update whenever a task starts, finishes, or is blocked.

[Back to INDEX](./INDEX.md)

---

## Current Milestone

**Final** · Coordinator and Product Owner: see [docs/ROLES.md](./docs/ROLES.md)

**Goal:** Polish the app, finish the docs and tests, and prepare the poster and full walkthrough demo. M4 work (T-32 to T-35, T-38 to T-40) is merged.

## Active Tasks

Keep this list short. Each team member should have no more than [one or two] active tasks.

| ID   | Task                                                    | Implements | Owner    | Issue / Branch |
|------|---------------------------------------------------------|------------|----------|----------------|
| T-20 | Complete TESTING.md (no rows yet for AC-02 or AC-04)    | DOC-02     | Everyone | #20            |
| T-37 | Update all .md files                                    | DOC-01     | Nick     | #37            |

## Next

| ID   | Task              | Implements | Owner      |
|------|-------------------|------------|------------|
| T-36 | Implement DND API | NT-03      | unassigned |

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
| M3 | 11/20 | Camera & calendar: CameraX photo capture (gallery/skip options) attached to sessions; Firebase Storage with per-user rules; camera permission handling incl. denial; calendar listing sessions by date, so all four tabs are functional | T-21 to T-31 | Achieved, except gallery picking and Firebase Storage (photos are saved on the device for now). Session Sharing (T-29) merged late, on 12/02 |
| M4 | 12/4 | Weekly recap & polish: recap charts of hours by course; optimized recap queries; accessibility pass; error, empty, and loading states; bug fixes, poster, demo prep | T-32 to T-40 | Achieved: T-32 to T-35 and T-38 merged 12/02; dark mode and the new color scheme (T-39, T-40) merged 12/05. DND API (T-36) not done; poster and demo prep moved to Final |
| Final | N/A | Polished app and full walkthrough demo for finals | T-20, T-36, T-37 | In progress |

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
| [T-12] | Session-database                       | 11/10     | !29           | Claude used for minor debugging          |
| [T-18] | Timer with time selection              | 11/10     | !22           | Gemini used for the debugging and timer implementation suggestions for all code.                       |
| [T-21] | Screen 1 - Profile                     | 11/19     | !36, !45      | Claude used for minor debugging, implementation suggestions, and documentation (MR descriptions, code comments) |
| [T-22] | Screen 2 - Dashboard                   | 11/19     | !36, !45      | Claude used for minor debugging, implementation suggestions, and documentation (MR descriptions, code comments) |
| [T-23] | Calendar notifications                 | 11/19     | !38           | Gemini used for debugging and implementation sugggestions for all code                       |
| [T-24] | Notification blocker during sessions   | 11/19     | !35, !38      | Gemini used for debugging and implementation suggestions for all code                       |
| [T-26] | Screen 5 - Calendar                    | 11/19     | !34, !44      | Claude used for MonthHeader, the toCalItem mappers and debugging; cited in code |
| [T-27] | CameraX                                | 11/19     | !37           | [owner to fill in]                       |
| [T-28] | Storage for photos (on device)         | 11/19     | !37           | [owner to fill in]                       |
| [T-29] | Session Sharing                        | 12/02     | !54           | Claude used for planning and research only; no AI-generated code |
| [T-30] | Fix timer notifications                | 11/19     | !38           | Gemini used for debugging and implementation suggestions for timer                      |
| [T-31] | Canvas sync worker                     | 11/19     | !34           | Claude used to plan the sync design      |
| [T-32] | Recap charts of hours by course        | 12/02     | !53           | Claude used for minor debugging, implementation suggestions, and documentation (MR descriptions, code comments) |
| [T-33] | Optimized recap queries                | 12/02     | !55           | Gemini used for debugging and implementation                      |
| [T-34] | Accessibility requirements             | 12/02     | !55           | Gemini used for debugging and implementation                       |
| [T-35] | Error, empty and loading states        | 12/02     | !56           | Gemini used for debugging and implementation                       |
| [T-38] | Course Hub finished (includes T-25)    | 12/02     | !53           | Claude used for minor debugging, implementation suggestions, and documentation (MR descriptions, code comments) |
| [T-39] | Implement dark mode                    | 12/05     | !58           | None                                     |
| [T-40] | Cyan and yellow color scheme           | 12/05     | !59           | None                                     |
| -      | Signup screen cleanup, app logo, auto-login fix | 12/06 | !61     | None                                     |