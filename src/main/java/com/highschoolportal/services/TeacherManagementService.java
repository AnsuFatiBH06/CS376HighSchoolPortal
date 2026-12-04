package com.highschoolportal.services;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.highschoolportal.model.Manager;
import com.highschoolportal.repository.TeacherRepository;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;

/** Creates teachers and manages their subject-offering assignments for a school. */
public class TeacherManagementService {
    private final TeacherRepository repository;

    /** Creates the service with the default teacher repository. */
    public TeacherManagementService() {
        this(new TeacherRepository());
    }

    /**
     * Creates the service with a specific teacher repository.
     *
     * @param repository repository used for teacher data
     */
    public TeacherManagementService(TeacherRepository repository) {
        this.repository = repository;
    }

    /**
     * Validates teacher details, hashes the temporary password, and creates the account.
     *
     * @param manager school manager creating the teacher
     * @param firstName teacher's first name
     * @param lastName teacher's last name
     * @param email teacher's email address
     * @param dateOfBirth teacher's date of birth
     * @param temporaryPassword initial password characters
     * @return identifiers for the newly created teacher, credentials, and school
     * @throws IllegalArgumentException if the manager or any teacher details are invalid
     * @throws SQLException if the repository cannot create the account
     */
    public TeacherRepository.CreatedTeacher createTeacher(
            Manager manager, String firstName, String lastName,
            String email, LocalDate dateOfBirth, char[] temporaryPassword)
            throws SQLException {

        if (manager == null || manager.getUserID() <= 0 || manager.getSchoolID() <= 0) {
            throw new IllegalArgumentException("An assigned school manager is required");
        }
        if (firstName == null || firstName.isBlank() || firstName.trim().length() > 100
                || lastName == null || lastName.isBlank() || lastName.trim().length() > 100) {
            throw new IllegalArgumentException("Enter valid teacher first and last names");
        }
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
                || email.trim().length() > 255) {
            throw new IllegalArgumentException("Enter a valid teacher email address");
        }
        if (dateOfBirth == null || !dateOfBirth.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Enter a valid date of birth");
        }
        if (temporaryPassword == null || temporaryPassword.length < 12
                || temporaryPassword.length > 72) {
            throw new IllegalArgumentException("Temporary password must be 12 to 72 characters");
        }

        String hash = BCrypt.withDefaults().hashToString(12, temporaryPassword);
        return repository.createForManager(
                manager.getUserID(), firstName.trim(), lastName.trim(),
                email.trim(), dateOfBirth, hash);
    }

    /**
     * Lists the manager's teachers after validating the manager's school assignment.
     *
     * @param manager manager whose school scopes the results
     * @return teacher options for the manager's school
     * @throws IllegalArgumentException if the manager is not assigned to a school
     * @throws SQLException if the repository cannot retrieve teachers
     */
    public java.util.List<TeacherRepository.TeacherOption> getTeachers(Manager manager)
            throws SQLException {
        validateManager(manager);
        return repository.listTeachersForManager(manager.getUserID());
    }

    /**
     * Lists subject offerings available for teacher assignment in the manager's school.
     *
     * @param manager manager whose school scopes the results
     * @return assignable subject offerings
     * @throws IllegalArgumentException if the manager is not assigned to a school
     * @throws SQLException if the repository cannot retrieve offerings
     */
    public java.util.List<TeacherRepository.SubjectOfferingOption> getSubjectOfferings(Manager manager)
            throws SQLException {
        validateManager(manager);
        return repository.listSubjectOfferingsForManager(manager.getUserID());
    }

    /**
     * Assigns a teacher to a subject offering after validating both identifiers.
     *
     * @param manager manager performing the assignment
     * @param teacherID teacher to assign
     * @param subjectAcademicYearID subject offering to assign
     * @throws IllegalArgumentException if the manager or either identifier is invalid
     * @throws SQLException if the repository cannot complete the assignment
     */
    public void assignTeacher(Manager manager, int teacherID, int subjectAcademicYearID)
            throws SQLException {
        validateManager(manager);
        if (teacherID <= 0 || subjectAcademicYearID <= 0) {
            throw new IllegalArgumentException("Select a teacher and a subject offering");
        }
        repository.assignTeacherForManager(manager.getUserID(), teacherID, subjectAcademicYearID);
    }

    /**
     * Requires the manager to have a valid ID and school assignment.
     *
     * @param manager manager to validate
     * @throws IllegalArgumentException if the manager is null or lacks valid IDs
     */
    private void validateManager(Manager manager) {
        if (manager == null || manager.getUserID() <= 0 || manager.getSchoolID() <= 0) {
            throw new IllegalArgumentException("An assigned school manager is required");
        }
    }
}
