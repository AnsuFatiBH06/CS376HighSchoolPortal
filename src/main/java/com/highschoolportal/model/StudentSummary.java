package com.highschoolportal.model;

import java.time.LocalDate;

// Stores the information displayed when viewing or filtering students 
public class StudentSummary {

     // The student's unique ID
    private final int studentID;

    // The student's full name
    private final String studentName;

    // The student's school email
    private final String email;

    // The student's DOB
    private final LocalDate dob;

    // The academic year the student is enrolled in.
    private final String academicYearName;

    // The student's current certificate qualification status
    private final String certificateStatus;

    /**
     * Creates the student details shown in manager-facing student lists.
     *
     * @param studentID student's identifier
     * @param studentName student's full name
     * @param email student's email address
     * @param dob student's date of birth
     * @param academicYearName student's academic-year name
     * @param certificateStatus current qualification status
     */
    public StudentSummary(int studentID, String studentName, String email, LocalDate dob,
                          String academicYearName, String certificateStatus) {
        this.studentID = studentID;
        this.studentName = studentName;
        this.email = email;
        this.dob = dob;
        this.academicYearName = academicYearName;
        this.certificateStatus = certificateStatus;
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

    /** @return the student's current certificate status */
    public String getCertificateStatus() {
        return certificateStatus;
    }
}
