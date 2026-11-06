# Plan

**Owns:** the current task and what comes next.
**Does not own:** required behavior (see [spec.md](./spec.md)); how the app is built (see [design.md](./design.md)).

**Only this file activates work.** A task may be started, by a teammate or an AI assistant, only when it appears under **Active Tasks**.

**Due:** M1 · Update whenever a task starts, finishes, or is blocked.

[Back to INDEX](./INDEX.md)

---

## Current Milestone

**[M1]**, due **[date]** · Coordinator and Product Owner: see [docs/ROLES.md](./docs/ROLES.md)

**Goal:** [One sentence describing what this milestone delivers.]

## Active Tasks

Keep this list short. Each team member should have no more than [one or two] active tasks.

| ID   | Task                  | Implements | Owner     | Issue / Branch              |
|------|-----------------------|------------|-----------|-----------------------------|
| T-07 | Polish UX             | UX-01      | Shreyansh | feature/Main.               |
| T-08 | Shared Session Code.  | SE-01      | Jiho      | feature/Session             |
| T-09 | Timer Notification    | TN-01      | Nick      | feature/Timer               |
| T-10 | Session Workflow      | SE-01      | Peter     | feature/Session             |
| T-11 | Room-database         | RD-01      | Jiho      | feature/RoomStorage         |
| T-12 | Session-database      | FB-01      | Shreyansh | feature/SessionStorage      |

## Next

| ID   | Task                 | Implements | Owner      |
|------|----------------------|------------|------------|
| T-13 | Photo-Storage        | PH-01      | unassigned |
| T-14 | CalenderUI           | CAL-01     | unassigned |
| T-15 | CalenderBackend      | CAL-02     | unassigned |
| T-16 | CourseSetup- UI      | CS-01      | unassigned |
| T-17 | CourseSetup- Backend | CS-02      | unassigned |
| T-18 | CalenderNotification | NT-02      | unassigned |
| T-19 | Camera Api           | CAM-01     | unassigned |


## Blocked

| ID | Blocked By | What Is Needed, From Whom |
|----|------------|---------------------------|
| -  | N/A        | -                         |

## Milestones

Align these with the project deadlines on Canvas.

| Milestone | Due   | Goal | Acceptance Criteria Targeted | Status         |
|-----------|-------|------|------------------------------|----------------|
| M1 | 10/30 | Foundation & navigation: all screens exist with bottom nav (Home, Courses, Calendar, Profile); real sign in/sign up via Firebase Auth; course add/rename/delete; DB structure for users, courses, sessions; GitLab repo with issue board and MRs| T-01 to T-04                 | [ achieved ]   |
| M2 | 11/06 | Timer & sessions: timer as a foreground service in the notification bar; sessions tied to a course, saved to Firebase on stop; Room local backup with offline sync; past sessions shown per course; first round of timer/session tests| T-5 to T-8                   | [ In-Progress ] |
| M3 | 11/20 | Camera & calendar: CameraX photo capture (gallery/skip options) attached to sessions; Firebase Storage with per-user rules; camera permission handling incl. denial; calendar listing sessions by date, so all four tabs are functional | T-9 to T-16                 | [ yet to do]   |
| M4 | 12/4  | Weekly recap & polish: recap charts of hours by course; optimized recap queries; accessibility pass; error, empty, and loading states; bug fixes, poster, demo prep               | [ yet to do]                 |
| Final | N/A   | Polished app and full walkthrough demo for finals| | [ yet to do]            |

## Done

Move tasks here when they are merged. Record AI assistance for each task as required by the CS407 Use of Generative AI Policy; cite AI-assisted code in the code itself using the policy's required format.

| ID     | Task             | Completed | Merge Request | AI Assistance                            |
|--------|------------------|-----------|---------------|------------------------------------------|
| [T-01] | Auth             | 10/28     | !7,!6         | None                                     |
| [T-02] | FirebaseSetup    | 10/28     | !10           | None                                     |
| [T-03] | Navigation Setup | 10/28     | !4            | None                                     |
| [T-04] | ViewModel        | 10/29     | !13           | Implemented first, used gemini for debug |

