package com.highschoolportal.services;

import com.highschoolportal.repository.AttendanceRepository;
import com.highschoolportal.repository.AttendanceRepository.PendingAttendance;
import com.highschoolportal.services.AttendanceService.ReviewDecision;
import org.junit.jupiter.api.Test;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Tests teacher attendance listing and review behavior with an in-memory repository. */
class TeacherAttendanceServiceTest {
    /** Captures attendance repository calls and can simulate SQL failures. */
    private static class FakeRepository extends AttendanceRepository {
        int listCalls, reviewCalls, teacherID, attendanceID;
        String decision;
        SQLException failure;
        List<PendingAttendance> pending = List.of(new PendingAttendance(
                42, 7, 3, "Test Student", "MATH101", "Mathematics",
                "2026/2027", LocalDate.of(2026, 11, 23), 48, "Present"));

        /** Records the teacher lookup and returns configured pending entries.
         * @param teacherID teacher requesting pending attendance
         * @return configured pending attendance entries
         * @throws SQLException if a failure was configured
         */
        @Override public List<PendingAttendance> listPendingForTeacher(int teacherID)
                throws SQLException {
            listCalls++;
            this.teacherID = teacherID;
            if (failure != null) throw failure;
            return pending;
        }

        /** Records a review decision and optionally propagates a configured failure.
         * @param teacherID teacher reviewing the submission
         * @param attendanceID attendance submission being reviewed
         * @param decision approval or rejection value
         * @throws SQLException if a failure was configured
         */
        @Override public void reviewPendingAttendance(int teacherID, int attendanceID,
                String decision) throws SQLException {
            reviewCalls++;
            this.teacherID = teacherID;
            this.attendanceID = attendanceID;
            this.decision = decision;
            if (failure != null) throw failure;
        }
    }

    private final FakeRepository repo = new FakeRepository();
    private final AttendanceService service = new AttendanceService(repo);

    /** Verifies pending records and the requesting teacher ID are returned. */
    @Test void listsPendingAttendanceForTeacher() throws SQLException {
        assertEquals(repo.pending, service.listPendingForTeacher(5));
        assertEquals(5, repo.teacherID);
        assertEquals(1, repo.listCalls);
    }

    /** Verifies an empty repository result remains empty. */
    @Test void returnsEmptyPendingList() throws SQLException {
        repo.pending = List.of();
        assertTrue(service.listPendingForTeacher(5).isEmpty());
        assertEquals(1, repo.listCalls);
    }

    /** Verifies invalid teacher IDs are rejected without repository calls. */
    @Test void rejectsInvalidTeacherWhenListing() {
        for (int id : new int[]{0, -1}) {
            assertThrows(IllegalArgumentException.class, () -> service.listPendingForTeacher(id));
        }
        assertEquals(0, repo.listCalls);
    }

    /** Verifies an approval decision is forwarded to the repository. */
    @Test void approvesAttendance() throws SQLException {
        service.reviewAttendance(5, 42, ReviewDecision.Approved);
        assertEquals(1, repo.reviewCalls);
        assertEquals(5, repo.teacherID);
        assertEquals(42, repo.attendanceID);
        assertEquals("Approved", repo.decision);
    }

    /** Verifies a rejection decision is forwarded to the repository. */
    @Test void rejectsAttendance() throws SQLException {
        service.reviewAttendance(5, 42, ReviewDecision.Rejected);
        assertEquals(1, repo.reviewCalls);
        assertEquals(5, repo.teacherID);
        assertEquals(42, repo.attendanceID);
        assertEquals("Rejected", repo.decision);
    }

    /** Verifies invalid teacher IDs are rejected before attendance review. */
    @Test void rejectsInvalidTeacherWhenReviewing() {
        for (int id : new int[]{0, -1}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.reviewAttendance(id, 42, ReviewDecision.Approved));
        }
        assertEquals(0, repo.reviewCalls);
    }

    /** Verifies invalid attendance IDs are rejected before repository access. */
    @Test void rejectsInvalidAttendanceID() {
        for (int id : new int[]{0, -1}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.reviewAttendance(5, id, ReviewDecision.Approved));
        }
        assertEquals(0, repo.reviewCalls);
    }

    /** Verifies a missing review decision is rejected. */
    @Test void rejectsMissingDecision() {
        assertThrows(IllegalArgumentException.class,
                () -> service.reviewAttendance(5, 42, null));
        assertEquals(0, repo.reviewCalls);
    }

    /** Verifies a listing SQL failure is propagated unchanged. */
    @Test void propagatesListingFailure() {
        repo.failure = new SQLException("Database unavailable");
        assertSame(repo.failure, assertThrows(SQLException.class,
                () -> service.listPendingForTeacher(5)));
        assertEquals(1, repo.listCalls);
    }

    /** Verifies a review SQL failure is propagated unchanged. */
    @Test void propagatesReviewFailure() {
        repo.failure = new SQLException("Attendance no longer pending or not accessible");
        assertSame(repo.failure, assertThrows(SQLException.class,
                () -> service.reviewAttendance(5, 42, ReviewDecision.Approved)));
        assertEquals(1, repo.reviewCalls);
    }
}
