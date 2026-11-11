# Testing

**Owns:** how each acceptance criterion is verified, and the latest results.
**Does not own:** the criteria themselves (see [spec.md](../spec.md)) or test commands (see [README](../README.md#checks)).

**Due:** M3 (started) · M4 (complete)

[Back to INDEX](../INDEX.md)

---

## Acceptance Criteria Verification

Refer to criteria by ID; do not restate them here. Every must-have criterion needs at least one entry.

| AC | Method | Test Name or Manual Steps | Last Result | Date |
|----|--------|---------------------------|-------------|------|
| *AC-01 (example)* | *Unit* | *`AddTaskViewModelTest.savesTrimmedTitleOnce`* | *Pass* | *[date]* |
| *AC-03 (example)* | *Manual* | *Save two tasks, force-stop the app, enable airplane mode, relaunch; confirm both tasks appear.* | *Pass* | *[date]* |
| AC-[xx] | [Unit / UI / Manual] | [test name or steps] | [Pass / Fail] | [date] |
| AC-01 | Unit (JUnit 4) | `SessionFormatTest.sixtyMinuteTimerStoppedAt40MinutesLeft_records20Minutes` | Not run yet | |
| AC-01 | Manual | From Home, start a 60 min session. Tap End session when the timer shows 40:00 and continue past the photo step: the review shows 20:00 time studied. Save: the course's Past sessions list shows "20:00 session". | Not run yet | |
| AC-03 | Manual | Start a session for MATH 240, end it and save it: the app opens MATH 240 with the new session at the top of Past sessions. Open CS 300 from Courses: that session is not listed there. | Not run yet | |

*Method:* Unit · UI (automated) · Manual. Name the test framework in each test entry or in [design.md](../design.md#5-tech-stack).

## Quality Requirements Verification

| QR | How It Was Checked | Last Result | Date |
|----|--------------------|-------------|------|
| QR-[xx] | [steps or tool] | [Pass / Fail] | [date] |

## Devices and Configurations Tested

- [e.g., Pixel 8 emulator, API 35, light and dark theme]
- [e.g., Physical device model, API level]

## Known Issues

[Link to open GitLab issues labeled `bug`, or list them briefly with their AC IDs.]
