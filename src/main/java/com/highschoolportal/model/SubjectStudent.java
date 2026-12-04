package com.highschoolportal.model;

// Stores information displayed to a teacher when viewing students enrolled in one of their subjects
public class SubjectStudent {

    // The student's unique ID
    private final int studentID;

    // The student's full name
    private final String studentName;

    // The student's school email
    private final String email;

    /**
     * Creates the student details shown in a subject roster.
     *
     * @param studentID student's identifier
     * @param studentName student's full name
     * @param email student's email address
     */
    public SubjectStudent(int studentID, String studentName, String email) {
        this.studentID = studentID;
        this.studentName = studentName;
        this.email = email;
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
}
