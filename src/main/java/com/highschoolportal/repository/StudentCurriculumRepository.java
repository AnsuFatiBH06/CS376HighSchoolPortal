package com.highschoolportal.repository;

import java.sql.SQLException;
import java.util.List;
import com.highschoolportal.model.Subject;

public class StudentCurriculumRepository {
    public StudentCurriculumRepository() {

    }

    public List<Subject> getAvailableOptionals(int studentID) throws SQLException {
        return null;
    }

    public List<Subject> getCoreSubjects(int studentID) throws SQLException {
        return null;
    }

    public List<Subject> getSelectedSubjects(int studentID) throws SQLException {
        return null;
    }

    // public boolean confirmCurriculum(int studentID) throws SQLException {

    // }

    // public boolean getIsCurriculumComplete(int studentID) throws SQLException {

    // }
}
