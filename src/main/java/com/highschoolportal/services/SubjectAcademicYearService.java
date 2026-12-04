package com.highschoolportal.services;

import java.sql.SQLException;
import java.util.List;

import com.highschoolportal.model.Manager;
import com.highschoolportal.repository.SubjectAcademicYearRepository;

/** Coordinates manager access to academic years and subject-offering assignments. */
public class SubjectAcademicYearService {
    /** Creates the service using its default repository. */
    public SubjectAcademicYearService() {

    }


    private final SubjectAcademicYearRepository repository = new SubjectAcademicYearRepository();

    /**
     * Lists academic years available to the manager.
     *
     * @param manager manager whose school scopes the results
     * @return academic year options for the manager's school
     * @throws SQLException if the repository cannot retrieve the years
     */
    public List<SubjectAcademicYearRepository.AcademicYearOption> getAcademicYears(Manager manager) throws SQLException {
        return repository.listAcademicYearsForManager(manager.getUserID());
    }

    /**
     * Assigns a subject to an academic year with its curriculum and exam rules.
     *
     * @param manager manager performing the assignment
     * @param subjectID subject to assign
     * @param academicYearID academic year receiving the subject
     * @param isCore whether the subject is core
     * @param passMark minimum passing mark
     * @param maxMark maximum mark
     * @param examSeriesNumber number of exam series
     * @throws SQLException if the repository cannot complete the assignment
     */
    public void assignSubject(
            Manager manager,
            int subjectID,
            int academicYearID,
            boolean isCore,
            float passMark,
            float maxMark,
            int examSeriesNumber)
            throws SQLException {

        repository.assignSubject(
                manager.getUserID(),
                subjectID,
                academicYearID,
                isCore,
                passMark,
                maxMark,
                examSeriesNumber
        );
    }
}