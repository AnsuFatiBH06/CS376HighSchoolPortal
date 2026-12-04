package com.highschoolportal.model;

public class SystemAdmin extends User {
    /**
     * Creates a system administrator account.
     *
     * @param userID administrator's user identifier
     * @param fName administrator's first name
     * @param lName administrator's last name
     * @param email administrator's email address
     * @param credentialsID administrator's credentials identifier
     */
    public SystemAdmin(int userID, String fName, String lName, String email, int credentialsID) {
        super(userID, fName, lName, email, credentialsID);
    }
    
    /**
     * Approval operation placeholder retained by the administrator model.
     *
     * @param schoolID identifier of the school to approve
     */
    public void approveSchool(int schoolID) {

    }
    
    /**
     * Rejection operation placeholder retained by the administrator model.
     *
     * @param schoolID identifier of the school to reject
     * @param reason1 first rejection reason
     * @param reason2 second rejection reason
     * @param reason3 third rejection reason
     */
    public void rejectSchool(int schoolID, String reason1, String reason2, String reason3) {

    }
}
