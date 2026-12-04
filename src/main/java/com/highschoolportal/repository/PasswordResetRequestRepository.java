package com.highschoolportal.repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.PasswordResetRequest;

/** Persists and retrieves user password-reset requests and review outcomes. */
public class PasswordResetRequestRepository {

    /**
     * Finds credentials for a teacher or student by case-insensitive email.
     *
     * @param email email address to search for
     * @return matching credentials ID, or {@code null} if no account matches
     * @throws SQLException if multiple accounts share the email or the query fails
     */
    public Integer findTeacherOrStudentCredentialsID(String email) throws SQLException {
        String sql = """
                SELECT CredentialsID
                FROM Teacher
                WHERE LOWER(Email) = LOWER(?)
                UNION
                SELECT CredentialsID
                FROM Student
                WHERE LOWER(Email) = LOWER(?)
                """;
        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email.trim());
            statement.setString(2, email.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                int id = result.getInt("CredentialsID");
                if (result.next()) throw new SQLException("Email belongs to more than one account.");
                return id;
            }
        }
    }

    /**
     * Checks whether a credentials ID already has a pending reset request.
     *
     * @param credentialsID account credentials identifier
     * @return {@code true} when a pending request exists
     * @throws SQLException if the query fails
     */
    public boolean hasPendingRequest(int credentialsID) throws SQLException {
        String sql = "SELECT 1 FROM PasswordResetRequest WHERE CredentialsID = ? AND Status = 'Pending' LIMIT 1";
        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, credentialsID);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        }
    }

    /**
     * Inserts a pending reset request for teacher or student credentials.
     *
     * @param credentialsID account credentials identifier
     * @throws SQLException if the insert fails
     */
    public void insertRequest(int credentialsID) throws SQLException {
        String sql = "INSERT INTO PasswordResetRequest (CredentialsID, Status, RequestedAt) VALUES (?, 'Pending', CURRENT_TIMESTAMP)";
        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, credentialsID);
            statement.executeUpdate();
        }
    }

    /**
     * Lists pending teacher and student requests in request-time order.
     *
     * @return pending requests with account names, email, and role
     * @throws SQLException if the query or result mapping fails
     */
    public List<PasswordResetRequest> findPendingRequests() throws SQLException {
        String sql = """
                SELECT pr.RequestID, pr.CredentialsID, pr.Status, pr.RequestedAt,
                       c.Role,
                       COALESCE(t.FName, s.FName) AS FName,
                       COALESCE(t.LName, s.LName) AS LName,
                       COALESCE(t.Email, s.Email) AS Email
                FROM PasswordResetRequest pr
                JOIN Credentials c ON c.CredentialsID = pr.CredentialsID
                LEFT JOIN Teacher t ON t.CredentialsID = c.CredentialsID
                LEFT JOIN Student s ON s.CredentialsID = c.CredentialsID
                WHERE pr.Status = 'Pending'
                ORDER BY pr.RequestedAt ASC
                """;
        List<PasswordResetRequest> requests = new ArrayList<>();
        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Timestamp requested = result.getTimestamp("RequestedAt");
                requests.add(new PasswordResetRequest(
                        result.getInt("RequestID"), result.getInt("CredentialsID"),
                        result.getString("FName"), result.getString("LName"),
                        result.getString("Email"), result.getString("Role"),
                        result.getString("Status"),
                        requested == null ? null : requested.toLocalDateTime()));
            }
        }
        return requests;
    }

    /**
     * Rejects a pending request and records the reviewing manager credentials.
     *
     * @param requestID request to reject
     * @param managerCredentialsID reviewing manager credentials identifier
     * @throws SQLException if the request is no longer pending or the update fails
     */
    public void rejectRequest(int requestID, int managerCredentialsID) throws SQLException {
        String sql = """
                UPDATE PasswordResetRequest
                SET Status = 'Rejected', ReviewedAt = CURRENT_TIMESTAMP,
                    ReviewedByCredentialsID = ?
                WHERE RequestID = ? AND Status = 'Pending'
                """;
        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, managerCredentialsID);
            statement.setInt(2, requestID);
            if (statement.executeUpdate() != 1) throw new SQLException("The request is no longer pending.");
        }
    }

    /**
     * Transactionally approves a teacher or student request by resetting the
     * password to the account's date of birth and requiring a password change.
     *
     * @param requestID request to approve
     * @param managerCredentialsID reviewing manager credentials identifier
     * @throws SQLException if the request is unavailable, the target account is invalid,
     *         or any transaction operation fails
     */
    public void resetToDateOfBirth(int requestID, int managerCredentialsID) throws SQLException {
        String requestSql = """
                SELECT pr.CredentialsID, c.Role
                FROM PasswordResetRequest pr
                JOIN Credentials c ON c.CredentialsID = pr.CredentialsID
                WHERE pr.RequestID = ? AND pr.Status = 'Pending'
                FOR UPDATE
                """;
        String dobSql = """
                SELECT DOB FROM Teacher WHERE CredentialsID = ?
                UNION ALL
                SELECT DOB FROM Student WHERE CredentialsID = ?
                """;
        String credentialSql = "UPDATE Credentials SET PasswordHash = ?, MustChangePassword = TRUE WHERE CredentialsID = ?";
        String requestUpdateSql = """
                UPDATE PasswordResetRequest
                SET Status = 'Approved', ReviewedAt = CURRENT_TIMESTAMP,
                    ReviewedByCredentialsID = ?
                WHERE RequestID = ? AND Status = 'Pending'
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection()) {
            connection.setAutoCommit(false);
            try {
                int credentialsID;
                String role;
                try (PreparedStatement statement = connection.prepareStatement(requestSql)) {
                    statement.setInt(1, requestID);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("The request is no longer pending.");
                        credentialsID = result.getInt("CredentialsID");
                        role = result.getString("Role");
                    }
                }

                if (!"Teacher".equalsIgnoreCase(role) && !"Student".equalsIgnoreCase(role))
                    throw new SQLException("Only Teacher and Student accounts can be reset here.");

                Date dob;
                try (PreparedStatement statement = connection.prepareStatement(dobSql)) {
                    statement.setInt(1, credentialsID);
                    statement.setInt(2, credentialsID);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) throw new SQLException("Could not find the account date of birth.");
                        dob = result.getDate("DOB");
                        if (dob == null) throw new SQLException("The account has no date of birth recorded.");
                        if (result.next()) throw new SQLException("More than one Teacher/Student account uses these credentials.");
                    }
                }

                // The agreed project assumption uses DOB as the temporary password.
                String temporaryPassword = dob.toLocalDate().toString();
                String hash = at.favre.lib.crypto.bcrypt.BCrypt.withDefaults()
                        .hashToString(12, temporaryPassword.toCharArray());
                try (PreparedStatement statement = connection.prepareStatement(credentialSql)) {
                    statement.setString(1, hash);
                    statement.setInt(2, credentialsID);
                    if (statement.executeUpdate() != 1) throw new SQLException("Could not update credentials.");
                }
                try (PreparedStatement statement = connection.prepareStatement(requestUpdateSql)) {
                    statement.setInt(1, managerCredentialsID);
                    statement.setInt(2, requestID);
                    if (statement.executeUpdate() != 1) throw new SQLException("Could not complete the reset request.");
                }
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                if (exception instanceof SQLException sqlException) throw sqlException;
                throw new SQLException("Password reset failed.", exception);
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    /**
     * Finds manager credentials by case-insensitive email.
     *
     * @param email manager email address
     * @return matching credentials ID, or {@code null} if no manager matches
     * @throws SQLException if multiple manager accounts share the email or the query fails
     */
    public Integer findManagerCredentialsID(String email) throws SQLException {

    String sql = """
            SELECT CredentialsID
            FROM Manager
            WHERE LOWER(Email) = LOWER(?)
            """;

    try (Connection connection = MySQLConnect.getInstance().getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setString(1, email.trim());

        try (ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                return null;
            }

            int credentialsID = result.getInt("CredentialsID");

            if (result.next()) {
                throw new SQLException(
                        "Email belongs to more than one Manager account.");
            }

            return credentialsID;
        }
    }
}

/**
 * Stores a pending manager reset request with the requested password hash.
 *
 * @param credentialsID manager credentials identifier
 * @param requestedPasswordHash hash of the requested replacement password
 * @throws SQLException if the insert fails
 */
public void insertManagerRequest(int credentialsID, String requestedPasswordHash)
        throws SQLException {

    String sql = """
            INSERT INTO PasswordResetRequest
            (CredentialsID, RequestedPasswordHash, Status, RequestedAt)
            VALUES (?, ?, 'Pending', CURRENT_TIMESTAMP)
            """;

    try (Connection connection = MySQLConnect.getInstance().getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, credentialsID);
        statement.setString(2, requestedPasswordHash);
        statement.executeUpdate();
    }
}

/**
 * Lists pending manager reset requests in request-time order.
 *
 * @return pending manager requests with account details
 * @throws SQLException if the query or result mapping fails
 */
public List<PasswordResetRequest> findPendingManagerRequests()
        throws SQLException {

    String sql = """
            SELECT
                pr.RequestID,
                pr.CredentialsID,
                pr.Status,
                pr.RequestedAt,
                c.Role,
                m.FName,
                m.LName,
                m.Email
            FROM PasswordResetRequest pr
            JOIN Credentials c
                ON c.CredentialsID = pr.CredentialsID
            JOIN Manager m
                ON m.CredentialsID = c.CredentialsID
            WHERE pr.Status = 'Pending'
              AND c.Role = 'Manager'
            ORDER BY pr.RequestedAt ASC
            """;

    List<PasswordResetRequest> requests = new ArrayList<>();

    try (Connection connection = MySQLConnect.getInstance().getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet result = statement.executeQuery()) {

        while (result.next()) {
            Timestamp requestedAt = result.getTimestamp("RequestedAt");

            requests.add(new PasswordResetRequest(
                    result.getInt("RequestID"),
                    result.getInt("CredentialsID"),
                    result.getString("FName"),
                    result.getString("LName"),
                    result.getString("Email"),
                    result.getString("Role"),
                    result.getString("Status"),
                    requestedAt == null
                            ? null
                            : requestedAt.toLocalDateTime()
            ));
        }
    }

    return requests;
}

/**
 * Transactionally applies the requested password hash and approves a manager request.
 *
 * @param requestID request to approve
 * @param adminCredentialsID reviewing system administrator credentials
 * @throws SQLException if the request is unavailable, has no requested password,
 *         or any transaction operation fails
 */
public void approveManagerRequest(int requestID, int adminCredentialsID)
        throws SQLException {

    String requestSql = """
            SELECT CredentialsID, RequestedPasswordHash
            FROM PasswordResetRequest
            WHERE RequestID = ?
              AND Status = 'Pending'
            FOR UPDATE
            """;

    String credentialSql = """
            UPDATE Credentials
            SET PasswordHash = ?,
                MustChangePassword = FALSE
            WHERE CredentialsID = ?
            """;

    String requestUpdateSql = """
            UPDATE PasswordResetRequest
            SET Status = 'Approved',
                ReviewedAt = CURRENT_TIMESTAMP,
                ReviewedByCredentialsID = ?
            WHERE RequestID = ?
              AND Status = 'Pending'
            """;

    try (Connection connection = MySQLConnect.getInstance().getConnection()) {

        connection.setAutoCommit(false);

        try {
            int credentialsID;
            String requestedPasswordHash;

            try (PreparedStatement statement =
                         connection.prepareStatement(requestSql)) {

                statement.setInt(1, requestID);

                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException(
                                "The request is no longer pending.");
                    }

                    credentialsID = result.getInt("CredentialsID");
                    requestedPasswordHash =
                            result.getString("RequestedPasswordHash");
                }
            }

            if (requestedPasswordHash == null
                    || requestedPasswordHash.isBlank()) {
                throw new SQLException(
                        "This request does not contain a requested password.");
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(credentialSql)) {

                statement.setString(1, requestedPasswordHash);
                statement.setInt(2, credentialsID);

                if (statement.executeUpdate() != 1) {
                    throw new SQLException(
                            "Could not update the Manager credentials.");
                }
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(requestUpdateSql)) {

                statement.setInt(1, adminCredentialsID);
                statement.setInt(2, requestID);

                if (statement.executeUpdate() != 1) {
                    throw new SQLException(
                            "Could not complete the Manager reset request.");
                }
            }

            connection.commit();

        } catch (Exception exception) {
            connection.rollback();

            if (exception instanceof SQLException sqlException) {
                throw sqlException;
            }

            throw new SQLException(
                    "Manager password reset approval failed.",
                    exception);

        } finally {
            connection.setAutoCommit(true);
        }
    }
}

/**
 * Rejects a pending manager reset request and records its reviewing administrator.
 *
 * @param requestID request to reject
 * @param adminCredentialsID reviewing system administrator credentials
 * @throws SQLException if the request is no longer pending or the update fails
 */
public void rejectManagerRequest(int requestID, int adminCredentialsID)
        throws SQLException {

    String sql = """
            UPDATE PasswordResetRequest
            SET Status = 'Rejected',
                ReviewedAt = CURRENT_TIMESTAMP,
                ReviewedByCredentialsID = ?
            WHERE RequestID = ?
              AND Status = 'Pending'
            """;

    try (Connection connection = MySQLConnect.getInstance().getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, adminCredentialsID);
        statement.setInt(2, requestID);

        if (statement.executeUpdate() != 1) {
            throw new SQLException("The request is no longer pending.");
        }
    }
}
}
