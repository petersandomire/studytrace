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

| ID   | Task                  | Implements | Owner     | Issue / Branch              |
|------|-----------------------|------------|-----------|-----------------------------|
| T-37 | Update all .md files            | DOC-01      | Nick | feature/main             |
| T-29 | Session Sharing  | SS-01     | Shreyansh      | feature/session            |
| T-25 | Screen 3 - Courses    | UX-02      | Peter      | feature/21-22-profile-dashboard               |
| T-20 | Complete testing.md      | DOC-02     | everyone           | freature/main

## Next

| ID   | Task                 | Implements | Owner      |
|------|----------------------|------------|------------|
| T-37 | Implement DND API (M4)        | NT-03      | unassigned |
| T-33 | Optimized Recap Queries (M4)          | RD-01     | unassigned |
| T-32 | Recap charts of hours by course (M4)      | UX-02     | unassigned |
| T-34 | Implement Accessibility Requirements (M4)      | AR-01     | unassigned |
| T-35 | Implement/polish error, empty and loading states (M4) | EP-01      | everyone |


## Blocked

| ID | Blocked By | What Is Needed, From Whom |
|----|------------|---------------------------|
| -  | N/A        | -                         |

## Milestones

Align these with the project deadlines on Canvas.

| Milestone | Due   | Goal | Acceptance Criteria Targeted | Status         |
|-----------|-------|------|------------------------------|----------------|
| M1 | 10/30 | Foundation & navigation: all screens exist with bottom nav (Home, Courses, Calendar, Profile); real sign in/sign up via Firebase Auth; course add/rename/delete; DB structure for users, courses, sessions; GitLab repo with issue board and MRs| T-01 to T-04                 | achieved   |
| M2 | 11/06 | Timer & sessions: timer as a foreground service in the notification bar; sessions tied to a course, saved to Firebase on stop; Room local backup with offline sync; past sessions shown per course; first round of timer/session tests| T-5 to T-8                   | achieved |
| M3 | 11/20 | Camera & calendar: CameraX photo capture (gallery/skip options) attached to sessions; Firebase Storage with per-user rules; camera permission handling incl. denial; calendar listing sessions by date, so all four tabs are functional | T-9 to T-16                 | achieved   |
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

