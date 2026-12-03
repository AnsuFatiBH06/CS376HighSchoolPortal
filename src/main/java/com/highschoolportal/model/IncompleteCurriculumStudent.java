package com.highschoolportal.model;

import java.time.LocalDate;

public class IncompleteCurriculumStudent {

    // The student's unique ID
    private final int studentID;

    // The student's full name
    private final String studentName;

    // The student's school email 
    private final String email;

    // The student's DOB
    private final LocalDate dob;

    // The academic year in which the student is enrolled
    private final String academicYearName;

    // The number of optional subjects the student has selected
    private final int optionalSubjectsSelected;

    // The minimum number of optional subjects required by the academic year
    private final int minimumOptionalSubjects;

    public IncompleteCurriculumStudent(int studentID, String studentName, String email, LocalDate dob,
                                       String academicYearName, int optionalSubjectsSelected,
                                       int minimumOptionalSubjects) {
        this.studentID = studentID;
        this.studentName = studentName;
        this.email = email;
        this.dob = dob;
        this.academicYearName = academicYearName;
        this.optionalSubjectsSelected = optionalSubjectsSelected;
        this.minimumOptionalSubjects = minimumOptionalSubjects;
    }

    public IncompleteCurriculumStudent(int studentID, String studentName, String email, LocalDate dob, String academicYearName) {
        this.studentID = studentID;
        this.studentName = studentName;
        this.email = email;
        this.dob = dob;
        this.academicYearName = academicYearName;
        this.optionalSubjectsSelected = -1;
        this.minimumOptionalSubjects = -1;

        // new approach using 'IsCurriculumComplete' from db
    }

    public int getStudentID() {
        return studentID;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getDOB() {
        return this.dob;
    }

    public String getAcademicYearName() {
        return academicYearName;
    }

    public int getOptionalSubjectsSelected() {
        return optionalSubjectsSelected;
    }

    public int getMinimumOptionalSubjects() {
        return minimumOptionalSubjects;
    }
}
