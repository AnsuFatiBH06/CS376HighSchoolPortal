# HSPS automated GUI tests (CS376)

Uses the existing Swing application, JUnit and the university MariaDB through SSH. No Docker, schema import or production Java changes. Requires Java 21+, Maven, a graphical Windows desktop, the existing project `.env` and the SSH tunnel to `127.0.0.1:3307` (database `xbb24198`).

## Run

Keep the university SSH tunnel open. Close other running portal instances. In the project root:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Run-GuiTests.ps1
```

The runner explicitly enables shared-database writes and uses the password in `.env`. It restores its environment afterward. Do not interact with the test windows. For a demonstration recording, add `-StepDelayMs 750`. Reports: `target/surefire-reports`.

The old `src/test/resources/gui/HSPS_GuiFixture.sql` is obsolete and should be removed. Do not import it into the shared database.

## Test coverage

1. Empty login validation.
2. Invalid password rejection.
3. Admin login, approved schools and logout.
4. Manager login and student management.
5. Teacher login and role restrictions.
6. Student login, role restrictions and future attendance rejection.
7. Attendance submission, duplicate rejection, teacher approval/rejection and student history.
8. Exam marks entry, excessive total rejection and final result calculation.

The tests interact with actual Swing widgets on the event dispatch thread. They do not mock repositories. Normal `mvn clean test` skips GUI tests unless explicitly enabled.

## Shared database safety

Each run creates a unique school, four temporary role accounts with a randomly generated BCrypt password, one enrolled student and a teacher assigned to Mathematics. Fixtures are inserted in a transaction and generated IDs are recorded. The tests modify only these dedicated attendance and mark records. Cleanup removes only the generated fixture IDs and their attendance, marks and remember-me tokens in a transaction. No DROP, TRUNCATE, schema changes or broad cleanup queries. Do not use the temporary GUI accounts as submission demo accounts. The runner prints the fixture school name and ID; if the process or tunnel dies, cleanup may not execute. In that case retain the printed identifier and arrange targeted cleanup with the team. Never delete unrelated data. Test setup assumes the latest exported schema (including IsEnded, dates and IsCurriculumComplete).

## Verification

The expected outcome is eight tests executed, zero failures/errors/skips. Live execution is required to verify this. The tests are based on the uploaded project and existing JUnit GUI harness. A successful compile does not prove the GUI workflows work.
