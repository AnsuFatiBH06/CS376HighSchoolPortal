package com.highschoolportal.services;

import com.highschoolportal.model.Subject;
import com.highschoolportal.model.Manager;
import com.highschoolportal.repository.SubjectRepository;

import java.sql.SQLException;
import java.util.List;

/** Validates and manages subjects belonging to a manager's school. */
public class SubjectManagementService {

    private final SubjectRepository subjectRepository;

    /** Creates the service with the default subject repository. */
    public SubjectManagementService() {
        this(new SubjectRepository());
    }

    /**
     * Creates the service with a repository, primarily for package-level tests.
     *
     * @param subjectRepository repository used to access subjects
     */
    SubjectManagementService(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    /**
     * Validates subject name and code syntax and length.
     *
     * @param name subject name
     * @param code subject code
     * @return {@code null} when valid, otherwise the first validation message
     */
    public static String validateSubject(
            String name,
            String code
            // boolean isCore,
            // float passMark,
            // float maxMark,
            // int examSeriesNumber
        ) {

        if (name == null || name.isBlank()) {
            return "Subject Name should not be empty.";
        }

        if (code == null || code.isBlank()) {
            return "Subject Code should not be empty.";
        }

        if (name.trim().length() < 3 || name.trim().length() > 45) {
            return "Subject Name should be between 3 and 45 characters.";
        }

        if (!name.matches("^[A-Za-z0-9 '&-]+$")) {
            return "Enter a valid subject name.";
        }

        if (code.trim().length() < 3 || code.trim().length() > 45) {
            return "Subject Code should be between 3 and 15 characters.";
        }

        if(!code.matches("^[A-Z0-9-]+$")) {
            return "Subject Code can only include uppercase letters, numbers, and hyphens";
        }

        return null;
    }

    /**
     * Validates the passing mark, maximum mark, and number of exam series.
     *
     * @param passMark minimum passing mark
     * @param maxMark maximum mark
     * @param examSeriesNumber number of exam series
     * @return {@code null} when valid, otherwise the first validation message
     */
    public static String validateRules(
            float passMark,
            float maxMark,
            int examSeriesNumber) {

        if (passMark < 0.0) {
            return "The pass mark cannot be negative.";
        }

        if (maxMark < 0.0) {
            return "The maximum mark cannot be negative.";
        }

        if (passMark > maxMark) {
            return "The pass mark cannot exceed the maximum mark.";
        }

        if (examSeriesNumber < 1 || examSeriesNumber > 4) {
            return "Exam Series Number should be between 1 and 4.";
        }

        return null;
    }

    /**
     * Creates a subject for an approved school after validating its details and uniqueness.
     *
     * @param manager manager creating the subject
     * @param name subject name
     * @param code subject code
     * @return the created subject populated with its generated identifier
     * @throws IllegalStateException if the manager lacks a school or its school is not approved
     * @throws IllegalArgumentException if subject details are invalid or the name already exists
     * @throws SQLException if subject data cannot be retrieved or stored
     */
    public Subject createSubject(
            Manager manager,
            String name,
            String code
            // boolean isCore,
            // float passMark,
            // float maxMark,
            // int examSeriesNumber
        ) throws SQLException {

        validateManager(manager);

        String validationError = validateSubject(
                name,
                code
                // isCore,
                // passMark,
                // maxMark,
                // examSeriesNumber
        );

        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        if (!subjectRepository.isSchoolApproved(manager.getSchoolID())) {
            throw new IllegalStateException(
                    "Only managers of an approved school can create subjects."
            );
        }

        String cleanName = name.trim();

        if (subjectRepository.existsBySchoolAndName(
                manager.getSchoolID(), cleanName)) {

            throw new IllegalArgumentException(
                    "A subject with this name already exists for your school."
            );
        }

        Subject subject = new Subject(
                0,
                name,
                code,
                manager.getSchoolID()
        );

        return subjectRepository.create(subject);
    }

    /**
     * Lists subjects belonging to the manager's school.
     *
     * @param manager manager whose school scopes the results
     * @return subjects for the manager's school
     * @throws IllegalStateException if the manager is not associated with a school
     * @throws SQLException if the repository cannot retrieve subjects
     */
    public List<Subject> getSubjects(Manager manager) throws SQLException {
        validateManager(manager);
        return subjectRepository.findBySchoolID(manager.getSchoolID());
    }

    /**
     * Requires a signed-in manager associated with a school.
     *
     * @param manager manager to validate
     * @throws IllegalStateException if no manager is supplied or the manager has no school
     */
    private void validateManager(Manager manager) {
        if (manager == null) {
            throw new IllegalStateException(
                    "No manager is currently signed in."
            );
        }

        if (manager.getSchoolID() <= 0) {
            throw new IllegalStateException(
                    "Your manager account is not associated with a school."
            );
        }
    }
}