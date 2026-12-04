package com.highschoolportal.repository;

import com.highschoolportal.database.MySQLConnect;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Database access for student attendance; ownership is checked in SQL, not only the UI. */
public class AttendanceRepository {
    /** Opens database connections for attendance queries. */
    @FunctionalInterface
    public interface ConnectionProvider {
        /**
         * Opens a database connection.
         *
         * @return open connection
         * @throws SQLException if a connection cannot be opened
         */
        Connection open() throws SQLException;
    }

    private final ConnectionProvider connections;

    /** Creates the repository using the application's default database connection. */
    public AttendanceRepository() {
        this(() -> MySQLConnect.getInstance().getConnection());
    }

    /**
     * Creates the repository with a connection provider.
     *
     * @param connections provider used to open database connections
     * @throws NullPointerException if {@code connections} is null
     */
    public AttendanceRepository(ConnectionProvider connections) {
        this.connections = java.util.Objects.requireNonNull(connections);
    }

    /** Subject offering attached to a student's enrollment detail. */
    public record EnrolledSubject(int detailID, String subjectCode,
                                  String subjectName, String academicYear) {}

    /**
     * Lists active student's enrolled subjects at an approved school.
     *
     * @param studentID student identifier
     * @return enrolled subject details ordered by academic year and code
     * @throws SQLException if the query fails
     */
    public List<EnrolledSubject> listEnrolledSubjects(int studentID) throws SQLException {
        String sql = """
            SELECT d.DetailID, subj.Code, subj.Name AS SubjectName, ay.Name AS YearName
            FROM Details d
            JOIN StudentAcademicYear enrol ON enrol.StudentAcademicYearID = d.StudentAcademicYearID
            JOIN Student student ON student.StudentID = enrol.StudentID
            JOIN Credentials credentials ON credentials.CredentialsID = student.CredentialsID
            JOIN SubjectAcademicYear offering ON offering.SubjectAcademicYearID = d.SubjectAcademicYearID
            JOIN Subject subj ON subj.SubjectID = offering.SubjectID
            JOIN AcademicYear ay ON ay.AcademicYearID = enrol.AcademicYearID
            JOIN School school ON school.SchoolID = student.SchoolID
            WHERE student.StudentID = ?
              AND credentials.Role = 'Student' AND credentials.Status = 'Active'
              AND school.Status = 'Approved'
              AND student.SchoolID = subj.SchoolID
              AND student.SchoolID = ay.SchoolID
              AND offering.AcademicYearID = enrol.AcademicYearID
            ORDER BY ay.Name DESC, subj.Code
            """;
        List<EnrolledSubject> result = new ArrayList<>();
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentID);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(new EnrolledSubject(rows.getInt("DetailID"),
                            rows.getString("Code"), rows.getString("SubjectName"),
                            rows.getString("YearName")));
                }
            }
        }
        return result;
    }

    /**
     * Inserts a pending record only when the active student owns the enrollment detail.
     *
     * @param studentID student identifier
     * @param detailID enrollment detail being marked
     * @param sessionDate class session date
     * @param weekNumber ISO week number for the session
     * @param status attendance status to save
     * @return generated attendance record identifier
     * @throws SQLException if the student is unauthorized or insertion fails
     */
    public int insertPendingAttendance(int studentID, int detailID,
                                       LocalDate sessionDate, int weekNumber,
                                       String status) throws SQLException {
        String sql = """
            INSERT INTO Attendance (DetailID, SessionDate, WeekNumber, Status, ApprovalStatus)
            SELECT d.DetailID, ?, ?, ?, 'Pending'
            FROM Details d
            JOIN StudentAcademicYear enrol ON enrol.StudentAcademicYearID = d.StudentAcademicYearID
            JOIN Student student ON student.StudentID = enrol.StudentID
            JOIN Credentials credentials ON credentials.CredentialsID = student.CredentialsID
            JOIN SubjectAcademicYear offering ON offering.SubjectAcademicYearID = d.SubjectAcademicYearID
            JOIN Subject subj ON subj.SubjectID = offering.SubjectID
            JOIN AcademicYear ay ON ay.AcademicYearID = enrol.AcademicYearID
            JOIN School school ON school.SchoolID = student.SchoolID
            WHERE student.StudentID = ? AND d.DetailID = ?
              AND credentials.Role = 'Student' AND credentials.Status = 'Active'
              AND school.Status = 'Approved'
              AND student.SchoolID = subj.SchoolID
              AND student.SchoolID = ay.SchoolID
              AND offering.AcademicYearID = enrol.AcademicYearID
              AND d.IsFrozen = 0
            """;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setDate(1, Date.valueOf(sessionDate));
            statement.setInt(2, weekNumber);
            statement.setString(3, status);
            statement.setInt(4, studentID);
            statement.setInt(5, detailID);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Student is not authorized to record attendance for this subject");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Attendance ID was not returned");
                return keys.getInt(1);
            }
        }
    }
    /** Attendance history entry with its current approval state. */
    public record AttendanceEntry(String subjectCode, String subjectName, String academicYear,
                                  LocalDate sessionDate, int weekNumber, String status,
                                  String approvalStatus) {}

    /**
     * Lists a student's attendance history for active, approved-school enrollments.
     *
     * @param studentID student identifier
     * @return attendance entries ordered newest session date first
     * @throws SQLException if the query fails
     */
    public List<AttendanceEntry> listHistory(int studentID) throws SQLException {
        String sql = """
            SELECT subj.Code, subj.Name AS SubjectName, ay.Name AS YearName,
                   a.SessionDate, a.WeekNumber, a.Status, a.ApprovalStatus
            FROM Attendance a
            JOIN Details d ON d.DetailID = a.DetailID
            JOIN StudentAcademicYear enrol ON enrol.StudentAcademicYearID = d.StudentAcademicYearID
            JOIN Student student ON student.StudentID = enrol.StudentID
            JOIN Credentials c ON c.CredentialsID = student.CredentialsID
            JOIN SubjectAcademicYear offering ON offering.SubjectAcademicYearID = d.SubjectAcademicYearID
            JOIN Subject subj ON subj.SubjectID = offering.SubjectID
            JOIN AcademicYear ay ON ay.AcademicYearID = enrol.AcademicYearID
            JOIN School school ON school.SchoolID = student.SchoolID
            WHERE student.StudentID = ? AND c.Role = 'Student' AND c.Status = 'Active'
              AND school.Status = 'Approved' AND student.SchoolID = subj.SchoolID
              AND student.SchoolID = ay.SchoolID AND offering.AcademicYearID = enrol.AcademicYearID
            ORDER BY a.SessionDate DESC, subj.Code
            """;
        List<AttendanceEntry> result = new ArrayList<>();
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentID);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(new AttendanceEntry(rows.getString("Code"), rows.getString("SubjectName"),
                            rows.getString("YearName"), rows.getDate("SessionDate").toLocalDate(),
                            rows.getInt("WeekNumber"), rows.getString("Status"), rows.getString("ApprovalStatus")));
                }
            }
        }
        return result;
    }

    /** Pending attendance submission shown to its assigned teacher for review. */
    public record PendingAttendance(int attendanceID, int detailID, int studentID,
                                    String studentName, String subjectCode, String subjectName,
                                    String academicYear, LocalDate sessionDate, int weekNumber,
                                    String status) {}

    /**
     * Lists only pending entries for the teacher's own assigned subject offerings.
     *
     * @param teacherID teacher identifier
     * @return pending attendance entries ordered newest first
     * @throws SQLException if the query fails
     */
    public List<PendingAttendance> listPendingForTeacher(int teacherID) throws SQLException {
        String sql = """
            SELECT a.AttendanceID, d.DetailID, student.StudentID,
                   CONCAT(student.FName, ' ', student.LName) AS StudentName,
                   subj.Code, subj.Name AS SubjectName, ay.Name AS YearName,
                   a.SessionDate, a.WeekNumber, a.Status
            FROM Attendance a
            JOIN Details d ON d.DetailID = a.DetailID
            JOIN StudentAcademicYear enrol ON enrol.StudentAcademicYearID = d.StudentAcademicYearID
            JOIN Student student ON student.StudentID = enrol.StudentID
            JOIN SubjectAcademicYear offering ON offering.SubjectAcademicYearID = d.SubjectAcademicYearID
            JOIN Subject subj ON subj.SubjectID = offering.SubjectID
            JOIN AcademicYear ay ON ay.AcademicYearID = enrol.AcademicYearID
            JOIN Teacher teacher ON teacher.TeacherID = offering.TeacherID
            JOIN Credentials c ON c.CredentialsID = teacher.CredentialsID
            JOIN School school ON school.SchoolID = teacher.SchoolID
            WHERE teacher.TeacherID = ? AND c.Role = 'Teacher' AND c.Status = 'Active'
              AND c.MustChangePassword = 0 AND school.Status = 'Approved'
              AND teacher.SchoolID = student.SchoolID AND teacher.SchoolID = subj.SchoolID
              AND teacher.SchoolID = ay.SchoolID AND offering.AcademicYearID = enrol.AcademicYearID
              AND a.ApprovalStatus = 'Pending' AND d.IsFrozen = 0
            ORDER BY a.SessionDate DESC, subj.Code, student.LName, student.FName, a.AttendanceID
            """;
        List<PendingAttendance> result = new ArrayList<>();
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, teacherID);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(new PendingAttendance(rows.getInt("AttendanceID"),
                            rows.getInt("DetailID"), rows.getInt("StudentID"),
                            rows.getString("StudentName"), rows.getString("Code"),
                            rows.getString("SubjectName"), rows.getString("YearName"),
                            rows.getDate("SessionDate").toLocalDate(), rows.getInt("WeekNumber"),
                            rows.getString("Status")));
                }
            }
        }
        return result;
    }

    /**
     * Changes a pending entry only if authorization and pending status still hold.
     *
     * @param teacherID reviewing teacher identifier
     * @param attendanceID attendance entry to review
     * @param decision {@code Approved} or {@code Rejected}
     * @throws IllegalArgumentException if the decision is neither supported value
     * @throws SQLException if authorization fails or the entry is no longer reviewable
     */
    public void reviewPendingAttendance(int teacherID, int attendanceID, String decision)
            throws SQLException {
        if (!"Approved".equals(decision) && !"Rejected".equals(decision)) {
            throw new IllegalArgumentException("Choose Approved or Rejected");
        }
        String sql = """
            UPDATE Attendance a
            JOIN Details d ON d.DetailID = a.DetailID
            JOIN StudentAcademicYear enrol ON enrol.StudentAcademicYearID = d.StudentAcademicYearID
            JOIN Student student ON student.StudentID = enrol.StudentID
            JOIN SubjectAcademicYear offering ON offering.SubjectAcademicYearID = d.SubjectAcademicYearID
            JOIN Subject subj ON subj.SubjectID = offering.SubjectID
            JOIN AcademicYear ay ON ay.AcademicYearID = enrol.AcademicYearID
            JOIN Teacher teacher ON teacher.TeacherID = offering.TeacherID
            JOIN Credentials c ON c.CredentialsID = teacher.CredentialsID
            JOIN School school ON school.SchoolID = teacher.SchoolID
            SET a.ApprovalStatus = ?
            WHERE teacher.TeacherID = ? AND c.Role = 'Teacher' AND c.Status = 'Active'
              AND c.MustChangePassword = 0 AND school.Status = 'Approved'
              AND teacher.SchoolID = student.SchoolID AND teacher.SchoolID = subj.SchoolID
              AND teacher.SchoolID = ay.SchoolID AND offering.AcademicYearID = enrol.AcademicYearID
              AND a.ApprovalStatus = 'Pending' AND d.IsFrozen = 0
              AND a.AttendanceID = ?
            """;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, decision);
            statement.setInt(2, teacherID);
            statement.setInt(3, attendanceID);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Attendance is unavailable, already reviewed, or not assigned to this teacher");
            }
        }
    }
}
