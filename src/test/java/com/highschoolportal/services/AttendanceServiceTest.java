package com.highschoolportal.services;

import com.highschoolportal.repository.AttendanceRepository;
import org.junit.jupiter.api.Test;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies attendance submission validation, ISO-week calculation, and subject listing
 * using an in-memory repository substitute.
 */
class AttendanceServiceTest {
    /** Captures attendance submissions and supplies a fixed enrolled subject. */
    static class FakeRepository extends AttendanceRepository {
        int calls;
        int studentID, detailID, week;
        String status;
        /** Records the submitted values and returns a stable attendance identifier.
         * @param studentID student submitting attendance
         * @param detailID enrollment detail being marked
         * @param sessionDate attendance date
         * @param weekNumber ISO week number
         * @param status attendance status
         * @return stable test attendance ID
         */
        @Override public int insertPendingAttendance(int studentID, int detailID,
                LocalDate sessionDate, int weekNumber, String status) {
            calls++;
            this.studentID = studentID;
            this.detailID = detailID;
            this.week = weekNumber;
            this.status = status;
            return 42;
        }
        /** Supplies one enrolled subject without accessing a database.
         * @param studentID student whose enrollment is requested
         * @return the test subject list
         */
        @Override public List<EnrolledSubject> listEnrolledSubjects(int studentID) {
            return List.of(new EnrolledSubject(7, "MATH101", "Mathematics", "2026/2027"));
        }
    }
    private final FakeRepository repo = new FakeRepository();
    private final AttendanceService service = new AttendanceService(repo,
            Clock.fixed(Instant.parse("2026-11-25T12:00:00Z"), ZoneOffset.UTC));

    /** Verifies submission forwards the student, enrollment, status, and ISO week. */
    @Test void submitsPendingAttendanceWithIsoWeek() throws SQLException {
        assertEquals(42, service.recordAttendance(3, 7, LocalDate.of(2026, 11, 23),
                AttendanceService.AttendanceStatus.Present));
        assertEquals(1, repo.calls);
        assertEquals(3, repo.studentID);
        assertEquals(7, repo.detailID);
        assertEquals(48, repo.week);
        assertEquals("Present", repo.status);
    }

    /** Verifies a nonpositive student ID is rejected before repository access. */
    @Test void rejectsInvalidStudent() {
        assertThrows(IllegalArgumentException.class,
                () -> service.recordAttendance(0, 7, LocalDate.of(2026, 11, 23),
                        AttendanceService.AttendanceStatus.Late));
        assertEquals(0, repo.calls);
    }

    /** Verifies a nonpositive enrollment detail ID is rejected before repository access. */
    @Test void rejectsInvalidEnrollment() {
        assertThrows(IllegalArgumentException.class,
                () -> service.recordAttendance(3, 0, LocalDate.of(2026, 11, 23),
                        AttendanceService.AttendanceStatus.Late));
        assertEquals(0, repo.calls);
    }

    /** Verifies attendance cannot be recorded for a future date. */
    @Test void rejectsFutureDate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.recordAttendance(3, 7, LocalDate.of(2026, 11, 26),
                        AttendanceService.AttendanceStatus.Absent));
        assertEquals(0, repo.calls);
    }

    /** Verifies null dates and statuses are rejected without submitting attendance. */
    @Test void rejectsNullDateOrStatus() {
        assertThrows(IllegalArgumentException.class,
                () -> service.recordAttendance(3, 7, null,
                        AttendanceService.AttendanceStatus.Absent));
        assertThrows(IllegalArgumentException.class,
                () -> service.recordAttendance(3, 7, LocalDate.of(2026, 11, 23), null));
        assertEquals(0, repo.calls);
    }

    /** Verifies enrolled subjects are returned and invalid student IDs are rejected. */
    @Test void listsEnrolledSubjects() throws SQLException {
        assertEquals("MATH101", service.listSubjects(3).getFirst().subjectCode());
        assertThrows(IllegalArgumentException.class, () -> service.listSubjects(-1));
    }
}
