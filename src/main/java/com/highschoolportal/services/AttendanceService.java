package com.highschoolportal.services;

import com.highschoolportal.repository.AttendanceRepository;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.List;
import java.util.Objects;

/** UR-F36: students record attendance for their own enrolled subjects. */
public class AttendanceService {
    /** Attendance states a student may submit for a class session. */
    public enum AttendanceStatus { Present, Late, Absent }

    private final AttendanceRepository repository;
    private final Clock clock;

    /** Creates a service using the default repository and system clock. */
    public AttendanceService() {
        this(new AttendanceRepository(), Clock.systemDefaultZone());
    }

    /**
     * Creates a service using the supplied repository and the system clock.
     *
     * @param repository repository used to access attendance records
     */
    public AttendanceService(AttendanceRepository repository) {
        this(repository, Clock.systemDefaultZone());
    }

    /**
     * Creates a service with an explicit repository and clock.
     *
     * @param repository repository used to access attendance records
     * @param clock clock used to reject attendance dates in the future
     * @throws NullPointerException if either dependency is {@code null}
     */
    public AttendanceService(AttendanceRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Lists the enrolled subjects for which a student can record attendance.
     *
     * @param studentID logged-in student's identifier
     * @return the student's enrolled subject details
     * @throws IllegalArgumentException if the student ID is not positive
     * @throws SQLException if the repository cannot retrieve the subjects
     */
    public List<AttendanceRepository.EnrolledSubject> listSubjects(int studentID) throws SQLException {
        if (studentID <= 0) throw new IllegalArgumentException("A logged-in student is required");
        return repository.listEnrolledSubjects(studentID);
    }

    /**
     * Submits pending attendance for an enrolled subject and date.
     *
     * @param studentID logged-in student's identifier
     * @param detailID enrollment detail being marked
     * @param sessionDate date of the class session
     * @param status attendance status selected by the student
     * @return the generated attendance record identifier
     * @throws IllegalArgumentException if an ID is invalid, the date is null or in the future,
     *         or no status is supplied
     * @throws SQLException if the repository cannot insert the attendance record
     */
    public int recordAttendance(int studentID, int detailID, LocalDate sessionDate,
                                AttendanceStatus status) throws SQLException {
        if (studentID <= 0 || detailID <= 0) {
            throw new IllegalArgumentException("A logged-in student and enrolled subject are required");
        }
        if (sessionDate == null || sessionDate.isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("Attendance date must not be in the future");
        }
        if (status == null) throw new IllegalArgumentException("Choose an attendance status");
        int weekNumber = sessionDate.get(WeekFields.ISO.weekOfWeekBasedYear());
        return repository.insertPendingAttendance(studentID, detailID,
                sessionDate, weekNumber, status.name());
    }
    /**
     * Lists the attendance history belonging to a student.
     *
     * @param studentID logged-in student's identifier
     * @return the student's attendance history
     * @throws IllegalArgumentException if the student ID is not positive
     * @throws SQLException if the repository cannot retrieve the history
     */
    public List<AttendanceRepository.AttendanceEntry> listHistory(int studentID) throws SQLException {
        if (studentID <= 0) throw new IllegalArgumentException("A logged-in student is required");
        return repository.listHistory(studentID);
    }

    /** Decisions a teacher may apply to a pending attendance submission. */
    public enum ReviewDecision { Approved, Rejected }

    /**
     * Lists pending attendance submissions for the teacher's assigned subjects.
     *
     * @param teacherID logged-in teacher's identifier
     * @return the teacher's pending submissions
     * @throws IllegalArgumentException if the teacher ID is not positive
     * @throws SQLException if the repository cannot retrieve submissions
     */
    public List<AttendanceRepository.PendingAttendance> listPendingForTeacher(int teacherID)
            throws SQLException {
        if (teacherID <= 0) throw new IllegalArgumentException("A logged-in teacher is required");
        return repository.listPendingForTeacher(teacherID);
    }

    /**
     * Approves or rejects a pending attendance submission.
     *
     * @param teacherID logged-in teacher's identifier
     * @param attendanceID attendance record to review
     * @param decision decision to apply
     * @throws IllegalArgumentException if an ID is invalid or decision is null
     * @throws SQLException if the record is unavailable or cannot be updated
     */
    public void reviewAttendance(int teacherID, int attendanceID, ReviewDecision decision)
            throws SQLException {
        if (teacherID <= 0 || attendanceID <= 0) {
            throw new IllegalArgumentException("A logged-in teacher and attendance record are required");
        }
        if (decision == null) throw new IllegalArgumentException("Choose an approval decision");
        repository.reviewPendingAttendance(teacherID, attendanceID, decision.name());
    }
}
