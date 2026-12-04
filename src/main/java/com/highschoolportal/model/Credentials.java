
package com.highschoolportal.model;

/**
 * Represents a user's authentication credentials.
 * Passwords are stored as hashes.
 */
public class Credentials {

    public enum Role {
        Admin, Manager, Teacher, Student
    }

    public enum Status {
        Active, Inactive
    }

    private final int id;
    private final Role role;
    private final String passwordHash;
    private final Status status;
    private final boolean mustChangePassword;

    /**
     * Creates a credentials record with its authentication state.
     *
     * @param id unique credentials identifier
     * @param role account role
     * @param passwordHash stored password hash
     * @param status whether the account is active
     * @param mustChangePassword whether a password change is required
     */
    public Credentials(int id, Role role, String passwordHash,
                       Status status, boolean mustChangePassword) {
        this.id = id;
        this.role = role;
        this.passwordHash = passwordHash;
        this.status = status;
        this.mustChangePassword = mustChangePassword;
    }

    /** @return the credentials identifier */
    public int getId() {
        return id;
    }

    /** @return the account role */
    public Role getRole() {
        return role;
    }

    /** @return the stored password hash */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** @return the current account status */
    public Status getStatus() {
        return status;
    }

    /** @return {@code true} if the user must change their password */
    public boolean mustChangePassword() {
        return mustChangePassword;
    }

    /** @return {@code true} when the credentials status is active */
    public boolean isActive() {
        return status == Status.Active;
    }
}
