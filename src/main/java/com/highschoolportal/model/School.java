package com.highschoolportal.model;

public class School {

    private int schoolID;
    private String schoolName;
    private String schoolEmail;
    private String schoolEmailDomain;
    private String schoolAddress;
    private String schoolStatus;

    /**
     * Creates a school before it has been assigned an identifier.
     *
     * @param schoolName school's name
     * @param schoolEmail school's contact email
     * @param schoolEmailDomain approved email domain
     * @param schoolAddress school's address
     * @param schoolStatus current approval status
     */
    public School(String schoolName, String schoolEmail, String schoolEmailDomain, String schoolAddress, String schoolStatus) {
        this.schoolName = schoolName;
        this.schoolEmail = schoolEmail;
        this.schoolEmailDomain = schoolEmailDomain;
        this.schoolAddress = schoolAddress;
        this.schoolStatus = schoolStatus;

    }

    /**
     * Creates a school record with its identifier.
     *
     * @param schoolID school's identifier
     * @param schoolName school's name
     * @param schoolEmail school's contact email
     * @param schoolEmailDomain approved email domain
     * @param schoolAddress school's address
     * @param schoolStatus current approval status
     */
    public School(int schoolID, String schoolName, String schoolEmail, String schoolEmailDomain, String schoolAddress, String schoolStatus) {
        this.schoolID = schoolID;
        this.schoolName = schoolName;
        this.schoolEmail = schoolEmail;
        this.schoolEmailDomain = schoolEmailDomain;
        this.schoolAddress = schoolAddress;
        this.schoolStatus = schoolStatus;
    }

    /**
     * Replaces the school's current approval status.
     *
     * @param newStatus status to assign
     */
    public void updateStatus(String newStatus) {
        this.schoolStatus = newStatus;
    }

    /** @return the school's identifier */
    public int getSchoolID() {
        return this.schoolID;
    }

    /** @return the school's name */
    public String getSchoolName() {
        return this.schoolName;
    }

    /** @return the school's contact email */
    public String getSchoolEmail() {
        return this.schoolEmail;
    }

    /** @return the approved email domain */
    public String getSchoolEmailDomain() {
        return this.schoolEmailDomain;
    }

    /** @return the school's address */
    public String getSchoolAddress() {
        return this.schoolAddress;
    }

    /** @return the current approval status */
    public String getSchoolStatus() {
        return this.schoolStatus;
    }
}
