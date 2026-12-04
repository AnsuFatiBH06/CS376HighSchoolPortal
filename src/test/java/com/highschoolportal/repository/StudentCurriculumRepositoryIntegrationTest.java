
package com.highschoolportal.repository;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies curriculum reads, confirmation rules, and rollback against an opt-in test database. */
@EnabledIfEnvironmentVariable(named = "HSPS_IT_SHARED_DB_ACK", matches = "I_ACCEPT_SHARED_DB_WRITES")
class StudentCurriculumRepositoryIntegrationTest {

    private static final String URL = "jdbc:mysql://127.0.0.1:3307/xbb24198";

    private String user;
    private String password;

    private StudentCurriculumRepository repo;

    private final List<Fixture> fixtures = new ArrayList<>();

    /** Identifies a generated fixture row for exact cleanup. */
    private record Fixture(String table, String key, int id) {
    }

    private int student;
    private int academicYear;
    private int enrollment;

    private int coreSubject;
    private int optionalOne;
    private int optionalTwo;
    private int optionalThree;
    private int foreignSubject;

    private boolean verified;

    /** Opens the configured shared test database connection.
     * @return an open database connection
     * @throws SQLException if connection creation fails
     */
    private Connection open() throws SQLException {
        return DriverManager.getConnection(URL, user, password);
    }

    /** Creates a student, academic year, and core and optional subject offerings.
     * @throws SQLException if fixture setup fails
     */
    @BeforeEach
    void setup() throws SQLException {

        assertEquals(URL, System.getenv("HSPS_IT_URL"));

        user = System.getenv("HSPS_IT_USER");
        password = System.getenv("HSPS_IT_PASSWORD");

        assertEquals("xbb24198", user);
        assertNotNull(password);

        try (Connection c = open();
                Statement s = c.createStatement();
                ResultSet r = s.executeQuery("SELECT DATABASE()")) {

            assertTrue(r.next());
            assertEquals("xbb24198", r.getString(1));
        }

        verified = true;
        repo = new StudentCurriculumRepository(this::open);

        String suffix = UUID.randomUUID().toString();

        try (Connection c = open()) {

            c.setAutoCommit(false);

            try {

                int school = school(c, suffix);
                int foreignSchool = school(c, "foreign-" + suffix);

                int credentials = credentials(c);

                student = insert(
                        c,
                        "Student",
                        "StudentID",
                        "FName,LName,Email,DOB,SchoolID,CredentialsID",
                        "Curriculum",
                        "Test",
                        "student-" + suffix + "@example.invalid",
                        LocalDate.of(2000, 1, 1),
                        school,
                        credentials);

                academicYear = insert(
                        c,
                        "AcademicYear",
                        "AcademicYearID",
                        "SchoolID,Name,MinOptionalSubjects,MaxOptionalSubjects",
                        school,
                        "IT-" + suffix,
                        1,
                        2);

                coreSubject = subject(
                        c, school, "CORE-" + suffix, "Core Mathematics");

                optionalOne = subject(
                        c, school, "OPT1-" + suffix, "Optional One");

                optionalTwo = subject(
                        c, school, "OPT2-" + suffix, "Optional Two");

                optionalThree = subject(
                        c, school, "OPT3-" + suffix, "Optional Three");

                foreignSubject = subject(
                        c, foreignSchool, "FOREIGN-" + suffix, "Foreign Subject");

                int coreOffering = offering(
                        c, coreSubject, academicYear, true);

                offering(c, optionalOne, academicYear, false);
                offering(c, optionalTwo, academicYear, false);
                offering(c, optionalThree, academicYear, false);
                offering(c, foreignSubject, academicYear, false);

                enrollment = insert(
                        c,
                        "StudentAcademicYear",
                        "StudentAcademicYearID",
                        "StudentID,AcademicYearID,Grade",
                        student,
                        academicYear,
                        "10");

                insert(
                        c,
                        "Details",
                        "DetailID",
                        "StudentAcademicYearID,SubjectAcademicYearID",
                        enrollment,
                        coreOffering);

                c.commit();

            } catch (SQLException | RuntimeException | Error ex) {
                c.rollback();
                fixtures.clear();
                throw ex;
            }
        }
    }

