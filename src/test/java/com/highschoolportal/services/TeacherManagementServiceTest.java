package com.highschoolportal.services;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.highschoolportal.model.Manager;
import com.highschoolportal.repository.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies teacher creation, listing, and assignment through a fake repository,
 * without connecting to a database.
 */
class TeacherManagementServiceTest {
    private FakeTeacherRepository repository;
    private TeacherManagementService service;
    private Manager manager;

    /** Creates a fresh fake, service, and manager fixture for each test. */
    @BeforeEach
    void setUp() {
        repository = new FakeTeacherRepository();
        service = new TeacherManagementService(repository);
        manager = new Manager(5, "Test", "Manager", "manager@example.test", 9, null, 12);
    }

    /**
     * Calls the service using a character-array password.
     * @param actingManager manager creating the teacher
     * @param first teacher first name
     * @param last teacher last name
     * @param email teacher email
     * @param dob teacher date of birth
     * @param password temporary password
     * @return details of the created teacher and credentials
     * @throws SQLException if repository creation fails
     */
    private TeacherRepository.CreatedTeacher create(Manager actingManager, String first, String last,
                                                     String email, LocalDate dob, String password)
            throws SQLException {
        return service.createTeacher(actingManager, first, last, email, dob, password.toCharArray());
    }

    /** Verifies fields are trimmed and the temporary password is hashed. */
    @Test
    void createTeacherTrimsFieldsAndHashesPassword() throws SQLException {
        var created = create(manager, "  Jane  ", " Smith ", " jane@example.test ",
                LocalDate.of(1990, 1, 1), "TempPassword#2026");

        assertEquals(new TeacherRepository.CreatedTeacher(101, 202, 12), created);
        assertEquals(5, repository.createdManagerID);
        assertEquals("Jane", repository.createdFirst);
        assertEquals("Smith", repository.createdLast);
        assertEquals("jane@example.test", repository.createdEmail);
        assertNotEquals("TempPassword#2026", repository.createdHash);
        assertTrue(BCrypt.verifyer().verify("TempPassword#2026".toCharArray(),
                repository.createdHash).verified);
    }

    /** Verifies a missing manager is rejected before repository access. */
    @Test
    void rejectsMissingManager() {
        assertThrows(IllegalArgumentException.class, () -> create(null, "Jane", "Smith",
                "jane@example.test", LocalDate.of(1990, 1, 1), "TempPassword#2026"));
        assertEquals(0, repository.createCalls);
    }

    /** Verifies a manager without a school cannot create a teacher. */
    @Test
    void rejectsManagerWithoutSchool() {
        var unassigned = new Manager(5, "Test", "Manager", "manager@example.test", 9, null);
        assertThrows(IllegalArgumentException.class, () -> create(unassigned, "Jane", "Smith",
                "jane@example.test", LocalDate.of(1990, 1, 1), "TempPassword#2026"));
        assertEquals(0, repository.createCalls);
    }

