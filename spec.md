# Specification

**Owns:** Logging study duration, managing tasks/assignments, and organizing work by course. The app succeeds by maintaining an organization hierarchy of courses and their respective sessions, and by diplaying/saving the time a user takes to complete a task. 

**Does not own:** Firebase, Firestore, Coil, Canvas API, Google-assisted classes & libraries, and Android-assisted classes & libraries (see [design.md](./design.md)); tasks and schedule (see [plan.md](./plan.md)).

**Due:** M1 (initial draft of all sections) · M2 (complete) · Update whenever required behavior changes, *before* changing the code.

[Back to INDEX](./INDEX.md)

---

## 1. Project Idea

**Problem:** Many students struggle to be efficient, organized, and focused while pursuing their education. These are crucial skills needed to exceed at a high academic level.

**Solution:** [What will the app do about it? Which mobile capabilities does it rely on, such as location, camera, notifications, or offline use?]

The StudyTrace application helps students stay organized by using a calendar and creating notifications for when assignments/tasks should be completed. Since phones are a distraction during study sessions, the app uses a built-in timer to keep the student focused. The user can then log the work they completed during their session by uploading pictures of their work. This allows the user to see how long they are completing their studies. The student can then find new study methods that reduce their time to complete similar tasks, so their efficiency can improve. 


**In scope:** By the final milestone, the app should be able to correctly store and manage all data relating to the study sessions of every course in the app for a unique user.

**Out of scope:** The app will not be able to provide additional statistics about external factors such as how performance is affected by external factors (study session location, noise level, etc.).

## 2. Users

**Target users:**
Primarily students in upper-level education (College or University) and high school study perform better in school by changing their study habits. 

| ID | User Story | Priority |
|----|------------|----------|
| US-01 | As a student with ADHD, I want to track my time so that I can improve my exam grades and manage my sessions by course. | Must have |
| US-02 | As an engineering student taking 18 credits, I want to list out my deadlines for each week so that I know what must be done ahead of time. | Should have |
| US-03 | As a high school student, I want to know what areas of study to improve on so that I can increase my ACT score. | Nice to have |

## 3. Acceptance Criteria

Write success before code. Each criterion describes **observable behavior** that someone could check without reading the code. Avoid vague goals such as "make it work" or "should be fast."

| ID | Behavior | Observable Result | User Story | Priority |
|----|----------|-------------------|------------|----------|
| *AC-01* |Save a session with the time elapsed after the timer ends for a student's study session.| Stopping a session with a 60 minute timer when 40:00 is displayed results in a record containing "20:00 session". | *US-01* | *Must have* |
| *AC-02* | In order for a user to know that an assignment is due ahead of time, they need to be reminded so that they are not just attempting to complete the assignment the day it is due. | A notification bar that says "Reminder: (Assignment) is due on (date) at (time)" is produced 48 hours prior to the assignments due date and time. | *US-02* | *Should have* |
| AC-03 | To review past sessions, the appropriate sessions should be placed in correct course folders. | After saving a session for a specific course, the user can go to that course's folder and view the session that was just logged. | US-01 | Must have |
| AC-04 | After getting a result for an assignment or exam back, the student can log their results for a specific course. | Each course contains an average score for the grades students earn for their assignments or exams. | US-03 | Nice to have |

*Delete the example rows and number your own criteria from AC-01.*

## 4. Quality Requirements

**Due: M2.** List two to four requirements that apply across features. Make them observable, like acceptance criteria.

| ID | Requirement | How It Is Checked |
|----|-------------|-------------------|
| QR-01 | Timer should persist even when the app is closed. | Close the app while timer is running, then check time when reopening. |
| QR-02 | Notification blocker should work while user is in a session. | When session is running, make sure no other notifications from other apps display. |

## 5. Open Questions

- How can we ease the onboarding of adding a Course?
- How do we implement the Canvas API to improve our project?