    /** Inserts a school fixture.
     * @param c connection used for insertion
     * @param suffix unique suffix for fixture values
     * @return generated school ID
     * @throws SQLException if insertion fails
     */
    private int school(Connection c, String suffix) throws SQLException {
        return insert(
                c,
                "School",
                "SchoolID",
                "Name,Email,EmailDomain,Address,Status",
                "IT-" + suffix,
                "office-" + suffix + "@example.invalid",
                suffix + ".example.invalid",
                "Test only",
                "Approved");
    }

    /** Inserts active student credentials for the curriculum fixture.
     * @param c connection used for insertion
     * @return generated credentials ID
     * @throws SQLException if insertion fails
     */
    private int credentials(Connection c) throws SQLException {
        return insert(
                c,
                "Credentials",
                "CredentialsID",
                "PasswordHash,Role,MustChangePassword,Status",
                "unusable-test-hash",
                "Student",
                0,
                "Active");
    }

    /** Inserts a subject under the given school.
     * @param c connection used for insertion
     * @param schoolID owning school ID
     * @param code subject code
     * @param name subject name
     * @return generated subject ID
     * @throws SQLException if insertion fails
     */
    private int subject(
            Connection c,
            int schoolID,
            String code,
            String name) throws SQLException {

        return insert(
                c,
                "Subject",
                "SubjectID",
                "SchoolID,Code,Name",
                schoolID,
                code,
                name);
    }

    /** Creates an academic-year offering and marks whether it is core.
     * @param c connection used for insertion
     * @param subjectID subject being offered
     * @param yearID academic year
     * @param core whether the offering is a core subject
     * @return generated offering ID
     * @throws SQLException if insertion fails
     */
    private int offering(
            Connection c,
            int subjectID,
            int yearID,
            boolean core) throws SQLException {

        return insert(
                c,
                "SubjectAcademicYear",
                "SubjectAcademicYearID",
                "SubjectID,AcademicYearID,IsCore",
                subjectID,
                yearID,
                core);
    }

    /** Inserts a row and tracks its generated key for cleanup.
     * @param c connection used for insertion
     * @param table table receiving the row
     * @param key generated-key column
     * @param columns columns to populate
     * @param values bound insert values
     * @return generated row ID
     * @throws SQLException if insertion or key retrieval fails
     */
    private int insert(
            Connection c,
            String table,
            String key,
            String columns,
            Object... values) throws SQLException {

        String placeholders = String.join(
                ",",
                Collections.nCopies(values.length, "?"));

        String sql = "INSERT INTO " + table
                + " (" + columns + ") VALUES (" + placeholders + ")";

        try (PreparedStatement p = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            for (int i = 0; i < values.length; i++) {
                p.setObject(i + 1, values[i]);
            }

            assertEquals(1, p.executeUpdate());

            try (ResultSet r = p.getGeneratedKeys()) {
                assertTrue(r.next());

                int id = r.getInt(1);
                fixtures.add(new Fixture(table, key, id));

                return id;
            }
        }
    }

    /** Executes a parameterized fixture update.
     * @param sql SQL update statement
     * @param values bound update values
     * @throws SQLException if the update fails
     */
    private void update(String sql, Object... values) throws SQLException {

        try (Connection c = open();
                PreparedStatement p = c.prepareStatement(sql)) {

            for (int i = 0; i < values.length; i++) {
                p.setObject(i + 1, values[i]);
            }

            p.executeUpdate();
        }
    }

