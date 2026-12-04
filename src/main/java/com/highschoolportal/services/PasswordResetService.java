package com.highschoolportal.services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.PasswordResetRequest;
import com.highschoolportal.repository.PasswordResetRequestRepository;

import at.favre.lib.crypto.bcrypt.BCrypt;

/** Processes password-reset requests for students, teachers, and managers. */
public class PasswordResetService {
    private final PasswordResetRequestRepository repository = new PasswordResetRequestRepository();

    /**
     * Submits a password reset request for a teacher or student account.
     *
     * @param email email address of the account requesting a reset
     * @throws IllegalArgumentException if the email is missing, no matching account exists,
     *         or a request is already pending
     * @throws SQLException if the repository cannot store or check the request
     */
    public void submitRequest(String email) throws SQLException {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("Enter your school email address.");
        Integer credentialsID = repository.findTeacherOrStudentCredentialsID(email);
        if (credentialsID == null) throw new IllegalArgumentException("No Teacher or Student account was found for that email.");
        if (repository.hasPendingRequest(credentialsID)) throw new IllegalArgumentException("A password reset request is already pending.");
        repository.insertRequest(credentialsID);
    }

    /**
     * Retrieves pending teacher and student reset requests.
     *
     * @return pending reset requests
     * @throws SQLException if the repository cannot retrieve the requests
     */
    public List<PasswordResetRequest> getPendingRequests() throws SQLException {
        return repository.findPendingRequests();
    }

    /**
     * Resets a teacher or student password to the account's date of birth.
     *
     * @param requestID reset request to approve
     * @param managerCredentialsID credentials of the approving manager
     * @throws IllegalArgumentException if the credentials do not belong to a manager
     * @throws SQLException if authorization lookup or reset fails
     */
    public void approveAndReset(int requestID, int managerCredentialsID) throws SQLException {
        ensureManager(managerCredentialsID);
        repository.resetToDateOfBirth(requestID, managerCredentialsID);
    }

    /**
     * Rejects a teacher or student reset request after verifying the manager.
     *
     * @param requestID reset request to reject
     * @param managerCredentialsID credentials of the rejecting manager
     * @throws IllegalArgumentException if the credentials do not belong to a manager
     * @throws SQLException if authorization lookup or request rejection fails
     */
    public void reject(int requestID, int managerCredentialsID) throws SQLException {
        ensureManager(managerCredentialsID);
        repository.rejectRequest(requestID, managerCredentialsID);
    }

    /**
     * Ensures the credentials identify a manager account.
     *
     * @param credentialsID credentials to verify
     * @throws IllegalArgumentException if the ID is invalid or does not identify a manager
     * @throws SQLException if the role lookup fails
     */
    private void ensureManager(int credentialsID) throws SQLException {
        if (credentialsID <= 0) throw new IllegalArgumentException("A logged-in School Manager is required.");
        String sql = "SELECT Role FROM Credentials WHERE CredentialsID = ?";
        try (var connection = MySQLConnect.getInstance().getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, credentialsID);
            try (var result = statement.executeQuery()) {
                if (!result.next() || !"Manager".equalsIgnoreCase(result.getString("Role")))
                    throw new IllegalArgumentException("Only a School Manager can process password reset requests.");
            }
        }
    }

    /**
     * Verifies the current password and replaces it with a validated new password.
     *
     * @param credentialsID account credential identifier
     * @param currentPassword current password in plain text
     * @param newPassword replacement password
     * @param confirmPassword repeated replacement password
     * @throws IllegalArgumentException if fields do not match, violate policy,
     *         the account is missing, or the current password is incorrect
     * @throws SQLException if credentials cannot be read or updated
     */
    public void updatePassword(int credentialsID, String currentPassword, String newPassword,
                               String confirmPassword) throws SQLException {
        if (credentialsID <= 0) throw new IllegalArgumentException("A logged-in user is required.");
        if (currentPassword == null || currentPassword.isEmpty()) throw new IllegalArgumentException("Enter your current password.");
        validatePassword(newPassword);
        if (!newPassword.equals(confirmPassword)) throw new IllegalArgumentException("The new passwords do not match.");

        String selectSql = "SELECT PasswordHash FROM Credentials WHERE CredentialsID = ?";
        String updateSql = "UPDATE Credentials SET PasswordHash = ?, MustChangePassword = FALSE WHERE CredentialsID = ?";
        try (Connection connection = MySQLConnect.getInstance().getConnection()) {
            String currentHash;
            try (PreparedStatement statement = connection.prepareStatement(selectSql)) {
                statement.setInt(1, credentialsID);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new IllegalArgumentException("Account credentials were not found.");
                    currentHash = result.getString("PasswordHash");
                }
            }
            BCrypt.Result verification = BCrypt.verifyer().verify(currentPassword.toCharArray(), currentHash);
            if (!verification.verified) throw new IllegalArgumentException("Your current password is incorrect.");
            String newHash = BCrypt.withDefaults().hashToString(12, newPassword.toCharArray());
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                statement.setString(1, newHash);
                statement.setInt(2, credentialsID);
                if (statement.executeUpdate() != 1) throw new SQLException("Password could not be updated.");
            }
        }
    }

    /**
     * Enforces the password length and character-class requirements.
     *
     * @param password password to check
     * @throws IllegalArgumentException if the password is null or violates the policy
     */
    private void validatePassword(String password) {
        if (password == null || password.length() < 8
                || !password.matches(".*[A-Z].*")
                || !password.matches(".*[a-z].*")
                || !password.matches(".*\\d.*")
                || !password.matches(".*[^A-Za-z0-9].*")) {
            throw new IllegalArgumentException("Password must contain at least 8 characters, an uppercase letter, a lowercase letter, a number, and a special character.");
        }
    }

    /**
     * Submits a manager reset request with a hash of the requested new password.
     *
     * @param email manager account email address
     * @param newPassword requested replacement password
     * @throws IllegalArgumentException if the values are invalid, no manager account
     *         exists, or another request is pending
     * @throws SQLException if the repository cannot locate or store the request
     */
