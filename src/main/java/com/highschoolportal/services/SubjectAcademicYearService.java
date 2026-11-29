package com.highschoolportal.services;

import java.sql.SQLException;
import java.util.List;

import com.highschoolportal.model.Manager;
import com.highschoolportal.repository.SubjectAcademicYearRepository;

public class SubjectAcademicYearService {
    public SubjectAcademicYearService() {

    }


    private final SubjectAcademicYearRepository repository = new SubjectAcademicYearRepository();

    public List<SubjectAcademicYearRepository.AcademicYearOption> getAcademicYears(Manager manager) throws SQLException {
        return repository.listAcademicYearsForManager(manager.getUserID());
    }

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