package com.highschoolportal.model;

public class Manager extends User {
    public enum SuperManagerStatus {
        NONE,
        PENDING,
        APPROVED
    }

    private SuperManagerStatus superManagerStatus;
    private int schoolID;

    /**
     * Creates a manager who is not yet associated with a school.
     *
     * @param userID manager's user identifier
     * @param fName manager's first name
     * @param lName manager's last name
     * @param email manager's email address
     * @param credentialsID manager's credentials identifier
     * @param superManagerStatus manager's elevated-role status
     */
    public Manager(int userID, String fName, String lName, String email, int credentialsID,
            SuperManagerStatus superManagerStatus) {
        super(userID, fName, lName, email, credentialsID);
        this.superManagerStatus = superManagerStatus;
        this.schoolID = -1;
    } // still doesnt belong to a school

    /**
     * Creates a manager associated with a school.
     *
     * @param userID manager's user identifier
     * @param fName manager's first name
     * @param lName manager's last name
     * @param email manager's email address
     * @param credentialsID manager's credentials identifier
     * @param superManagerStatus manager's elevated-role status
     * @param schoolID identifier of the manager's school
     */
    public Manager(int userID, String fName, String lName, String email, int credentialsID,
            SuperManagerStatus superManagerStatus, int schoolID) {
        super(userID, fName, lName, email, credentialsID);
        this.superManagerStatus = superManagerStatus;
        this.schoolID = schoolID;
    } // has a school

    /** @return the manager's school identifier, or {@code -1} if unassigned */
    public int getSchoolID() {
        return this.schoolID;
    }

    /**
     * Sets the manager's school association.
     *
     * @param schoolID identifier of the school
     */
    public void setSchoolID(int schoolID) {
        this.schoolID = schoolID;
    }

    /** @return the manager's elevated-role status */
    public SuperManagerStatus getSuperManagerStatus() {
        return this.superManagerStatus;
    }

    /**
     * Updates the manager's elevated-role status.
     *
     * @param newStatus status to assign
     */
    public void setSuperManagerStatus(SuperManagerStatus newStatus) {
        this.superManagerStatus = newStatus;
    }
}
