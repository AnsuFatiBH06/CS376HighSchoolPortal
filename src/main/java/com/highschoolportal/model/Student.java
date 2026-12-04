package com.highschoolportal.model;

public class Student extends User {
    private int schoolID;

    /**
     * Creates a student associated with a school.
     *
     * @param userID student's user identifier
     * @param fName student's first name
     * @param lName student's last name
     * @param email student's email address
     * @param credentialsID student's credentials identifier
     * @param schoolID identifier of the student's school
     */
    public Student(int userID, String fName, String lName, String email, int credentialsID, int schoolID) {
        super(userID, fName, lName, email, credentialsID);
        this.schoolID = schoolID;
    }

    /**
     * Creates a student without an assigned school.
     *
     * @param userID student's user identifier
     * @param fName student's first name
     * @param lName student's last name
     * @param email student's email address
     * @param credentialsID student's credentials identifier
     */
    public Student(int userID, String fName, String lName, String email, int credentialsID) {
        super(userID, fName, lName, email, credentialsID);
        this.schoolID = -1;
    }

    /** @return the student's school identifier, or {@code -1} if unassigned */
    public int getSchoolID() {
        return this.schoolID;
    }
}
