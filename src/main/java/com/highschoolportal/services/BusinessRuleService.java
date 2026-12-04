
package com.highschoolportal.services;

import com.highschoolportal.model.AcademicYear;
import com.highschoolportal.model.Manager;
import com.highschoolportal.repository.AcademicYearRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Applies school-scoped academic-year and curriculum rules for managers. */
public class BusinessRuleService {

    private final AcademicYearRepository academicYearRepository;

    /** Creates the service using the default academic-year repository. */
    public BusinessRuleService() {
        this(new AcademicYearRepository());
    }

    /**
     * Creates the service with a repository, primarily for package-level tests.
     *
     * @param academicYearRepository repository used for academic-year operations
     */
    BusinessRuleService(AcademicYearRepository academicYearRepository) {
        this.academicYearRepository = academicYearRepository;
    }

    /**
     * Validates an academic-year name, date range, and curriculum limits.
     *
     * @param name academic-year name
     * @param startDate first date of the year
     * @param endDate last date of the year
     * @param minOptionalSubjects minimum optional subjects required
     * @param maxOptionalSubjects maximum optional subjects allowed
     * @param requiredPassedSubjects number of subjects that must be passed
     * @return {@code null} if valid, otherwise the first validation message
     */
    public static String validateAcademicYear(
            String name,
            LocalDate startDate,
            LocalDate endDate,
            int minOptionalSubjects,
            int maxOptionalSubjects,
            int requiredPassedSubjects) {

        if (name == null || name.isBlank()) {
            return "Enter an academic year name, for example 2026/2027.";
        }

        if (name.trim().length() > 50) {
            return "The academic year name cannot exceed 50 characters.";
        }

        if (startDate == null || endDate == null) {
            return "Enter both the start date and end date.";
        }

        if (!startDate.isBefore(endDate)) {
            return "The end date must be after the start date.";
        }

        return validateRules(
                minOptionalSubjects,
                maxOptionalSubjects,
                requiredPassedSubjects
        );
    }

    /**
     * Validates optional-subject bounds and the required passed-subject count.
     *
     * @param minOptionalSubjects minimum optional subjects required
     * @param maxOptionalSubjects maximum optional subjects allowed
     * @param requiredPassedSubjects number of subjects that must be passed
     * @return {@code null} if valid, otherwise the first validation message
     */
    public static String validateRules(
            int minOptionalSubjects,
            int maxOptionalSubjects,
            int requiredPassedSubjects) {

        if (minOptionalSubjects < 0) {
            return "The minimum optional subjects cannot be negative.";
        }

        if (maxOptionalSubjects < 0) {
            return "The maximum optional subjects cannot be negative.";
        }

        if (minOptionalSubjects > maxOptionalSubjects) {
            return "The minimum optional subjects cannot exceed the maximum.";
        }

        if (requiredPassedSubjects < 1) {
            return "The required passed subjects must be at least 1.";
        }

        return null;
    }

    /**
     * Creates a new academic year for the manager's approved school.
     *
     * @param manager manager creating the academic year
     * @param name academic-year name
     * @param startDate first date of the year
     * @param endDate last date of the year
     * @param minOptionalSubjects minimum optional subjects required
     * @param maxOptionalSubjects maximum optional subjects allowed
     * @param requiredPassedSubjects number of subjects that must be passed
     * @return the academic year with its generated database identifier
     * @throws IllegalStateException if the manager is unassigned or the school is unapproved
     * @throws IllegalArgumentException if the year is invalid or its name already exists
     * @throws SQLException if the repository cannot check or create the academic year
     */
    public AcademicYear createAcademicYear(
            Manager manager,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            int minOptionalSubjects,
            int maxOptionalSubjects,
            int requiredPassedSubjects) throws SQLException {

        validateManager(manager);

        String validationError = validateAcademicYear(
                name,
                startDate,
                endDate,
                minOptionalSubjects,
                maxOptionalSubjects,
                requiredPassedSubjects
        );

        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        if (!academicYearRepository.isSchoolApproved(manager.getSchoolID())) {
            throw new IllegalStateException(
                    "Only managers of an approved school can create academic years."
            );
        }

        String cleanName = name.trim();

        if (academicYearRepository.existsBySchoolAndName(
                manager.getSchoolID(), cleanName)) {

            throw new IllegalArgumentException(
                    "An academic year with this name already exists for your school."
            );
        }

        AcademicYear academicYear = new AcademicYear(
                0,
                manager.getSchoolID(),
                cleanName,
                startDate,
                endDate,
                minOptionalSubjects,
                maxOptionalSubjects,
                requiredPassedSubjects,
                false
        );

        return academicYearRepository.create(academicYear);
    }

    /**
     * Lists academic years belonging to the manager's school.
     *
     * @param manager manager whose school scopes the results
     * @return academic years for the manager's school
     * @throws IllegalStateException if the manager is not associated with a school
     * @throws SQLException if the repository cannot retrieve the years
     */
    public List<AcademicYear> getAcademicYears(Manager manager)
            throws SQLException {

        validateManager(manager);

        return academicYearRepository.findBySchoolID(manager.getSchoolID());
    }

