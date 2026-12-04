package com.highschoolportal.model;

public class User {
    private int userID;
    private String fName;
    private String lName;
    private String email;
    private int credentialsID;

    /**
     * Creates a portal user profile.
     *
     * @param userID user's identifier
     * @param fName user's first name
     * @param lName user's last name
     * @param email user's email address
     * @param credentialsID user's credentials identifier
     */
    public User(int userID, String fName, String lName, String email, int credentialsID) {
        this.userID = userID;
        this.fName = fName;
        this.lName = lName;
        this.email = email;
        this.credentialsID = credentialsID;
    }

    /** @return the user's identifier */
    public int getUserID() {
        return this.userID;
    }

    /** @return the user's first name */
    public String getFirstName() {
        return this.fName;
    }

    /** @return the user's last name */
    public String getLastName() {
        return this.lName;
    }

    /** @return the user's email address */
    public String getEmail() {
        return this.email;
    }

    /** @return the user's credentials identifier */
    public int getCredentialsID() {
        return this.credentialsID;
    }
}