    /** Counts detail rows attached to the fixture enrollment.
     * @return current detail-row count
     * @throws SQLException if the query fails
     */
    private int detailCount() throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM Details
                WHERE StudentAcademicYearID = ?
                """;

        try (Connection c = open();
                PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, enrollment);

            try (ResultSet r = p.executeQuery()) {
                assertTrue(r.next());
                return r.getInt(1);
            }
        }
    }

    /** Reads the curriculum-complete flag from the fixture enrollment.
     * @return true if the enrollment is marked complete
     * @throws SQLException if the query fails
     */
    private boolean curriculumComplete() throws SQLException {

        try (Connection c = open();
                PreparedStatement p = c.prepareStatement(
                        """
                                SELECT IsCurriculumComplete
                                FROM StudentAcademicYear
                                WHERE StudentAcademicYearID = ?
                                """)) {

            p.setInt(1, enrollment);

            try (ResultSet r = p.executeQuery()) {
                assertTrue(r.next());
                return r.getBoolean(1);
            }
        }
    }

    /** Directly selects an optional offering for use in test preconditions.
     * @param subjectID subject to select
     * @throws SQLException if lookup or insertion fails
     */
    private void addSelectedOptional(int subjectID) throws SQLException {

        int offeringID;

        try (Connection c = open();
                PreparedStatement p = c.prepareStatement(
                        """
                                SELECT SubjectAcademicYearID
                                FROM SubjectAcademicYear
                                WHERE SubjectID = ?
                                  AND AcademicYearID = ?
                                """)) {

            p.setInt(1, subjectID);
            p.setInt(2, academicYear);

            try (ResultSet r = p.executeQuery()) {
                assertTrue(r.next());
                offeringID = r.getInt(1);
            }
        }

        try (Connection c = open();
                PreparedStatement p = c.prepareStatement(
                        """
                                INSERT INTO Details
                                (StudentAcademicYearID, SubjectAcademicYearID)
                                VALUES (?, ?)
                                """)) {

            p.setInt(1, enrollment);
            p.setInt(2, offeringID);

            assertEquals(1, p.executeUpdate());
        }
    }

    /** Removes enrollment details and all tracked fixture rows.
     * @throws SQLException if cleanup fails
     */
    @AfterEach
    void cleanup() throws SQLException {

        if (!verified || fixtures.isEmpty()) {
            return;
        }

        try (Connection c = open()) {

            c.setAutoCommit(false);

            try {

                // Remove every detail created by the repository or fixture.
                if (enrollment > 0) {
                    try (PreparedStatement p = c.prepareStatement(
                            "DELETE FROM Details WHERE StudentAcademicYearID = ?")) {

                        p.setInt(1, enrollment);
                        p.executeUpdate();
                    }
                }

                for (int i = fixtures.size() - 1; i >= 0; i--) {

                    Fixture f = fixtures.get(i);

                    try (PreparedStatement p = c.prepareStatement(
                            "DELETE FROM " + f.table()
                                    + " WHERE " + f.key() + " = ?")) {

                        p.setInt(1, f.id());
                        p.executeUpdate();
                    }
                }

                c.commit();

            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    /** Verifies core, selected, and available optional subjects are distinguished. */
    @Test
    void retrievesCoreSelectedAndAvailableSubjects() throws SQLException {

        assertEquals(
                List.of(coreSubject),
                repo.getCoreSubjects(student, academicYear)
                        .stream()
                        .map(s -> s.getSubjectID())
                        .toList());

        assertTrue(repo.getSelectedSubjects(student, academicYear).isEmpty());

        List<Integer> available = repo
                .getAvailableOptionals(student, academicYear)
                .stream()
                .map(s -> s.getSubjectID())
                .toList();

        assertEquals(
                Set.of(optionalOne, optionalTwo, optionalThree),
                new HashSet<>(available));

        assertFalse(available.contains(foreignSubject));

        addSelectedOptional(optionalOne);

        assertEquals(
                List.of(optionalOne),
                repo.getSelectedSubjects(student, academicYear)
                        .stream()
                        .map(s -> s.getSubjectID())
                        .toList());

        assertFalse(
                repo.getAvailableOptionals(student, academicYear)
                        .stream()
                        .anyMatch(s -> s.getSubjectID() == optionalOne));
    }

    /** Verifies curriculum requirements and initial completion state are reported. */
    @Test
    void retrievesCurriculumRequirements() throws SQLException {

        StudentCurriculumRepository.CurriculumInfo info = repo.getCurriculumInfo(student, academicYear);

        assertEquals(1, info.minOptionalSubjects());
        assertEquals(2, info.maxOptionalSubjects());
        assertFalse(info.ended());
        assertFalse(info.complete());
        assertNotNull(info.academicYearName());
    }

    /** Verifies valid optional selections are persisted and mark the curriculum complete. */
    @Test
    void confirmsValidOptionalSubjectSelection() throws SQLException {

        assertTrue(repo.confirmCurriculum(
                student,
                academicYear,
                List.of(optionalOne, optionalTwo)));

        assertEquals(3, detailCount());
        assertTrue(curriculumComplete());

        Set<Integer> selected = new HashSet<>(
                repo.getSelectedSubjects(student, academicYear)
                        .stream()
                        .map(s -> s.getSubjectID())
                        .toList());

        assertEquals(Set.of(optionalOne, optionalTwo), selected);

        assertTrue(
                repo.getAvailableOptionals(student, academicYear).isEmpty());
    }

    /** Verifies selections below the configured minimum are rejected without changes. */
    @Test
    void rejectsSelectionBelowMinimum() {

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student, academicYear, List.of()));

        assertEquals(1, assertDoesNotThrow(this::detailCount));
    }

    /** Verifies selections above the configured maximum are rejected without changes. */
    @Test
    void rejectsSelectionAboveMaximum() {

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student,
                        academicYear,
                        List.of(optionalOne, optionalTwo, optionalThree)));

        assertEquals(1, assertDoesNotThrow(this::detailCount));
        assertFalse(assertDoesNotThrow(this::curriculumComplete));
    }

    /** Verifies duplicate selected subject IDs are rejected without changes. */
    @Test
    void rejectsDuplicateSubjectIDs() {

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student,
                        academicYear,
                        List.of(optionalOne, optionalOne)));

        assertEquals(1, assertDoesNotThrow(this::detailCount));
    }

    /** Verifies subjects from another school cannot be selected. */
    @Test
    void rejectsForeignSchoolSubject() {

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student,
                        academicYear,
                        List.of(foreignSubject)));

        assertEquals(1, assertDoesNotThrow(this::detailCount));
        assertFalse(assertDoesNotThrow(this::curriculumComplete));
    }

    /** Verifies a subject already selected for the enrollment cannot be selected again. */
    @Test
    void rejectsAlreadySelectedSubject() throws SQLException {

        addSelectedOptional(optionalOne);

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student,
                        academicYear,
                        List.of(optionalOne)));

        assertEquals(2, detailCount());
        assertFalse(curriculumComplete());
    }

    /** Verifies an ended academic year prevents curriculum confirmation. */
    @Test
    void rejectsEndedAcademicYear() throws SQLException {

        update(
                "UPDATE AcademicYear SET IsEnded = TRUE WHERE AcademicYearID = ?",
                academicYear);

        assertThrows(
                IllegalStateException.class,
                () -> repo.confirmCurriculum(
                        student,
                        academicYear,
                        List.of(optionalOne)));

        assertEquals(1, detailCount());
        assertFalse(curriculumComplete());
    }

    /** Verifies an already completed curriculum cannot be confirmed again. */
    @Test
    void rejectsAlreadyCompletedCurriculum() throws SQLException {

        update(
                """
                        UPDATE StudentAcademicYear
                        SET IsCurriculumComplete = TRUE
                        WHERE StudentAcademicYearID = ?
                        """,
                enrollment);

        assertThrows(
                IllegalStateException.class,
                () -> repo.confirmCurriculum(
                        student,
                        academicYear,
                        List.of(optionalOne)));

        assertEquals(1, detailCount());
    }

    /** Verifies invalid student IDs, year IDs, and null selections are rejected. */
    @Test
    void rejectsInvalidStudentOrAcademicYearIDs() {

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        0, academicYear, List.of(optionalOne)));

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student, 0, List.of(optionalOne)));

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student, academicYear, null));
    }

    /** Verifies a later invalid subject rolls back earlier selections in the request. */
    @Test
    void rollsBackPartialSelectionWhenLaterSubjectIsInvalid() throws SQLException {

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student,
                        academicYear,
                        List.of(optionalOne, foreignSubject)));

        assertEquals(1, detailCount());
        assertFalse(curriculumComplete());

        assertTrue(
                repo.getSelectedSubjects(student, academicYear).isEmpty());
    }

}