    /**
     * Opens the exam period for an academic year in the manager's approved school.
     *
     * @param manager manager performing the change
     * @param academicYearID academic year to open
     * @return {@code true} if the repository changed the exam-period state
     * @throws IllegalStateException if the school is not approved or the manager is unassigned
     * @throws IllegalArgumentException if the academic-year ID is not positive
     * @throws SQLException if the repository cannot update the period
     */
    public boolean enableExamPeriod(Manager manager, int academicYearID) throws SQLException {
        validateManager(manager);

        if (academicYearID <= 0) {
            throw new IllegalArgumentException(
                    "Select an academic year first."
            );
        }

        if (!academicYearRepository.isSchoolApproved(manager.getSchoolID())) {
            throw new IllegalStateException(
                    "Only managers of an approved school can end academic years."
            );
        }

        return academicYearRepository.enableExamPeriod(academicYearID, manager.getSchoolID());
    }

    /**
     * Closes the exam period for an academic year in the manager's approved school.
     *
     * @param manager manager performing the change
     * @param academicYearID academic year to close
     * @return {@code true} if the repository changed the exam-period state
     * @throws IllegalStateException if the school is not approved or the manager is unassigned
     * @throws IllegalArgumentException if the academic-year ID is not positive
     * @throws SQLException if the repository cannot update the period
     */
    public boolean disableExamPeriod(Manager manager, int academicYearID) throws SQLException {
        validateManager(manager);

        if (academicYearID <= 0) {
            throw new IllegalArgumentException(
                    "Select an academic year first."
            );
        }

        if (!academicYearRepository.isSchoolApproved(manager.getSchoolID())) {
            throw new IllegalStateException(
                    "Only managers of an approved school can end academic years."
            );
        }

        return academicYearRepository.disableExamPeriod(academicYearID, manager.getSchoolID());
    }

    /**
     * Ends an academic year after confirming it belongs to the manager's school
     * and its exam period is closed.
     *
     * @param manager manager performing the change
     * @param academicYearID academic year to end
     * @throws IllegalStateException if the manager or school is ineligible, the year
     *         has ended, or its exam period remains open
     * @throws IllegalArgumentException if the ID is invalid or the year belongs elsewhere
     * @throws SQLException if the repository cannot read or end the year
     */
    public void endAcademicYear(
            Manager manager,
            int academicYearID) throws SQLException {

        validateManager(manager);

        if (academicYearID <= 0) {
            throw new IllegalArgumentException(
                    "Select an academic year first."
            );
        }

        if (!academicYearRepository.isSchoolApproved(manager.getSchoolID())) {
            throw new IllegalStateException(
                    "Only managers of an approved school can end academic years."
            );
        }

        AcademicYear academicYear = academicYearRepository
                .findByIDAndSchoolID(
                        academicYearID,
                        manager.getSchoolID()
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "The selected academic year does not belong to your school."
                ));

        if (academicYear.isEnded()) {
            throw new IllegalStateException(
                    "This academic year has already ended."
            );
        }

        if (academicYear.isExamPeriodOpen()) {
            throw new IllegalStateException(
                    "The academic year cannot end while its exam period is open."
            );
        }

        if (!academicYearRepository.endAcademicYear(
                academicYearID,
                manager.getSchoolID())) {

            throw new SQLException(
                    "The academic year could not be ended. "
                            + "It may have already ended or its exam period may be open."
            );
        }
    }

    /**
     * Updates curriculum limits after verifying offered-subject counts and ownership.
     *
     * @param manager manager performing the change
     * @param academicYearID academic year whose rules are updated
     * @param minOptionalSubjects minimum optional subjects required
     * @param maxOptionalSubjects maximum optional subjects allowed
     * @param requiredPassedSubjects number of subjects that must be passed
     * @throws IllegalStateException if the manager is unassigned or the school is unapproved
     * @throws IllegalArgumentException if rules are invalid, the year is not owned,
     *         or limits exceed the offered subject counts
     * @throws SQLException if the repository cannot query or update the rules
     */
    public void updateRules(
            Manager manager,
            int academicYearID,
            int minOptionalSubjects,
            int maxOptionalSubjects,
            int requiredPassedSubjects) throws SQLException {

        validateManager(manager);

        String validationError = validateRules(
                minOptionalSubjects,
                maxOptionalSubjects,
                requiredPassedSubjects
        );

        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        if (academicYearID <= 0) {
            throw new IllegalArgumentException(
                    "Select an academic year first."
            );
        }

        if (academicYearRepository.findByIDAndSchoolID(
                academicYearID, manager.getSchoolID()).isEmpty()) {

            throw new IllegalArgumentException(
                    "The selected academic year does not belong to your school."
            );
        }

        if (!academicYearRepository.isSchoolApproved(manager.getSchoolID())) {
            throw new IllegalStateException(
                    "Only managers of an approved school can change academic-year rules."
            );
        }

        int availableOptionalSubjects =
                academicYearRepository.countOptionalSubjects(academicYearID);

        if (availableOptionalSubjects > 0
                && maxOptionalSubjects > availableOptionalSubjects) {

            throw new IllegalArgumentException(
                    "The maximum optional subjects cannot exceed the number of "
                            + "optional subjects offered in this academic year ("
                            + availableOptionalSubjects + ")."
            );
        }

        int availableSubjects =
                academicYearRepository.countSubjects(academicYearID);

        if (availableSubjects > 0
                && requiredPassedSubjects > availableSubjects) {

            throw new IllegalArgumentException(
                    "Required passed subjects cannot exceed the number of "
                            + "subjects offered in this academic year ("
                            + availableSubjects + ")."
            );
        }

        if (!academicYearRepository.updateRules(
                academicYearID,
                manager.getSchoolID(),
                minOptionalSubjects,
                maxOptionalSubjects,
                requiredPassedSubjects)) {

            throw new SQLException(
                    "The academic-year rules could not be updated."
            );
        }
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
