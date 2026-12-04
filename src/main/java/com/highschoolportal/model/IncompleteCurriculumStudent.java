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

    /**
     * Creates a student summary with optional-subject completion counts.
     *
     * @param studentID student's identifier
     * @param studentName student's full name
     * @param email student's email address
     * @param dob student's date of birth
     * @param academicYearName name of the student's academic year
     * @param optionalSubjectsSelected number of optional subjects selected
     * @param minimumOptionalSubjects minimum optional subjects required
     */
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

    /**
     * Creates a student summary when detailed curriculum counts are unavailable.
     *
     * @param studentID student's identifier
     * @param studentName student's full name
     * @param email student's email address
     * @param dob student's date of birth
     * @param academicYearName name of the student's academic year
     */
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

    /** @return the student's identifier */
    public int getStudentID() {
        return studentID;
    }

    /** @return the student's full name */
    public String getStudentName() {
        return studentName;
    }

    /** @return the student's email address */
    public String getEmail() {
        return email;
    }

    /** @return the student's date of birth */
    public LocalDate getDOB() {
        return this.dob;
    }

    /** @return the student's academic-year name */
    public String getAcademicYearName() {
        return academicYearName;
    }

    /** @return the selected optional-subject count, or {@code -1} if unavailable */
    public int getOptionalSubjectsSelected() {
        return optionalSubjectsSelected;
    }

    /** @return the required optional-subject count, or {@code -1} if unavailable */
    public int getMinimumOptionalSubjects() {
        return minimumOptionalSubjects;
    }
}
