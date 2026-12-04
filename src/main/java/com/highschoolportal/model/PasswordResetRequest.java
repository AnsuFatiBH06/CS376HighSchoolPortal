package com.highschoolportal.model;

import java.time.LocalDateTime;

public class PasswordResetRequest {
    private final int requestID;
    private final int credentialsID;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String role;
    private final String status;
    private final LocalDateTime requestedAt;

    /**
     * Creates a password-reset request summary.
     *
     * @param requestID request identifier
     * @param credentialsID account credentials identifier
     * @param firstName requester's first name
     * @param lastName requester's last name
     * @param email requester's email address
     * @param role requester's account role
     * @param status current request status
     * @param requestedAt time the request was submitted
     */
    public PasswordResetRequest(int requestID, int credentialsID, String firstName,
            String lastName, String email, String role, String status,
            LocalDateTime requestedAt) {
        this.requestID = requestID;
        this.credentialsID = credentialsID;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.role = role;
        this.status = status;
        this.requestedAt = requestedAt;
    }

    /** @return the request identifier */
    public int getRequestID() { return requestID; }
    /** @return the account credentials identifier */
    public int getCredentialsID() { return credentialsID; }
    /** @return the requester's first name */
    public String getFirstName() { return firstName; }
    /** @return the requester's last name */
    public String getLastName() { return lastName; }
    /** @return the requester's email address */
    public String getEmail() { return email; }
    /** @return the requester's account role */
    public String getRole() { return role; }
    /** @return the current request status */
    public String getStatus() { return status; }
    /** @return the time the request was submitted */
    public LocalDateTime getRequestedAt() { return requestedAt; }
}
