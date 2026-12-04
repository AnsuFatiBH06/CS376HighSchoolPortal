package com.highschoolportal.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.Subject;

/** Reads and confirms student curriculum selections in the database. */
public class StudentCurriculumRepository {

    /** Opens database connections for curriculum operations. */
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

    /** Academic-year requirements and completion state for a student curriculum. */
    public record CurriculumInfo(
            String academicYearName,
            int minOptionalSubjects,
            int maxOptionalSubjects,
            boolean ended,
            boolean complete) {
    }

    /** Creates the repository using the application's default database connection. */
    public StudentCurriculumRepository() {
        this(() -> MySQLConnect.getInstance().getConnection());
    }

    /**
     * Creates the repository with an explicit connection provider.
     *
     * @param connections source of database connections
     * @throws NullPointerException if {@code connections} is null
     */
    public StudentCurriculumRepository(ConnectionProvider connections) {
        this.connections = java.util.Objects.requireNonNull(connections);
    }

    /**
     * Retrieves curriculum requirements and completion state for the student's enrollment.
     *
     * @param studentID student identifier
     * @param academicYearID academic-year identifier
     * @return the year name, optional-subject bounds, ended flag, and completion flag
     * @throws SQLException if the enrollment is missing, requirements are unconfigured,
     *         or the query fails
     */
    public CurriculumInfo getCurriculumInfo(
            int studentID,
            int academicYearID) throws SQLException {

        String sql = """
                SELECT
                    ay.Name,
                    ay.MinOptionalSubjects,
                    ay.MaxOptionalSubjects,
                    ay.IsEnded,
                    say.IsCurriculumComplete
                FROM StudentAcademicYear say
                JOIN Student st
                    ON st.StudentID = say.StudentID
                JOIN AcademicYear ay
                    ON ay.AcademicYearID = say.AcademicYearID
                AND ay.SchoolID = st.SchoolID
                WHERE say.StudentID = ?
                AND say.AcademicYearID = ?
                """;

        try (Connection connection = connections.open();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentID);
            statement.setInt(2, academicYearID);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    throw new SQLException(
                            "You are not enrolled in the selected academic year.");
                }

                int minimum = result.getInt("MinOptionalSubjects");

                if (result.wasNull()) {
                    throw new SQLException(
                            "The minimum optional-subject requirement is not configured.");
                }

                int maximum = result.getInt("MaxOptionalSubjects");

                if (result.wasNull()) {
                    throw new SQLException(
                            "The maximum optional-subject requirement is not configured.");
                }

                validateOptionalSubjectRequirements(minimum, maximum);

