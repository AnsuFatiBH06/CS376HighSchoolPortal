
package com.highschoolportal.services;

import java.sql.SQLException;
import java.util.List;

import com.highschoolportal.model.Subject;
import com.highschoolportal.repository.StudentCurriculumRepository;

/** Provides student curriculum queries and confirmation through the repository. */
public class StudentCurriculumService {

    private final StudentCurriculumRepository repository;

    /** Creates the service with its default curriculum repository. */
    public StudentCurriculumService() {
        this.repository = new StudentCurriculumRepository();
    }

    /**
     * Retrieves curriculum completion and selection information for a student and year.
     *
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @return curriculum summary for the student and year
     * @throws SQLException if the repository cannot retrieve the information
     */
    public StudentCurriculumRepository.CurriculumInfo getCurriculumInfo(
            int studentID, int academicYearID) throws SQLException {
        return repository.getCurriculumInfo(studentID, academicYearID);
    }

    /**
     * Lists optional subjects available to the student for the academic year.
     *
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @return available optional subjects
     * @throws SQLException if the repository cannot retrieve the subjects
     */
    public List<Subject> getAvailableOptionals(
            int studentID, int academicYearID) throws SQLException {
        return repository.getAvailableOptionals(studentID, academicYearID);
    }

    /**
     * Lists core subjects in the student's curriculum for the academic year.
     *
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @return core subjects
     * @throws SQLException if the repository cannot retrieve the subjects
     */
    public List<Subject> getCoreSubjects(
            int studentID, int academicYearID) throws SQLException {
        return repository.getCoreSubjects(studentID, academicYearID);
    }

    /**
     * Lists optional subjects already selected by the student for the academic year.
     *
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @return selected subjects
     * @throws SQLException if the repository cannot retrieve the subjects
     */
    public List<Subject> getSelectedSubjects(
            int studentID, int academicYearID) throws SQLException {
        return repository.getSelectedSubjects(studentID, academicYearID);
    }

    /**
     * Confirms the student's selected optional subjects for an academic year.
     *
     * @param studentID student identifier
     * @param academicYearID academic year identifier
     * @param selectedSubjectIDs optional subject identifiers to confirm
     * @return {@code true} when the repository confirms the curriculum
     * @throws SQLException if the repository cannot confirm the curriculum
     */
    public boolean confirmCurriculum(
            int studentID,
            int academicYearID,
            List<Integer> selectedSubjectIDs) throws SQLException {
        return repository.confirmCurriculum(
                studentID, academicYearID, selectedSubjectIDs);
    }
}
