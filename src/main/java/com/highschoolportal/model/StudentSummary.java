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

    public StudentSummary(int studentID, String studentName, String email, LocalDate dob,
                          String academicYearName, String certificateStatus) {
        this.studentID = studentID;
        this.studentName = studentName;
        this.email = email;
        this.dob = dob;
        this.academicYearName = academicYearName;
        this.certificateStatus = certificateStatus;
    }

    // Getters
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

    public String getCertificateStatus() {
        return certificateStatus;
    }
}
