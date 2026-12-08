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
| AC-01 | Unit (JUnit 4) | `SessionFormatTest.sixtyMinuteTimerStoppedAt40MinutesLeft_records20Minutes` | Pass | 11/30 |
| AC-01 | Unit (JUnit 4) | `SessionFormatTest` (all 8 tests: time studied for a timer that ran out, time studied never negative or longer than planned, `formatClock` under and over an hour and for negative seconds, `parseSessionLength` valid and invalid input) | Pass | 11/30 |
| AC-01 | Manual | From Home, start a 60 min session. Tap End session when the timer shows 40:00 and continue past the photo step: the review shows 20:00 time studied. Save: the course's Past sessions list shows "20:00 session". | Pass |12/7 |
| AC-01 | Manual | Start a 1 min session and let it run out: a "Study Session Time is Up!" notification appears, and after the photo step the review shows 01:00 time studied. | Pass |12/7 |
| AC-02 | Manual | Connect a Canvas calendar feed on Profile that has an assignment with a due time less than 48 hours away and one more than 48 hours away. Open the Calendar tab: one "Assignment Deadline Upcoming!" notification appears for the first assignment only, reading "(assignment) for (course) is due on (date) at (time)". | Pass |12/4 |
| AC-03 | Unit (JUnit 4) | `CourseRulesTest` (all 14 tests: course name checks, duplicate names, time and sessions per course, Canvas deadlines per course) | Pass | 11/30 |
| AC-03 | Manual | Start a session for MATH 240, end it and save it: the app opens MATH 240 with the new session at the top of Past sessions. Open CS 300 from Courses: that session is not listed there. | Pass |12/7 |
| AC-03 | Manual | On Courses, add CS 407 and MATH 240. Start, end and save a session for CS 407: it shows under CS 407 only, and CS 407's session count goes up. Sign out, sign in as a second account on the same phone and add a course also named CS 407: none of the first account's sessions show. |Pass |12/7 |
| AC-03 | Manual | Delete MATH 240 from its menu on Courses: the dialog says how many sessions will be deleted, and after confirming, the course and its time are gone from Courses and Home. | Not run, changed dialog criteria | |
| AC-04 | — | Not implemented: the app has no way to log assignment or exam scores yet (Nice to have). | Not tested | |

*Method:* Unit · UI (automated) · Manual. Name the test framework in each test entry or in [design.md](../design.md#5-tech-stack).

### Other Automated Tests

These cover features outside the acceptance criteria. Run them with the unit test command in the README.

| Area | Test Class (JUnit 4) | Covers | Last Result | Date |
|------|----------------------|--------|-------------|------|
| Home dashboard | `StudyStatsTest` (20 tests) | Week start, weekly totals, time by course, weekly goal progress, study streak, last session, upcoming deadlines, goal and display name input | Pass | 11/30 |
| Weekly recap (T-32) | `RecapStatsTest` (10 tests) | Totals by course and day, comparison with the week before, best day and daily average, chart scale | Pass | 11/30 |
| Dark mode (T-39) | `ThemeSettingsTest` (6 tests) | Reading the saved Appearance setting; System default, Light and Dark choices | Tested - Works virtually | |
| Template | `ExampleUnitTest`, `ExampleInstrumentedTest` | Android Studio placeholders, no app behavior | Pass (unit only) | 11/30 |

No automated UI tests have been written yet; `connectedAndroidTest` only runs the template test.

## Quality Requirements Verification

| QR | How It Was Checked | Last Result | Date |
|----|--------------------|-------------|------|
| QR-01 | Start a 5 min session and press Home so the app goes to the background. Wait 2 minutes, then reopen StudyTrace from Recents: the timer shows about 3:00 left and is still counting down. | Tested - Works Virtually | 12/7 |
| QR-01 | Start a 5 min session and swipe StudyTrace away in Recents. Wait 1 minute and relaunch: the running session is still there with about 4:00 left. | Tested - Does not work virtually | 12/7 |
| QR-01 | Start a 10 min session, then turn the phone off. Turn it back on, unlock it and open StudyTrace: the session is still running with the correct time left. | Tested - Works Virtually | 12/7 |
| QR-02 | Start a session; when the "Do Not Disturb Access Required" dialog appears, tap Allow and turn on access for StudyTrace. Start the session again: Do Not Disturb shows as on in Quick Settings. With email notifications on, have another person send an email to the phone's account: no banner or sound appears. Pause the session, then end it: Do Not Disturb turns off each time. | Did not test |12/7 |
| QR-02 | Emulator check: during a running session, run `adb shell cmd notification post -t "Test" test_tag "Test notification"` from the computer: no banner appears. Pause the session and run it again: the banner appears. | Tested - Does not work virtually |12/7 |

## Devices and Configurations Tested

- Pixel 10 emulator, API 37, light and dark theme (T-39, T-40)
- JVM unit tests (`./gradlew test`) run locally in Android Studio on macOS, last run 11/30

## Known Issues

Found by reading the code on `main` (12/6). Confirm each one during the manual runs above.

- **QR-01:** The timer only runs inside `SessionViewModel` (no foreground service and no saved timer state), so a session is probably lost when the app is swiped away from Recents or the phone restarts. Pressing Home should be fine while Android keeps the app running.
- **QR-01:** The "Study Session Time Active" notification is posted once, 3 seconds after the timer starts, and never updated, so its "Study Time Remaining" shows an old time.
- **QR-02:** Do Not Disturb uses Priority mode, so alarms and anyone set as a priority contact or conversation can still get through. The session can't start until the user grants Do Not Disturb access.
- **AC-02:** The notification text ("(assignment) for (course) is due on (date) at (time)", titled "Assignment Deadline Upcoming!") doesn't match the wording in spec.md.
- **AC-02:** Reminders are only checked while the Calendar tab is open (`CalenderViewModel`), not on a schedule, so a user who doesn't open Calendar gets no reminder. Each check covers everything due within the next 48 hours rather than firing exactly 48 hours before the deadline. Canvas items with no due time (all-day) never get a reminder, and the same reminder may be posted again whenever calendar data changes.
- **AC-04:** Not implemented.