public void submitManagerRequest(String email, String newPassword)
        throws SQLException {

    if (email == null || email.isBlank()) {
        throw new IllegalArgumentException(
                "Enter your school email address.");
    }

    if (newPassword == null || newPassword.isBlank()) {
        throw new IllegalArgumentException("Enter a new password.");
    }

    validatePassword(newPassword);

    Integer credentialsID =
            repository.findManagerCredentialsID(email);

    if (credentialsID == null) {
        throw new IllegalArgumentException(
                "No School Manager account was found for that email.");
    }

    if (repository.hasPendingRequest(credentialsID)) {
        throw new IllegalArgumentException(
                "A password reset request is already pending.");
    }

    String requestedPasswordHash = BCrypt.withDefaults()
            .hashToString(12, newPassword.toCharArray());

    repository.insertManagerRequest(
            credentialsID,
            requestedPasswordHash
    );
}

/**
 * Lists pending manager password-reset requests.
 *
 * @return pending manager reset requests
 * @throws SQLException if the repository cannot retrieve the requests
 */
public List<PasswordResetRequest> getPendingManagerRequests()
        throws SQLException {

    return repository.findPendingManagerRequests();
}

/**
 * Approves a manager reset request after verifying the system administrator.
 *
 * @param requestID reset request to approve
 * @param adminCredentialsID credentials of the approving administrator
 * @throws IllegalArgumentException if the credentials do not identify an administrator
 * @throws SQLException if authorization lookup or approval fails
 */
public void approveManagerRequest(int requestID, int adminCredentialsID)
        throws SQLException {

    ensureSystemAdmin(adminCredentialsID);

    repository.approveManagerRequest(requestID, adminCredentialsID);
}

/**
 * Rejects a manager reset request after verifying the system administrator.
 *
 * @param requestID reset request to reject
 * @param adminCredentialsID credentials of the rejecting administrator
 * @throws IllegalArgumentException if the credentials do not identify an administrator
 * @throws SQLException if authorization lookup or rejection fails
 */
public void rejectManagerRequest(int requestID, int adminCredentialsID)
        throws SQLException {

    ensureSystemAdmin(adminCredentialsID);

    repository.rejectManagerRequest(requestID, adminCredentialsID);
}

/**
 * Ensures the credentials identify a system administrator account.
 *
 * @param credentialsID credentials to verify
 * @throws IllegalArgumentException if the ID is invalid or does not identify an administrator
 * @throws SQLException if the role lookup fails
 */
private void ensureSystemAdmin(int credentialsID) throws SQLException {

    if (credentialsID <= 0) {
        throw new IllegalArgumentException(
                "A logged-in System Administrator is required.");
    }

    String sql = """
            SELECT Role
            FROM Credentials
            WHERE CredentialsID = ?
            """;

    try (Connection connection = MySQLConnect.getInstance().getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, credentialsID);

        try (ResultSet result = statement.executeQuery()) {
            if (!result.next()
                    || !"Admin".equalsIgnoreCase(result.getString("Role"))) {
                throw new IllegalArgumentException(
                        "Only a System Administrator can process Manager "
                                + "password reset requests.");
            }
        }
    }
}

}
