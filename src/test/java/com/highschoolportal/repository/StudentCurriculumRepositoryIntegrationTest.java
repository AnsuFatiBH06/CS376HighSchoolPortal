
package com.highschoolportal.repository;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "HSPS_IT_SHARED_DB_ACK", matches = "I_ACCEPT_SHARED_DB_WRITES")
class StudentCurriculumRepositoryIntegrationTest {

    private static final String URL = "jdbc:mysql://127.0.0.1:3307/xbb24198";

    private String user;
    private String password;

    private StudentCurriculumRepository repo;

    private final List<Fixture> fixtures = new ArrayList<>();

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

    private Connection open() throws SQLException {
        return DriverManager.getConnection(URL, user, password);
    }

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

    private void update(String sql, Object... values) throws SQLException {

        try (Connection c = open();
                PreparedStatement p = c.prepareStatement(sql)) {

            for (int i = 0; i < values.length; i++) {
                p.setObject(i + 1, values[i]);
            }

            p.executeUpdate();
        }
    }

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

    @Test
    void retrievesCurriculumRequirements() throws SQLException {

        StudentCurriculumRepository.CurriculumInfo info = repo.getCurriculumInfo(student, academicYear);

        assertEquals(1, info.minOptionalSubjects());
        assertEquals(2, info.maxOptionalSubjects());
        assertFalse(info.ended());
        assertFalse(info.complete());
        assertNotNull(info.academicYearName());
    }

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

    @Test
    void rejectsSelectionBelowMinimum() {

        assertThrows(
                IllegalArgumentException.class,
                () -> repo.confirmCurriculum(
                        student, academicYear, List.of()));

        assertEquals(1, assertDoesNotThrow(this::detailCount));
    }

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
