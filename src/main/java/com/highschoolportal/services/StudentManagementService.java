package com.highschoolportal.services;

import java.io.File;
import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.IncompleteCurriculumStudent;
import com.highschoolportal.model.StudentEnrollmentRequest;
import com.highschoolportal.model.StudentImportResult;
import com.highschoolportal.model.StudentSummary;

import at.favre.lib.crypto.bcrypt.BCrypt;

/** Creates, enrolls, searches, and manages student records and curriculum status. */
public class StudentManagementService {

    private static final long MAX_CSV_SIZE_BYTES = 1_000_000;
    private static final int MAX_CSV_STUDENTS = 500;

    /**
     * Creates a student account, enrolls the student, and adds core subjects atomically.
     *
     * @param managerID manager creating the student
     * @param request student name, date of birth, and selected academic year
     * @return the new student's identifier
     * @throws IllegalArgumentException if the request is invalid or the manager/year
     *         is not associated with a school
     * @throws SQLException if account creation or enrollment fails
     */
    public int createStudentAndEnroll(int managerID, StudentEnrollmentRequest request)
            throws SQLException {

        // Validate the student details entered by the Manager
        String validationError = validateStudentEnrollmentDetails(
                request.getFirstName(),
                request.getLastName(),
                request.getDateOfBirth(),
                request.getAcademicYearID()
        );

        // Stop the process if the Manager entered invalid details
        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        // Find the logged-in Manager's school
        int schoolID = findManagerSchoolID(managerID);

        // Find the school's email domain
        String emailDomain = findSchoolEmailDomain(schoolID);

        // Generate the student's school email
        String email = generateStudentEmail(
                request.getFirstName(),
                request.getLastName(),
                emailDomain
        );

        // Use the student's date of birth as the temporary password
        String temporaryPassword = request.getDateOfBirth();

        // Hash the temporary password before storing it
        String passwordHash = BCrypt.withDefaults()
                .hashToString(12, temporaryPassword.toCharArray());

        // Convert the date of birth into an SQL date
        Date dateOfBirth = Date.valueOf(LocalDate.parse(request.getDateOfBirth()));

        try (Connection connection = MySQLConnect.getInstance().getConnection()) {

            // Stop automatic commits so that all changes can be undone if needed
            connection.setAutoCommit(false);

            try {
                // Make sure the selected academic year belongs to the Manager's school
                ensureAcademicYearBelongsToSchool(
                        connection,
                        request.getAcademicYearID(),
                        schoolID
                );

                // Create the student's login credentials
                int credentialsID = createStudentCredentials(connection, passwordHash);

                // Create the student record
                int studentID = createStudent(
                        connection,
                        request.getFirstName(),
                        request.getLastName(),
                        email,
                        dateOfBirth,
                        schoolID,
                        credentialsID
                );

                // Enroll the student in the selected academic year
                int studentAcademicYearID = createStudentAcademicYear(
                        connection,
                        studentID,
                        request.getAcademicYearID()
                );

                // Add all core subjects to the student's curriculum
                addCoreSubjectsToCurriculum(
                        connection,
                        studentAcademicYearID,
                        request.getAcademicYearID(),
                        request.getFirstName() + " " + request.getLastName(),
                        findAcademicYearName(connection, request.getAcademicYearID())
                );

                // Save all database changes permanently
                connection.commit();

                // Return the new student's ID
                return studentID;

            } catch (Exception e) {

                // Undo all database changes if any part of the process fails
                connection.rollback();

                if (e instanceof SQLException sqlException) {
                    throw sqlException;
                }

                throw new SQLException("Student account creation failed", e);

            } finally {
                // Restore automatic committing
                connection.setAutoCommit(true);
            }
        }
    }

