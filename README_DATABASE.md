# HSPS database setup

## Requirements

- Java 21, Maven, MariaDB 11.8 (source server: 11.8.6).
- Access to an **empty database** and a database user with permissions to create and alter tables and read/write records.
- For the university server, use the existing SSH tunnel. Do not import the setup over the team's populated `xbb24198` database.

## Import and launch

1. In phpMyAdmin select an empty database allocated for demonstration, click Import, select `HSPS_Setup.sql`, choose SQL and run the import once. The script does not create or drop databases or replace existing tables. DDL auto-commits in MariaDB; if import fails, use a new empty database or ask its owner to reset it.
2. In the project root create a private `.env` file with the following values, substituting the actual database name, user and password. Never commit `.env`.

```dotenv
DB_HOST=127.0.0.1
DB_PORT=3307
DB_NAME=your_empty_database
DB_USER=your_database_user
DB_PASSWORD=your_database_password
```

Port 3307 assumes the university SSH tunnel is running; for a local MariaDB use its actual port (normally 3306). For an authorised university account, the tunnel command is:

```powershell
ssh -N -o ExitOnForwardFailure=yes -L 127.0.0.1:3307:devweb2026.cis.strath.ac.uk:3306 YOUR_DS_USERNAME@cafe.cis.strath.ac.uk
```

3. From the project root run:

```powershell
mvn compile exec:java "-Dexec.mainClass=com.highschoolportal.app.App"
```

## Demonstration accounts

These are synthetic, public demonstration credentials, not database credentials. Use only in an isolated demo environment.

| Role | Email | Password |
|---|---|---|
| Admin | admin@hsps-demo.example | `HSPS!Admin2026` |
| Manager | manager@hsps-demo.example | `HSPS!Manager2026` |
| Teacher | teacher@hsps-demo.example | `HSPS!Teacher2026` |
| Student | student@hsps-demo.example | `HSPS!Student2026` |

The manager is an approved super manager. All four accounts are active and do not require a password change at first login. The school is approved. The student is enrolled in grade 10 with two core subjects assigned to the teacher. Attendance includes approved and pending entries; the exam period is open, and the second exam series has no marks so it can be demonstrated. The academic year dates are relative to import date. Password-reset requests, remember-me tokens and teaching materials are intentionally empty; material paths require actual files.

## Existing BCrypt utility

The project already provides `src/main/java/com/highschoolportal/utils/HashedPasswordGenerator.java` using `at.favre.lib:bcrypt:0.10.2` and cost 12. Run from the root:

```powershell
mvn compile exec:java "-Dexec.mainClass=com.highschoolportal.utils.HashedPasswordGenerator"
```

Enter a password. The utility prints the plaintext, the generated hash and a verification result. Use only in a private terminal; copy the hash, not the plaintext, into `Credentials.PasswordHash` when provisioning an account. A role-specific user record must also reference that credentials ID. The demo hashes were independently generated and checked with BCrypt cost 12; the Java login flow has not yet been tested against this seed.

## Verification

After import, execute these read-only queries in phpMyAdmin:

```sql
SELECT COUNT(*) AS tables_count FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE';
SELECT Role, COUNT(*) AS accounts FROM Credentials GROUP BY Role;
SELECT Name, Status FROM School;
SELECT COUNT(*) AS attendance_rows FROM Attendance;
SELECT COUNT(*) AS exam_marks FROM ExamMark;
```

Expected: 18 tables, one account per role, one approved school, three attendance rows, two exam marks. Then log in with each of the four demo accounts and verify its homepage. Check the teacher's assigned subjects and exam marks, the student's enrolment and attendance, and the administrator's approved-school list.

## Schema provenance and limitations

Based on the structure-only phpMyAdmin export dated 2026-12-03. All 18 table definitions, keys, foreign keys and auto-increment columns are retained. For tables with implicit engine/charset in the export, the setup explicitly selects InnoDB and the same utf8mb4 collation as the other exported tables. No live rows, real passwords, existing hashes or tokens are copied. No MariaDB import or live login has been performed in the preparation environment. The setup is not a migration for a populated schema.