                return new CurriculumInfo(
                        result.getString("Name"),
                        minimum,
                        maximum,
                        result.getBoolean("IsEnded"),
                        result.getBoolean("IsCurriculumComplete"));
            }
        }
    }

    /**
     * Lists core subjects assigned to the student's academic-year curriculum.
     *
     * @param studentID student identifier
     * @param academicYearID academic-year identifier
     * @return core subjects ordered by subject code
     * @throws SQLException if the query fails
     */
    public List<Subject> getCoreSubjects(
            int studentID,
            int academicYearID) throws SQLException {

        String sql = """
                SELECT
                    s.SubjectID,
                    s.Name,
                    s.Code,
                    s.SchoolID
                FROM StudentAcademicYear enrol
                JOIN Student st
                    ON st.StudentID = enrol.StudentID
                JOIN AcademicYear ay
                    ON ay.AcademicYearID = enrol.AcademicYearID
                  AND ay.SchoolID = st.SchoolID
                JOIN Details d
                    ON d.StudentAcademicYearID = enrol.StudentAcademicYearID
                JOIN SubjectAcademicYear offering
                    ON offering.SubjectAcademicYearID = d.SubjectAcademicYearID
                JOIN Subject s
                    ON s.SubjectID = offering.SubjectID
                WHERE enrol.StudentID = ?
                  AND s.SchoolID = st.SchoolID
                  AND enrol.AcademicYearID = ?
                  AND offering.AcademicYearID = enrol.AcademicYearID
                  AND offering.IsCore = TRUE
                ORDER BY s.Code
                """;

        return getSubjects(sql, studentID, academicYearID);
    }

    /**
     * Lists optional subjects already saved in the student's curriculum.
     *
     * @param studentID student identifier
     * @param academicYearID academic-year identifier
     * @return selected optional subjects ordered by subject code
     * @throws SQLException if the query fails
     */
    public List<Subject> getSelectedSubjects(
            int studentID,
            int academicYearID) throws SQLException {

        String sql = """
                SELECT
                    s.SubjectID,
                    s.Name,
                    s.Code,
                    s.SchoolID
                FROM StudentAcademicYear enrol
                JOIN Student st
                    ON st.StudentID = enrol.StudentID
                JOIN AcademicYear ay
                    ON ay.AcademicYearID = enrol.AcademicYearID
                  AND ay.SchoolID = st.SchoolID
                JOIN Details d
                    ON d.StudentAcademicYearID = enrol.StudentAcademicYearID
                JOIN SubjectAcademicYear offering
                    ON offering.SubjectAcademicYearID = d.SubjectAcademicYearID
                JOIN Subject s
                    ON s.SubjectID = offering.SubjectID
                WHERE enrol.StudentID = ?
                  AND s.SchoolID = st.SchoolID
                  AND enrol.AcademicYearID = ?
                  AND offering.AcademicYearID = enrol.AcademicYearID
                  AND offering.IsCore = FALSE
                ORDER BY s.Code
                """;

        return getSubjects(sql, studentID, academicYearID);
    }

    /**
     * Lists unselected optional subjects for an incomplete, unended enrollment.
     *
     * @param studentID student identifier
     * @param academicYearID academic-year identifier
     * @return available optional subjects ordered by subject code
     * @throws SQLException if the query fails
     */
    public List<Subject> getAvailableOptionals(
            int studentID,
            int academicYearID) throws SQLException {

        String sql = """
                SELECT
                    s.SubjectID,
                    s.Name,
                    s.Code,
                    s.SchoolID
                FROM StudentAcademicYear enrol
                JOIN Student st
                    ON st.StudentID = enrol.StudentID
                JOIN AcademicYear ay
                    ON ay.AcademicYearID = enrol.AcademicYearID
                JOIN SubjectAcademicYear offering
                    ON offering.AcademicYearID = enrol.AcademicYearID
                JOIN Subject s
                    ON s.SubjectID = offering.SubjectID
                WHERE enrol.StudentID = ?
                  AND enrol.AcademicYearID = ?
                  AND offering.IsCore = FALSE
                  AND ay.IsEnded = FALSE
                  AND enrol.IsCurriculumComplete = FALSE
                  AND s.SchoolID = st.SchoolID
                  AND ay.SchoolID = st.SchoolID
                  AND NOT EXISTS (
                      SELECT 1
                      FROM Details d
                      WHERE d.StudentAcademicYearID =
                            enrol.StudentAcademicYearID
                        AND d.SubjectAcademicYearID =
                            offering.SubjectAcademicYearID
                  )
                ORDER BY s.Code
                """;

        return getSubjects(sql, studentID, academicYearID);
    }

    /**
     * Executes a student/year-scoped subject query and maps each row to a subject.
     *
     * @param sql subject query with student and academic-year placeholders
     * @param studentID student identifier to bind
     * @param academicYearID academic-year identifier to bind
     * @return mapped subjects
     * @throws SQLException if the query or row mapping fails
     */
    private List<Subject> getSubjects(
            String sql,
            int studentID,
            int academicYearID) throws SQLException {

        List<Subject> subjects = new ArrayList<>();

        try (Connection connection = connections.open();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentID);
            statement.setInt(2, academicYearID);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    subjects.add(new Subject(
                            result.getInt("SubjectID"),
                            result.getString("Name"),
                            result.getString("Code"),
                            result.getInt("SchoolID")));
                }
            }
        }

        return subjects;
    }

    /**
     * Validates and saves optional subject selections, then marks the curriculum
     * complete in one transaction.
     *
     * @param studentID student identifier
     * @param academicYearID academic-year identifier
     * @param selectedSubjectIDs optional subject IDs to add
     * @return {@code true} when the selections are committed and the curriculum is complete
     * @throws IllegalArgumentException if IDs or selections are invalid, duplicated,
     *         outside the allowed subject-count range, or already selected
     * @throws IllegalStateException if the year ended or curriculum is already complete
     * @throws SQLException if enrollment, configured rules, subject availability, or
     *         database operations are invalid
     */
    public boolean confirmCurriculum(
            int studentID,
            int academicYearID,
            List<Integer> selectedSubjectIDs) throws SQLException {

        if (studentID <= 0 || academicYearID <= 0) {
            throw new IllegalArgumentException(
                    "A valid student and academic year are required.");
        }

        if (selectedSubjectIDs == null) {
            throw new IllegalArgumentException(
                    "A subject selection is required.");
        }

        Set<Integer> uniqueSubjectIDs = new LinkedHashSet<>(selectedSubjectIDs);

        if (uniqueSubjectIDs.size() != selectedSubjectIDs.size()) {
            throw new IllegalArgumentException(
                    "The same subject cannot be selected more than once.");
        }

        for (int subjectID : uniqueSubjectIDs) {
            if (subjectID <= 0) {
                throw new IllegalArgumentException(
                        "An invalid subject was selected.");
            }
        }

        try (Connection connection = connections.open()) {

            connection.setAutoCommit(false);

            try {

                int studentAcademicYearID;
                int schoolID;
                String studentName;
                String academicYearName;
                int minimum;
                int maximum;
                boolean ended;
                boolean complete;

                // Lock the student's enrolment while confirming the curriculum.
                String enrolmentSQL = """
                        SELECT
                            enrol.StudentAcademicYearID,
                            st.SchoolID,
                            CONCAT(st.FName, ' ', st.LName) AS StudentName,
                            ay.Name AS AcademicYearName,
                            ay.MinOptionalSubjects,
                            ay.MaxOptionalSubjects,
                            ay.IsEnded,
                            enrol.IsCurriculumComplete
                        FROM StudentAcademicYear enrol
                        JOIN Student st
                            ON st.StudentID = enrol.StudentID
                        JOIN AcademicYear ay
                            ON ay.AcademicYearID = enrol.AcademicYearID
                        WHERE enrol.StudentID = ?
                          AND enrol.AcademicYearID = ?
                          AND ay.SchoolID = st.SchoolID
                        FOR UPDATE
                        """;

                try (PreparedStatement statement = connection.prepareStatement(enrolmentSQL)) {

                    statement.setInt(1, studentID);
                    statement.setInt(2, academicYearID);

                    try (ResultSet result = statement.executeQuery()) {

                        if (!result.next()) {
                            throw new SQLException(
                                    "You are not enrolled in the selected academic year.");
                        }

                        studentAcademicYearID = result.getInt("StudentAcademicYearID");

                        schoolID = result.getInt("SchoolID");
                        studentName = result.getString("StudentName");
                        academicYearName = result.getString("AcademicYearName");

                        minimum = result.getInt("MinOptionalSubjects");

                        if (result.wasNull()) {
                            throw new SQLException(
                                    "The minimum optional-subject requirement is not configured.");
                        }

                        maximum = result.getInt("MaxOptionalSubjects");

                        if (result.wasNull()) {
                            throw new SQLException(
                                    "The maximum optional-subject requirement is not configured.");
                        }

                        validateOptionalSubjectRequirements(minimum, maximum);

                        ended = result.getBoolean("IsEnded");
                        complete = result.getBoolean("IsCurriculumComplete");
                    }
                }

                if (ended) {
                    throw new IllegalStateException(
                            "This academic year has ended.");
                }

                if (complete) {
                    throw new IllegalStateException(
                            "Your curriculum has already been confirmed.");
                }

                // Count the optional subjects that are already saved.
                String countSQL = """
                        SELECT COUNT(*)
                        FROM Details d
                        JOIN SubjectAcademicYear offering
                            ON offering.SubjectAcademicYearID =
                               d.SubjectAcademicYearID
                        WHERE d.StudentAcademicYearID = ?
                          AND offering.IsCore = FALSE
                          AND offering.AcademicYearID = ?
                        """;

                int existingCount;

                try (PreparedStatement statement = connection.prepareStatement(countSQL)) {

                    statement.setInt(1, studentAcademicYearID);
                    statement.setInt(2, academicYearID);

                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        existingCount = result.getInt(1);
                    }
                }

                int totalCount = existingCount + uniqueSubjectIDs.size();

                if (totalCount < minimum) {
                    throw new IllegalArgumentException(
                            "You must select at least "
                                    + minimum + " optional subjects.");
                }

                if (totalCount > maximum) {
                    throw new IllegalArgumentException(
                            "You can select no more than "
                                    + maximum + " optional subjects.");
                }

                // Validate and save every newly selected optional subject.
                String subjectSQL = """
                        SELECT
                            offering.SubjectAcademicYearID,
                            s.Name
                        FROM SubjectAcademicYear offering
                        JOIN Subject s
                            ON s.SubjectID = offering.SubjectID
                        WHERE offering.SubjectID = ?
                          AND offering.AcademicYearID = ?
                          AND offering.IsCore = FALSE
                          AND s.SchoolID = ?
                        FOR UPDATE
                        """;

                String insertSQL = """
                        INSERT INTO Details
                        (
                            StudentAcademicYearID,
                            SubjectAcademicYearID,
                            StudentNameSnapshot,
                            TeacherNameSnapshot,
                            SubjectNameSnapshot,
                            AcademicYearNameSnapshot,
                            AttendancePercentage,
                            FinalMark,
                            ResultStatus,
                            IsFrozen
                        )
                        VALUES (?, ?, ?, NULL, ?, ?, NULL, NULL, 'Incomplete', FALSE)
                        """;

                for (int subjectID : uniqueSubjectIDs) {

                    int offeringID;
                    String subjectName;

                    try (PreparedStatement statement = connection.prepareStatement(subjectSQL)) {

                        statement.setInt(1, subjectID);
                        statement.setInt(2, academicYearID);
                        statement.setInt(3, schoolID);

                        try (ResultSet result = statement.executeQuery()) {

                            if (!result.next()) {
                                throw new IllegalArgumentException(
                                        "One of the selected subjects is not an available optional subject.");
                            }

                            offeringID = result.getInt("SubjectAcademicYearID");

                            subjectName = result.getString("Name");
                        }
                    }

                    // Prevent saving an optional subject that was already selected.
                    String duplicateSQL = """
                            SELECT 1
                            FROM Details
                            WHERE StudentAcademicYearID = ?
                              AND SubjectAcademicYearID = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(duplicateSQL)) {

                        statement.setInt(1, studentAcademicYearID);
                        statement.setInt(2, offeringID);

                        try (ResultSet result = statement.executeQuery()) {
                            if (result.next()) {
                                throw new IllegalArgumentException(
                                        "A selected subject is already in your curriculum.");
                            }
                        }
                    }

                    try (PreparedStatement statement = connection.prepareStatement(insertSQL)) {

                        statement.setInt(1, studentAcademicYearID);
                        statement.setInt(2, offeringID);
                        statement.setString(3, studentName);
                        statement.setString(4, subjectName);
                        statement.setString(5, academicYearName);

                        statement.executeUpdate();
                    }
                }

                // Mark the curriculum as complete without changing qualification status.
                String updateSQL = """
                        UPDATE StudentAcademicYear
                        SET IsCurriculumComplete = TRUE
                        WHERE StudentAcademicYearID = ?
                        """;

                try (PreparedStatement statement = connection.prepareStatement(updateSQL)) {

                    statement.setInt(1, studentAcademicYearID);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "The curriculum completion status could not be saved.");
                    }
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException | Error exception) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }

                throw exception;

            }
        }
    }

    /**
     * Ensures optional-subject limits are configured and internally consistent.
     *
     * @param minimum minimum allowed or required optional-subject count
     * @param maximum maximum optional-subject count
     * @throws SQLException if either value is negative or minimum exceeds maximum
     */
    private static void validateOptionalSubjectRequirements(
            int minimum,
            int maximum) throws SQLException {

        if (minimum < 0 || maximum < 0 || minimum > maximum) {
            throw new SQLException(
                    "The academic year's optional-subject requirements are invalid.");
        }
    }
}