    /**
     * Lists students and their academic-year status in the manager's school.
     *
     * @param managerID logged-in manager identifier
     * @return student summaries ordered by student ID
     * @throws IllegalArgumentException if the manager is not associated with a school
     * @throws SQLException if student data cannot be retrieved
     */
    public List<StudentSummary> getAllStudents(int managerID) throws SQLException {

        // A valid manager ID is required before connecting to the database
        if (managerID <= 0) {
            throw new IllegalArgumentException("A logged-in School Manager is required");
        }

        // Find the Manager's school so that only their own students are displayed
        int schoolID = findManagerSchoolID(managerID);

        String sql = """
                SELECT DISTINCT
                    s.StudentID,
                    CONCAT(s.FName, ' ', s.LName) AS StudentName,
                    s.Email,
                    s.DOB,
                    ay.Name AS AcademicYearName,
                    say.CertificateStatus
                FROM Student s
                JOIN StudentAcademicYear say ON say.StudentID = s.StudentID
                JOIN AcademicYear ay ON ay.AcademicYearID = say.AcademicYearID
                WHERE s.SchoolID = ?
                ORDER BY s.StudentID ASC
                """;

        List<StudentSummary> students = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Date dob = result.getDate("DOB");
                    LocalDate localDob = dob != null ? dob.toLocalDate() : null;
                    
                    students.add(new StudentSummary(
                            result.getInt("StudentID"),
                            result.getString("StudentName"),
                            result.getString("Email"),
                            localDob,
                            result.getString("AcademicYearName"),
                            result.getString("CertificateStatus")
                    ));
                }
            }
        }

        return students;
    }

    /**
     * Validates the student details entered by a School Manager.
     *
     * Checks names, ISO date of birth, and academic-year selection.
     *
     * @param firstName student's first name
     * @param lastName student's last name
     * @param dateOfBirth date in {@code YYYY-MM-DD} format
     * @param academicYearID selected academic-year identifier
     * @return {@code null} when valid, otherwise the first validation message
     */
    static String validateStudentEnrollmentDetails(String firstName, String lastName,
                                                   String dateOfBirth, int academicYearID) {

        // The first name cannot be empty
        if (firstName == null || firstName.isBlank()) {
            return "Enter the student's first name";
        }

        // The first name must contain only letters, spaces, hyphens and apostrophes
        if (!firstName.matches("[A-Za-zÀ-ÖØ-öø-ÿ' -]+")) {
            return "First name contains invalid characters";
        }

        // The last name cannot be empty
        if (lastName == null || lastName.isBlank()) {
            return "Enter the student's last name";
        }

        // The last name must contain only letters, spaces, hyphens and apostrophes
        if (!lastName.matches("[A-Za-zÀ-ÖØ-öø-ÿ' -]+")) {
            return "Last name contains invalid characters";
        }

        // The date of birth cannot be empty
        if (dateOfBirth == null || dateOfBirth.isBlank()) {
            return "Enter the student's date of birth";
        }

        // The date must use the YYYY-MM-DD format
        try {
            LocalDate.parse(dateOfBirth);
        } catch (DateTimeParseException exception) {
            return "Enter the date of birth in YYYY-MM-DD format";
        }

        // A valid academic year must be selected
        if (academicYearID <= 0) {
            return "Select an academic year";
        }

        // The details are valid
        return null;
    }

    /**
     * Looks up the school associated with a manager.
     *
     * @param managerID manager identifier
     * @return associated school identifier
     * @throws IllegalArgumentException if the manager is missing or unassigned to a school
     * @throws SQLException if the lookup fails
     */
    private int findManagerSchoolID(int managerID) throws SQLException {

        String sql = "SELECT SchoolID FROM Manager WHERE ManagerID = ?";

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, managerID);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || result.getObject("SchoolID") == null) {
                    throw new IllegalArgumentException(
                            "The logged-in Manager is not linked to a school");
                }

                return result.getInt("SchoolID");
            }
        }
    }

    /**
     * Retrieves and trims the configured email domain for a school.
     *
     * @param schoolID school identifier
     * @return configured school email domain
     * @throws IllegalArgumentException if the school is missing or has no domain
     * @throws SQLException if the lookup fails
     */
    private String findSchoolEmailDomain(int schoolID) throws SQLException {

        String sql = "SELECT EmailDomain FROM School WHERE SchoolID = ?";

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("The school was not found");
                }

                String emailDomain = result.getString("EmailDomain");

                if (emailDomain == null || emailDomain.isBlank()) {
                    throw new IllegalArgumentException(
                            "The school does not have an email domain configured");
                }

                return emailDomain.trim();
            }
        }
    }

    /**
     * Builds a lowercase {@code first.last@domain} address from the supplied names.
     *
     * @param firstName student's first name
     * @param lastName student's last name
     * @param emailDomain school's configured email domain
     * @return generated student email address
     * @throws IllegalArgumentException if the resulting email is malformed
     */
    private String generateStudentEmail(String firstName, String lastName,
                                        String emailDomain) {

        // Remove spaces and convert the names to lowercase
        String cleanedFirstName = firstName.trim().toLowerCase().replaceAll("\\s+", "");
        String cleanedLastName = lastName.trim().toLowerCase().replaceAll("\\s+", "");

        // Build the email address
        String email = cleanedFirstName + "." + cleanedLastName + "@" + emailDomain;

        // Ensure that the generated email has a valid format
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("The school email domain is invalid");
        }

        return email;
    }

    /**
     * Confirms that an academic year belongs to the specified school.
     *
     * @param connection active database connection
     * @param academicYearID academic year identifier
     * @param schoolID school identifier
     * @throws IllegalArgumentException if the year does not belong to the school
     * @throws SQLException if the ownership query fails
     */
    private void ensureAcademicYearBelongsToSchool(Connection connection,
                                                   int academicYearID,
                                                   int schoolID) throws SQLException {

        String sql = """
                SELECT 1
                FROM AcademicYear
                WHERE AcademicYearID = ? AND SchoolID = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, academicYearID);
            statement.setInt(2, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "The selected academic year does not belong to your school");
                }
            }
        }
    }

    /**
     * Inserts active student credentials that require a password change at first login.
     *
     * @param connection active database connection
     * @param passwordHash hash to store for the initial password
     * @return generated credentials identifier
     * @throws SQLException if insertion fails or no generated identifier is returned
     */
    private int createStudentCredentials(Connection connection, String passwordHash)
            throws SQLException {

        String sql = """
                INSERT INTO Credentials
                (PasswordHash, Role, MustChangePassword, Status)
                VALUES (?, 'Student', TRUE, 'Active')
                """;

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, passwordHash);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Student credentials could not be created.");
                }

                return keys.getInt(1);
            }
        }
    }

    /**
     * Inserts the student profile linked to its school and credentials.
     *
     * @param connection active database connection
     * @param firstName student's first name
     * @param lastName student's last name
     * @param email generated school email
     * @param dateOfBirth student's date of birth
     * @param schoolID school identifier
     * @param credentialsID credentials identifier
     * @return generated student identifier
     * @throws SQLException if insertion fails or no generated identifier is returned
     */
    private int createStudent(Connection connection, String firstName, String lastName,
                              String email, Date dateOfBirth, int schoolID,
                              int credentialsID) throws SQLException {

        String sql = """
                INSERT INTO Student
                (FName, LName, Email, DOB, SchoolID, CredentialsID)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, firstName.trim());
            statement.setString(2, lastName.trim());
            statement.setString(3, email);
            statement.setDate(4, dateOfBirth);
            statement.setInt(5, schoolID);
            statement.setInt(6, credentialsID);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Student account could not be created.");
                }

                return keys.getInt(1);
            }
        }
    }

    /**
     * Creates the student's academic-year enrollment with results initially processing.
     *
     * @param connection active database connection
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @return generated enrollment identifier
     * @throws SQLException if insertion fails or no generated identifier is returned
     */
    private int createStudentAcademicYear(Connection connection, int studentID,
                                          int academicYearID) throws SQLException {

        String sql = """
                INSERT INTO StudentAcademicYear
                (StudentID, AcademicYearID, Grade, CertificateStatus)
                VALUES (?, ?, NULL, 'Results Processing')
                """;

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, studentID);
            statement.setInt(2, academicYearID);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Student enrolment could not be created.");
                }

                return keys.getInt(1);
            }
        }
    }

    /**
     * Inserts curriculum detail rows for all core subjects offered in the year.
     *
     * @param connection active database connection
     * @param studentAcademicYearID student enrollment identifier
     * @param academicYearID academic year identifier
     * @param studentName student name snapshot
     * @param academicYearName academic-year name snapshot
     * @throws SQLException if the curriculum rows cannot be inserted
     */
    private void addCoreSubjectsToCurriculum(Connection connection,
                                             int studentAcademicYearID,
                                             int academicYearID,
                                             String studentName,
                                             String academicYearName) throws SQLException {

        String sql = """
                INSERT INTO Details
                (StudentAcademicYearID, SubjectAcademicYearID,
                 StudentNameSnapshot, TeacherNameSnapshot,
                 SubjectNameSnapshot, AcademicYearNameSnapshot,
                 AttendancePercentage, FinalMark, ResultStatus, IsFrozen)
                SELECT ?, say.SubjectAcademicYearID, ?, NULL, s.Name, ?,
                       NULL, NULL, 'Incomplete', FALSE
                FROM SubjectAcademicYear say
                JOIN Subject s ON s.SubjectID = say.SubjectID
                WHERE say.AcademicYearID = ? AND say.IsCore = TRUE
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentAcademicYearID);
            statement.setString(2, studentName);
            statement.setString(3, academicYearName);
            statement.setInt(4, academicYearID);
            statement.executeUpdate();
        }
    }

    /**
     * Retrieves the name of an academic year.
     *
     * @param connection active database connection
     * @param academicYearID academic year identifier
     * @return academic-year name
     * @throws IllegalArgumentException if the year does not exist
     * @throws SQLException if the lookup fails
     */
    private String findAcademicYearName(Connection connection, int academicYearID)
            throws SQLException {

        String sql = "SELECT Name FROM AcademicYear WHERE AcademicYearID = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, academicYearID);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("The academic year was not found.");
                }

                return result.getString("Name");
            }
        }
    }

    /**
     * Filters the manager's school students by subject code and/or certificate status.
     *
     * @param managerID manager identifier
     * @param subjectCode optional subject code filter
     * @param certificateStatus optional certificate status filter
     * @return matching student summaries, possibly empty
     * @throws IllegalArgumentException if the manager is not associated with a school
     * @throws SQLException if the query fails
     */
    public List<StudentSummary> filterStudents(int managerID, String subjectCode,
                                               String certificateStatus)
            throws SQLException {

        // Find the Manager's school so that only their own students are shown
        int schoolID = findManagerSchoolID(managerID);

        // Remove extra spaces from the filters
        String cleanedSubjectCode = subjectCode == null ? null : subjectCode.trim();
        String cleanedCertificateStatus = certificateStatus == null
                ? null
                : certificateStatus.trim();

        // Build the SQL query
        StringBuilder sql = new StringBuilder("""
                SELECT DISTINCT
                    s.StudentID,
                    CONCAT(s.FName, ' ', s.LName) AS StudentName,
                    s.Email,
                    s.DOB,
                    ay.Name AS AcademicYearName,
                    say.CertificateStatus
                FROM Student s
                JOIN StudentAcademicYear say ON say.StudentID = s.StudentID
                JOIN AcademicYear ay ON ay.AcademicYearID = say.AcademicYearID
                WHERE s.SchoolID = ?
                """);

        // Add the subject code filter if the Manager entered one
        if (cleanedSubjectCode != null && !cleanedSubjectCode.isBlank()) {
            sql.append("""
                AND EXISTS (
                    SELECT 1
                    FROM Details d
                    JOIN SubjectAcademicYear saySubject
                        ON saySubject.SubjectAcademicYearID = d.SubjectAcademicYearID
                    JOIN Subject subject
                        ON subject.SubjectID = saySubject.SubjectID
                    WHERE d.StudentAcademicYearID = say.StudentAcademicYearID
                      AND subject.Code = ?
                )
                """);
        }

        // Add the certificate status filter if the Manager selected one
        if (cleanedCertificateStatus != null && !cleanedCertificateStatus.isBlank()) {
            sql.append(" AND say.CertificateStatus = ? ");
        }

        // Display students in a consistent order
        sql.append(" ORDER BY s.StudentID ASC ");

        List<StudentSummary> students = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            int parameterIndex = 1;

            // Always filter by the Manager's school
            statement.setInt(parameterIndex++, schoolID);

            // Add the subject-code parameter if it was provided
            if (cleanedSubjectCode != null && !cleanedSubjectCode.isBlank()) {
                statement.setString(parameterIndex++, cleanedSubjectCode);
            }

            // Add the certificate-status parameter if it was provided
            if (cleanedCertificateStatus != null && !cleanedCertificateStatus.isBlank()) {
                statement.setString(parameterIndex++, cleanedCertificateStatus);
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Date dob = result.getDate("DOB");
                    LocalDate localDOB = dob != null ? dob.toLocalDate() : null;
                    students.add(new StudentSummary(
                            result.getInt("StudentID"),
                            result.getString("StudentName"),
                            result.getString("Email"),
                            localDOB,
                            result.getString("AcademicYearName"),
                            result.getString("CertificateStatus")
                    ));
                }
            }
        }

        // Return the filtered students; this may be empty if no students match
        return students;
    }

    /**
     * Validates optional subject-code and certificate-status filters.
     *
     * @param subjectCode optional subject code
     * @param certificateStatus optional certificate status
     * @return {@code null} if both filters are valid, otherwise a validation message
     */
    public static String validateStudentFilters(String subjectCode, String certificateStatus) {

        // The subject code is optional
        if (subjectCode != null && !subjectCode.isBlank()) {

            // Subject codes may contain letters, numbers and hyphens
            if (!subjectCode.trim().matches("[A-Za-z0-9-]+")) {
                return "Subject code contains invalid characters";
            }
        }

        // The certificate status is optional
        if (certificateStatus != null && !certificateStatus.isBlank()) {

            // Certificate status may contain letters and spaces only
            if (!certificateStatus.trim().matches("[A-Za-z ]+")) {
                return "Certificate status contains invalid characters";
            }
        }

        // Both filters are valid
        return null;
    }

    /**
     * Lists students in the manager's school who selected fewer than the required
     * number of optional subjects.
     *
     * @param managerID manager identifier
     * @return students whose optional-subject curriculum is incomplete
     * @throws IllegalArgumentException if the manager is invalid or unassigned
     * @throws SQLException if the query fails
     */
    public List<IncompleteCurriculumStudent> getStudentsWithIncompleteCurricula(int managerID)
            throws SQLException {

        // A valid Manager ID is required before connecting to the database
        if (managerID <= 0) {
            throw new IllegalArgumentException("A logged-in School Manager is required.");
        }

        // Find the Manager's school so that only their own students are displayed
        int schoolID = findManagerSchoolID(managerID);

        String sql = """
                SELECT
                    s.StudentID,
                    CONCAT(s.FName, ' ', s.LName) AS StudentName,
                    s.Email,
                    s.DOB,
                    ay.Name AS AcademicYearName,
                    COUNT(CASE WHEN saySubject.IsCore = FALSE THEN 1 END) AS OptionalSubjectsSelected,
                    ay.MinOptionalSubjects AS MinimumOptionalSubjects
                FROM Student s
                JOIN StudentAcademicYear say ON say.StudentID = s.StudentID
                JOIN AcademicYear ay ON ay.AcademicYearID = say.AcademicYearID
                LEFT JOIN Details d
                    ON d.StudentAcademicYearID = say.StudentAcademicYearID
                LEFT JOIN SubjectAcademicYear saySubject
                    ON saySubject.SubjectAcademicYearID = d.SubjectAcademicYearID
                    AND saySubject.IsCore = FALSE
                WHERE s.SchoolID = ?
                  AND ay.MinOptionalSubjects > 0
                GROUP BY
                    s.StudentID,
                    s.FName,
                    s.LName,
                    s.Email,
                    ay.Name,
                    ay.MinOptionalSubjects,
                    say.StudentAcademicYearID
                HAVING COUNT(CASE WHEN saySubject.IsCore = FALSE THEN 1 END)
                    < ay.MinOptionalSubjects
                ORDER BY s.StudentID ASC
                """;

        List<IncompleteCurriculumStudent> students = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Date dob = result.getDate("DOB");
                    LocalDate localDOB = dob != null ? dob.toLocalDate() : null;
                    
                    students.add(new IncompleteCurriculumStudent(
                            result.getInt("StudentID"),
                            result.getString("StudentName"),
                            result.getString("Email"),
                            localDOB,
                            result.getString("AcademicYearName"),
                            result.getInt("OptionalSubjectsSelected"),
                            result.getInt("MinimumOptionalSubjects")
                    ));
                }
            }
        }

        // Return only students who still need to select optional subjects
        return students;
    }

    /**
     * Lists students whose enrollment has not been marked curriculum-complete.
     *
     * @param managerID manager identifier
     * @return incomplete-curriculum students in the manager's school
     * @throws IllegalArgumentException if the manager is invalid or unassigned
     * @throws SQLException if the query fails
     */
    public List<IncompleteCurriculumStudent> getStudentsWithIncompleteCurriculaNEW(
        int managerID)
        throws SQLException {

        if(managerID <= 0) {

            throw new IllegalArgumentException(
                    "A logged-in School Manager is required."
            );
        }

        int schoolID =
                findManagerSchoolID(
                        managerID
                );

        String sql =
                """
                SELECT
                    s.StudentID,
                    CONCAT(
                            s.FName,
                            ' ',
                            s.LName
                    ) AS StudentName,
                    s.Email,
                    s.DOB,
                    ay.Name AS AcademicYearName
                FROM Student s

                JOIN StudentAcademicYear say
                    ON say.StudentID =
                    s.StudentID

                JOIN AcademicYear ay
                    ON ay.AcademicYearID =
                    say.AcademicYearID

                WHERE s.SchoolID = ?
                AND say.IsCurriculumComplete = FALSE

                ORDER BY
                    s.StudentID ASC
                """;

        List<IncompleteCurriculumStudent>
                students =
                new ArrayList<>();

        try (

            Connection connection =
                    MySQLConnect
                            .getInstance()
                            .getConnection();

            PreparedStatement statement =
                    connection.prepareStatement(
                            sql
                    )

        ) {

            statement.setInt(
                    1,
                    schoolID
            );

            try (
                ResultSet result =
                        statement.executeQuery()
            ) {

                while(result.next()) {
                    Date dob = result.getDate("DOB");
                    LocalDate localDOB = dob != null ? dob.toLocalDate() : null;

                    students.add(

                            new IncompleteCurriculumStudent(

                                    result.getInt(
                                            "StudentID"
                                    ),

                                    result.getString(
                                            "StudentName"
                                    ),

                                    result.getString(
                                            "Email"
                                    ),

                                    localDOB,

                                    result.getString(
                                            "AcademicYearName"
                                    )

                            )

                    );
                }
            }
        }

        return students;
    }

    /**
     * Saves a notification from a manager for a student.
     *
     * @param managerID manager sending the notification
     * @param studentID recipient student
     * @param message notification text
     * @throws IllegalArgumentException if an ID or message is invalid
     * @throws SQLException if the notification cannot be saved
     */
    public void notifyStudent(int managerID, int studentID, String message)
            throws SQLException {

        // Validate the notification before connecting to the database
        String validationError = validateNotification(managerID, studentID, message);

        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        String sql = """
                INSERT INTO StudentNotification
                (StudentID, ManagerID, Message, SentAt, IsRead)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP, FALSE)
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentID);
            statement.setInt(2, managerID);
            statement.setString(3, message.trim());
            statement.executeUpdate();
        }
    }

    /**
     * Retrieves unread notifications for a student, newest first.
     *
     * @param studentID logged-in student identifier
     * @return unread notification messages
     * @throws IllegalArgumentException if the student ID is not positive
     * @throws SQLException if notifications cannot be retrieved
     */
    public List<String> getStudentNotifications(int studentID) throws SQLException {

        if (studentID <= 0) {
            throw new IllegalArgumentException("A logged-in Student is required");
        }

        String sql = """
                SELECT Message
                FROM StudentNotification
                WHERE StudentID = ? AND IsRead = FALSE
                ORDER BY SentAt DESC
                """;

        List<String> notifications = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    notifications.add(result.getString("Message"));
                }
            }
        }

        return notifications;
    }

    /**
     * Validates IDs and message length for a manager-to-student notification.
     *
     * @param managerID sending manager identifier
     * @param studentID recipient student identifier
     * @param message notification text
     * @return {@code null} if valid, otherwise the first validation message
     */
    static String validateNotification(int managerID, int studentID, String message) {

        // a logged in manager is required
        if (managerID <= 0) {
            return "A logged-in School Manager is required";
        }

        // A valid student must be selected
        if (studentID <= 0) {
            return "Select a student to notify";
        }

        // The notification message cannot be empty
        if (message == null || message.isBlank()) {
            return "Enter a notification message";
        }

        // The notification message cannot be too long
        if (message.trim().length() > 500) {
            return "The notification message must be 500 characters or fewer";
        }

        // Signifies that the notification is valid
        return null;
    }

    /**
     * Lists subject codes for the manager's school.
     *
     * @param managerID manager identifier
     * @return distinct subject codes in ascending order
     * @throws IllegalArgumentException if the manager is not associated with a school
     * @throws SQLException if the query fails
     */
    public List<String> getSubjectCodes(int managerID) throws SQLException {

        int schoolID = findManagerSchoolID(managerID);

        String sql = """
                SELECT DISTINCT s.Code
                FROM Subject s
                WHERE s.SchoolID = ?
                ORDER BY s.Code ASC
                """;

        List<String> subjectCodes = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    subjectCodes.add(result.getString("Code"));
                }
            }
        }

        return subjectCodes;
    }

    /**
     * Lists the academic years in which a student is enrolled, keyed by year ID.
     *
     * @param studentID logged-in student identifier
     * @return academic-year ID to name mappings ordered by start date descending
     * @throws IllegalArgumentException if the student ID is not positive
     * @throws SQLException if the query fails
     */
    public Map<Integer, String> getStudentAcademicYears(int studentID)
            throws SQLException {

        if (studentID <= 0) {
            throw new IllegalArgumentException(
                    "A valid logged-in Student is required."
            );
        }

        String sql = """
                SELECT ay.AcademicYearID, ay.Name
                FROM StudentAcademicYear say
                JOIN AcademicYear ay
                    ON ay.AcademicYearID = say.AcademicYearID
                WHERE say.StudentID = ?
                ORDER BY ay.StartDate DESC
                """;

        Map<Integer, String> academicYears = new LinkedHashMap<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    academicYears.put(
                            result.getInt("AcademicYearID"),
                            result.getString("Name")
                    );
                }
            }
        }

        return academicYears;
    }

    /**
     * Recalculates and saves qualification status for every enrollment in an academic year.
     *
     * @param academicYearID academic year to finalize
     * @throws SQLException if enrollments cannot be read or their statuses cannot be saved
     */
    public void finalizeAcademicYear(
        int academicYearID)
        throws SQLException {

        String sql =
                """
                SELECT StudentID
                FROM StudentAcademicYear
                WHERE AcademicYearID = ?
                """;

        try (

            Connection connection =
                    MySQLConnect
                            .getInstance()
                            .getConnection();

            PreparedStatement statement =
                    connection.prepareStatement(
                            sql
                    )

        ) {

            statement.setInt(
                    1,
                    academicYearID
            );

            try (
                ResultSet result =
                        statement.executeQuery()
            ) {

                while(result.next()) {

                    int studentID =
                            result.getInt(
                                    "StudentID"
                            );

                    calculateAndSaveQualificationStatus(

                            studentID,

                            academicYearID,

                            null

                    );
                }
            }
        }
    }

    /**
     * Calculates and stores the signed-in student's qualification status for a year.
     *
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @return {@code Results Processing}, {@code Unqualified}, or {@code Qualified}
     * @throws IllegalArgumentException if either identifier is invalid or the student
     *         is not enrolled in the year
     * @throws SQLException if qualification data cannot be read or saved
     */
    public String getQualificationStatusForStudent(
            int studentID,
            int academicYearID) throws SQLException {

        if (studentID <= 0 || academicYearID <= 0) {
            throw new IllegalArgumentException(
                    "A valid student and academic year are required."
            );
        }

        return calculateAndSaveQualificationStatus(
                studentID,
                academicYearID,
                null
        );
    }

    /**
     * Calculates and stores qualification status for a student in the manager's school.
     *
     * @param managerID manager identifier
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @return {@code Results Processing}, {@code Unqualified}, or {@code Qualified}
     * @throws IllegalArgumentException if an ID is invalid or the student is not
     *         enrolled in the manager's school and year
     * @throws SQLException if qualification data cannot be read or saved
     */
    public String getQualificationStatusForManager(
            int managerID,
            int studentID,
            int academicYearID) throws SQLException {

        if (managerID <= 0 || studentID <= 0 || academicYearID <= 0) {
            throw new IllegalArgumentException(
                    "A valid Manager, student and academic year are required."
            );
        }

        int schoolID = findManagerSchoolID(managerID);

        return calculateAndSaveQualificationStatus(
                studentID,
                academicYearID,
                schoolID
        );
    }

    /**
     * Calculates qualification from subject results and stores it on the enrollment.
     *
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @param schoolID optional school ID restricting the lookup to a manager's school
     * @return {@code Results Processing}, {@code Unqualified}, or {@code Qualified}
     * @throws IllegalArgumentException if the enrollment is not found in the optional school
     * @throws SQLException if results cannot be queried or the status cannot be saved
     */
    private String calculateAndSaveQualificationStatus(
            int studentID,
            int academicYearID,
            Integer schoolID) throws SQLException {

        String sql = """
                SELECT
                    say.StudentAcademicYearID,
                    ay.MinOptionalSubjects,
                    ay.RequiredPassedSubjects,

                    COUNT(d.SubjectAcademicYearID) AS AssignedSubjects,

                    SUM(
                        CASE
                            WHEN d.SubjectAcademicYearID IS NOT NULL
                                 AND (
                                     d.FinalMark IS NULL
                                     OR d.ResultStatus = 'Incomplete'
                                 )
                            THEN 1
                            ELSE 0
                        END
                    ) AS IncompleteResults,

                    SUM(
                        CASE
                            WHEN d.FinalMark >= subjectYear.PassMark
                            THEN 1
                            ELSE 0
                        END
                    ) AS PassedSubjects,

                    SUM(
                        CASE
                            WHEN d.SubjectAcademicYearID IS NOT NULL
                                 AND subjectYear.IsCore = FALSE
                            THEN 1
                            ELSE 0
                        END
                    ) AS OptionalSubjects

                FROM StudentAcademicYear say

                JOIN Student student
                    ON student.StudentID = say.StudentID

                JOIN AcademicYear ay
                    ON ay.AcademicYearID = say.AcademicYearID

                LEFT JOIN Details d
                    ON d.StudentAcademicYearID = say.StudentAcademicYearID

                LEFT JOIN SubjectAcademicYear subjectYear
                    ON subjectYear.SubjectAcademicYearID =
                       d.SubjectAcademicYearID

                LEFT JOIN Subject subject
                    ON subject.SubjectID = subjectYear.SubjectID

                WHERE say.StudentID = ?
                  AND say.AcademicYearID = ?
                  AND (? IS NULL OR student.SchoolID = ?)

                GROUP BY
                    say.StudentAcademicYearID,
                    ay.MinOptionalSubjects,
                    ay.RequiredPassedSubjects
                """;

        int studentAcademicYearID;
        int minimumOptionalSubjects;
        int requiredPassedSubjects;
        int assignedSubjects;
        int incompleteResults;
        int passedSubjects;
        int optionalSubjects;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentID);
            statement.setInt(2, academicYearID);

            if (schoolID == null) {
                statement.setNull(3, java.sql.Types.INTEGER);
                statement.setNull(4, java.sql.Types.INTEGER);
            } else {
                statement.setInt(3, schoolID);
                statement.setInt(4, schoolID);
            }

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "The student is not enrolled in the selected academic year "
                                    + "or the academic year does not belong to your school."
                    );
                }

                studentAcademicYearID =
                        result.getInt("StudentAcademicYearID");

                minimumOptionalSubjects =
                        result.getInt("MinOptionalSubjects");

                requiredPassedSubjects =
                        result.getInt("RequiredPassedSubjects");

                assignedSubjects =
                        result.getInt("AssignedSubjects");

                incompleteResults =
                        result.getInt("IncompleteResults");

                passedSubjects =
                        result.getInt("PassedSubjects");

                optionalSubjects =
                        result.getInt("OptionalSubjects");
            }

            String qualificationStatus;

            if (assignedSubjects == 0 || incompleteResults > 0) {

                qualificationStatus = "Results Processing";

            } else if (optionalSubjects < minimumOptionalSubjects
                    || passedSubjects < requiredPassedSubjects) {

                qualificationStatus = "Unqualified";

            } else {

                qualificationStatus = "Qualified";
            }

            String updateSQL = """
                    UPDATE StudentAcademicYear
                    SET CertificateStatus = ?
                    WHERE StudentAcademicYearID = ?
                    """;

            try (PreparedStatement updateStatement =
                         connection.prepareStatement(updateSQL)) {

                updateStatement.setString(1, qualificationStatus);
                updateStatement.setInt(2, studentAcademicYearID);

                updateStatement.executeUpdate();
            }

            return qualificationStatus;
        }
    }

    /**
     * Lists academic years for a student belonging to the manager's school.
     *
     * @param managerID manager identifier
     * @param studentID student identifier
     * @return academic-year ID to name mappings ordered by start date descending
     * @throws IllegalArgumentException if either identifier is invalid
     * @throws SQLException if the query fails
     */
    public Map<Integer, String> getStudentAcademicYearsForManager(
            int managerID,
            int studentID) throws SQLException {

        if (managerID <= 0 || studentID <= 0) {
            throw new IllegalArgumentException(
                    "A valid Manager and student are required."
            );
        }

        int schoolID = findManagerSchoolID(managerID);

        String sql = """
                SELECT ay.AcademicYearID, ay.Name
                FROM StudentAcademicYear say
                JOIN AcademicYear ay
                    ON ay.AcademicYearID = say.AcademicYearID
                JOIN Student student
                    ON student.StudentID = say.StudentID
                WHERE say.StudentID = ?
                  AND student.SchoolID = ?
                ORDER BY ay.StartDate DESC
                """;

        Map<Integer, String> academicYears = new LinkedHashMap<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentID);
            statement.setInt(2, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    academicYears.put(
                            result.getInt("AcademicYearID"),
                            result.getString("Name")
                    );
                }
            }
        }

        return academicYears;
    }

    /**
     * Imports students from a CSV file without a progress callback.
     *
     * @param managerID manager performing the import
     * @param academicYearID year in which to enroll imported students
     * @param csvFile CSV file with student names and dates of birth
     * @return import result containing created count and any row errors
     * @throws IllegalArgumentException if the file or import inputs are invalid
     * @throws SQLException if database access fails
     * @throws IOException if the file cannot be read
     */
    public StudentImportResult importStudentsFromCsv(int managerID, int academicYearID,
                                                     File csvFile)
            throws SQLException, IOException {

        return importStudentsFromCsv(managerID, academicYearID, csvFile, null);
    }

    /**
     * Validates a CSV import before creating its students, then reports row progress.
     *
     * @param managerID manager performing the import
     * @param academicYearID year in which to enroll imported students
     * @param csvFile UTF-8 CSV file with optional header and student rows
     * @param progressListener optional callback receiving processed and total row counts
     * @return import result containing created count and any validation or creation errors
     * @throws IllegalArgumentException if the file, row count, or import inputs are invalid
     * @throws SQLException if database access fails
     * @throws IOException if the file cannot be read
     */
    public StudentImportResult importStudentsFromCsv(int managerID, int academicYearID,
                                                     File csvFile,
                                                     BiConsumer<Integer, Integer> progressListener)
            throws SQLException, IOException {

        if (managerID <= 0) {
            throw new IllegalArgumentException("A logged-in School Manager is required");
        }

        if (academicYearID <= 0) {
            throw new IllegalArgumentException("Select an academic year");
        }

        // Validate the file itself before reading it
        if (csvFile == null || !csvFile.getName().toLowerCase().endsWith(".csv")) {
            throw new IllegalArgumentException("Select a CSV file");
        }

        if (!csvFile.isFile() || !csvFile.canRead()) {
            throw new IllegalArgumentException("The CSV file could not be read");
        }

        if (csvFile.length() == 0) {
            throw new IllegalArgumentException("The CSV file is empty");
        }

        if (csvFile.length() > MAX_CSV_SIZE_BYTES) {
            throw new IllegalArgumentException("The CSV file is too large (maximum 1 MB)");
        }

        int schoolID = findManagerSchoolID(managerID);
        String emailDomain = findSchoolEmailDomain(schoolID);

        // Make sure the academic year belongs to this school before reading any rows
        try (Connection connection = MySQLConnect.getInstance().getConnection()) {
            ensureAcademicYearBelongsToSchool(connection, academicYearID, schoolID);
        }

        List<String> lines;

        try {
            lines = Files.readAllLines(csvFile.toPath(), StandardCharsets.UTF_8);
        } catch (MalformedInputException exception) {
            throw new IllegalArgumentException(
                    "The CSV file must be saved with UTF-8 encoding");
        }

        StudentImportResult result = new StudentImportResult();
        List<StudentEnrollmentRequest> requests = new ArrayList<>();
        Set<String> emailsInFile = new HashSet<>();
        boolean firstRowSeen = false;

        // First pass: validate every row so nothing is created if the file has errors
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);

            if (i == 0) {
                line = line.replace("\uFEFF", "");
            }

            if (line.isBlank()) {
                continue;
            }

            String[] columns = line.split(",", -1);

            if (columns.length != 3) {
                result.addError("Row " + (i + 1)
                        + ": expected exactly 3 columns (FirstName,LastName,DOB)");
                firstRowSeen = true;
                continue;
            }

            String firstName = cleanCsvCell(columns[0]);
            String lastName = cleanCsvCell(columns[1]);
            String dateOfBirth = cleanCsvCell(columns[2]);

            boolean isHeader = firstName.equalsIgnoreCase("FirstName")
                    && lastName.equalsIgnoreCase("LastName")
                    && dateOfBirth.equalsIgnoreCase("DOB");

            if (isHeader) {
                if (firstRowSeen) {
                    result.addError("Row " + (i + 1) + ": the header row can only appear first");
                }

                firstRowSeen = true;
                continue;
            }

            // A first row that is neither the header nor a valid date is most likely a wrong header
            if (!firstRowSeen && !isValidDate(dateOfBirth)) {
                result.addError("Row " + (i + 1) + ": the first row must be the header "
                        + "FirstName,LastName,DOB or a student with a date in YYYY-MM-DD format");
                firstRowSeen = true;
                continue;
            }

            firstRowSeen = true;

            // Same validation as the manual Create Student form
            String validationError = validateStudentEnrollmentDetails(
                    firstName, lastName, dateOfBirth, academicYearID);

            if (validationError != null) {
                result.addError("Row " + (i + 1) + ": " + validationError);
                continue;
            }

            String email = generateStudentEmail(firstName, lastName, emailDomain);

            if (!emailsInFile.add(email.toLowerCase())) {
                result.addError("Row " + (i + 1) + ": duplicate student in file (" + email + ")");
                continue;
            }

            if (emailExists(email)) {
                result.addError("Row " + (i + 1) + ": an account already uses " + email);
                continue;
            }

            requests.add(new StudentEnrollmentRequest(
                    firstName, lastName, dateOfBirth, academicYearID));
        }

        if (!result.getErrors().isEmpty()) {
            return result;
        }

        if (requests.isEmpty()) {
            throw new IllegalArgumentException("The CSV file contains no students");
        }

        if (requests.size() > MAX_CSV_STUDENTS) {
            throw new IllegalArgumentException("The CSV file contains too many students "
                    + "(maximum " + MAX_CSV_STUDENTS + " per import)");
        }

        // Second pass: reuse the existing single-student creation method for every row
        int total = requests.size();
        int processed = 0;

        if (progressListener != null) {
            progressListener.accept(0, total);
        }

        for (StudentEnrollmentRequest request : requests) {
            try {
                createStudentAndEnroll(managerID, request);
                result.incrementCreated();
            } catch (Exception exception) {
                result.addError(request.getFirstName() + " " + request.getLastName()
                        + ": " + exception.getMessage());
            }

            processed++;

            if (progressListener != null) {
                progressListener.accept(processed, total);
            }
        }

        return result;
    }

    /**
     * Trims a CSV cell and removes one matching pair of surrounding double quotes.
     *
     * @param cell raw CSV cell value
     * @return cleaned cell value
     */
    private static String cleanCsvCell(String cell) {

        String cleaned = cell.trim();

        if (cleaned.length() >= 2 && cleaned.startsWith("\"") && cleaned.endsWith("\"")) {
            cleaned = cleaned.substring(1, cleaned.length() - 1).trim();
        }

        return cleaned;
    }

    /**
     * Checks whether a value parses as an ISO local date.
     *
     * @param value date text to check
     * @return {@code true} when the value is a valid ISO date
     */
    private static boolean isValidDate(String value) {

        try {
            LocalDate.parse(value);
            return true;
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    /**
     * Checks all account tables for a case-insensitive email match.
     *
     * @param email email address to search for
     * @return {@code true} if any account uses the address
     * @throws SQLException if the lookup fails
     */
    private boolean emailExists(String email) throws SQLException {

        String sql = """
                SELECT 1
                FROM (
                    SELECT Email FROM SystemAdmin
                    UNION ALL SELECT Email FROM Manager
                    UNION ALL SELECT Email FROM Teacher
                    UNION ALL SELECT Email FROM Student
                ) accounts
                WHERE LOWER(accounts.Email) = LOWER(?)
                LIMIT 1
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }
}