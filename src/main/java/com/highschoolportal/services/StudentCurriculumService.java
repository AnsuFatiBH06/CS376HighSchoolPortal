
package com.highschoolportal.services;

import java.sql.SQLException;
import java.util.List;

import com.highschoolportal.model.Subject;
import com.highschoolportal.repository.StudentCurriculumRepository;

public class StudentCurriculumService {

    private final StudentCurriculumRepository repository;

    public StudentCurriculumService() {
        this.repository = new StudentCurriculumRepository();
    }

    public StudentCurriculumRepository.CurriculumInfo getCurriculumInfo(
            int studentID, int academicYearID) throws SQLException {
        return repository.getCurriculumInfo(studentID, academicYearID);
    }

    public List<Subject> getAvailableOptionals(
            int studentID, int academicYearID) throws SQLException {
        return repository.getAvailableOptionals(studentID, academicYearID);
    }

    public List<Subject> getCoreSubjects(
            int studentID, int academicYearID) throws SQLException {
        return repository.getCoreSubjects(studentID, academicYearID);
    }

    public List<Subject> getSelectedSubjects(
            int studentID, int academicYearID) throws SQLException {
        return repository.getSelectedSubjects(studentID, academicYearID);
    }

    public boolean confirmCurriculum(
            int studentID,
            int academicYearID,
            List<Integer> selectedSubjectIDs) throws SQLException {
        return repository.confirmCurriculum(
                studentID, academicYearID, selectedSubjectIDs);
    }
}