    /** Verifies blank teacher names are rejected before repository access. */
    @Test
    void rejectsBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> create(manager, " ", "Smith",
                "jane@example.test", LocalDate.of(1990, 1, 1), "TempPassword#2026"));
        assertThrows(IllegalArgumentException.class, () -> create(manager, "Jane", " ",
                "jane@example.test", LocalDate.of(1990, 1, 1), "TempPassword#2026"));
        assertEquals(0, repository.createCalls);
    }

    /** Verifies malformed teacher email is rejected before repository access. */
    @Test
    void rejectsMalformedEmail() {
        assertThrows(IllegalArgumentException.class, () -> create(manager, "Jane", "Smith",
                "not-an-email", LocalDate.of(1990, 1, 1), "TempPassword#2026"));
        assertEquals(0, repository.createCalls);
    }

    /** Verifies current or future dates of birth are rejected. */
    @Test
    void rejectsInvalidDatesOfBirth() {
        assertThrows(IllegalArgumentException.class, () -> create(manager, "Jane", "Smith",
                "jane@example.test", LocalDate.now(), "TempPassword#2026"));
        assertThrows(IllegalArgumentException.class, () -> create(manager, "Jane", "Smith",
                "jane@example.test", LocalDate.now().plusDays(1), "TempPassword#2026"));
        assertEquals(0, repository.createCalls);
    }

    /** Verifies passwords outside the accepted length range are rejected. */
    @Test
    void rejectsShortAndOverlongPasswords() {
        assertThrows(IllegalArgumentException.class, () -> create(manager, "Jane", "Smith",
                "jane@example.test", LocalDate.of(1990, 1, 1), "short"));
        assertThrows(IllegalArgumentException.class, () -> create(manager, "Jane", "Smith",
                "jane@example.test", LocalDate.of(1990, 1, 1), "x".repeat(73)));
        assertEquals(0, repository.createCalls);
    }

    /** Verifies teacher-creation SQL failures propagate from the service. */
    @Test
    void repositoryCreationFailurePropagates() {
        repository.createFailure = new SQLException("Duplicate email");
        var thrown = assertThrows(SQLException.class, () -> create(manager, "Jane", "Smith",
                "jane@example.test", LocalDate.of(1990, 1, 1), "TempPassword#2026"));
        assertEquals("Duplicate email", thrown.getMessage());
    }

    /** Verifies teacher listing delegates with the acting manager ID. */
    @Test
    void getTeachersDelegatesWithManagerId() throws SQLException {
        var teachers = service.getTeachers(manager);
        assertEquals(1, teachers.size());
        assertEquals(5, repository.listTeachersManagerID);
    }

    /** Verifies subject-offering listing delegates with the manager ID. */
    @Test
    void getSubjectOfferingsDelegatesWithManagerId() throws SQLException {
        var offerings = service.getSubjectOfferings(manager);
        assertEquals(1, offerings.size());
        assertEquals(5, repository.listOfferingsManagerID);
    }

    /** Verifies teacher assignment forwards manager, teacher, and offering IDs. */
    @Test
    void assignmentForwardsAllIds() throws SQLException {
        service.assignTeacher(manager, 21, 31);
        assertEquals(5, repository.assignedManagerID);
        assertEquals(21, repository.assignedTeacherID);
        assertEquals(31, repository.assignedOfferingID);
    }

    /** Verifies invalid assignment IDs are rejected before repository access. */
    @Test
    void rejectsInvalidAssignmentIdsBeforeRepositoryCall() {
        assertThrows(IllegalArgumentException.class, () -> service.assignTeacher(manager, 0, 31));
        assertThrows(IllegalArgumentException.class, () -> service.assignTeacher(manager, 21, -1));
        assertEquals(0, repository.assignmentCalls);
    }

    /** Verifies a missing manager is rejected for assignment and listings. */
    @Test
    void rejectsInvalidManagersForAssignmentAndListings() {
        assertThrows(IllegalArgumentException.class, () -> service.assignTeacher(null, 21, 31));
        assertThrows(IllegalArgumentException.class, () -> service.getTeachers(null));
        assertThrows(IllegalArgumentException.class, () -> service.getSubjectOfferings(null));
        assertEquals(0, repository.assignmentCalls);
    }

    /** Verifies repository assignment errors propagate through the service. */
    @Test
    void repositoryAssignmentRejectionPropagates() {
        repository.assignmentFailure = new SQLException("Assignment rejected: school mismatch");
        var thrown = assertThrows(SQLException.class, () -> service.assignTeacher(manager, 21, 31));
        assertTrue(thrown.getMessage().contains("school mismatch"));
    }

    /** Captures teacher repository operations and exposes configured failures. */
    private static class FakeTeacherRepository extends TeacherRepository {
        int createCalls;
        int createdManagerID;
        String createdFirst, createdLast, createdEmail, createdHash;
        SQLException createFailure;
        int listTeachersManagerID, listOfferingsManagerID;
        int assignmentCalls, assignedManagerID, assignedTeacherID, assignedOfferingID;
        SQLException assignmentFailure;

        /** Captures creation fields or throws the configured creation failure.
         * @param managerID manager creating the teacher
         * @param firstName teacher first name
         * @param lastName teacher last name
         * @param email teacher email
         * @param dob teacher date of birth
         * @param passwordHash hashed temporary password
         * @return stable identifiers for the fake created teacher
         * @throws SQLException when a creation failure is configured
         */
        @Override
        public CreatedTeacher createForManager(int managerID, String firstName, String lastName,
                                                String email, LocalDate dob, String passwordHash)
                throws SQLException {
            createCalls++;
            if (createFailure != null) throw createFailure;
            createdManagerID = managerID;
            createdFirst = firstName;
            createdLast = lastName;
            createdEmail = email;
            createdHash = passwordHash;
            return new CreatedTeacher(101, 202, 12);
        }

        /** Records the manager ID and returns one test teacher.
         * @param managerID manager requesting the list
         * @return one test teacher option
         */
        @Override
        public List<TeacherOption> listTeachersForManager(int managerID) {
            listTeachersManagerID = managerID;
            return List.of(new TeacherOption(21, "Jane Smith"));
        }

        /** Records the manager ID and returns one test subject offering.
         * @param managerID manager requesting the list
         * @return one test subject offering
         */
        @Override
        public List<SubjectOfferingOption> listSubjectOfferingsForManager(int managerID) {
            listOfferingsManagerID = managerID;
            return List.of(new SubjectOfferingOption(31, "2026/2027 | MATH - Mathematics", null));
        }

        /** Captures assignment identifiers or throws the configured failure.
         * @param managerID manager assigning the teacher
         * @param teacherID teacher to assign
         * @param subjectAcademicYearID subject offering to assign
         * @throws SQLException when an assignment failure is configured
         */
        @Override
        public void assignTeacherForManager(int managerID, int teacherID, int subjectAcademicYearID)
                throws SQLException {
            assignmentCalls++;
            if (assignmentFailure != null) throw assignmentFailure;
            assignedManagerID = managerID;
            assignedTeacherID = teacherID;
            assignedOfferingID = subjectAcademicYearID;
        }
    }
}
