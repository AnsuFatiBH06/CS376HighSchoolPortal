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

    public List<Subject> getAvailableOptionals(int studentID) {
        try {
            return this.repository.getAvailableOptionals(studentID);
        } catch (SQLException exception) {
            return null;
        }
    }

    public List<Subject> getCoreSubjects(int studentID) {
        try {
            return this.repository.getCoreSubjects(studentID);
        } catch (SQLException exception) {
            return null;
        }
    }

    public List<Subject> getSelectedSubjects(int studentID) {
        try {
            return this.repository.getSelectedSubjects(studentID);
        } catch (SQLException exception) {
            return null;
        }
    }

    // public boolean confirmCurriculum(int studentID) {
    //     try {
    //         return true;
    //     } catch (SQLException exception) {
    //         return false;
    //     }
    // }

    // public boolean getIsCurriculumComplete(int studentID) {
    //     try {
    //         return true;
    //     } catch (SQLException exception) {
    //         return false;
    //     }
    // }
}
