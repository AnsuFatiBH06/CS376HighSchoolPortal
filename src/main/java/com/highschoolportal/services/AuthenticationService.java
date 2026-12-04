package com.highschoolportal.services;

import java.sql.SQLException;
import java.util.Optional;

import com.highschoolportal.model.Credentials;
import com.highschoolportal.model.User;
import com.highschoolportal.repository.CredentialsRepository;
import com.highschoolportal.repository.UserRepository;

import at.favre.lib.crypto.bcrypt.BCrypt;

/** Authenticates accounts and resolves their corresponding application users. */
public class AuthenticationService {

    private final CredentialsRepository credentialsRepository;
    private final UserRepository userRepository;

    /** Result of a successful login, including the account role and password-change flag. */
    public record LoginResult(
            User user,
            Credentials.Role role,
            boolean mustChangePassword
            ) {}

    /** Creates an authentication service with the default repositories. */
    public AuthenticationService() {
        this(
                new CredentialsRepository(),
                new UserRepository()
        );
    }

    /**
     * Creates an authentication service using the supplied repositories.
     *
     * @param credentialsRepository repository for credential records
     * @param userRepository repository for role-specific user profiles
     */
    public AuthenticationService(
            CredentialsRepository credentialsRepository,
            UserRepository userRepository) {

        this.credentialsRepository = credentialsRepository;
        this.userRepository = userRepository;
    }

    /**
     * Authenticates an active account and loads its user profile.
     *
     * @param email account email address
     * @param password password characters to verify
     * @return a login result when credentials and profile are valid; otherwise empty
     * @throws SQLException if either repository cannot access the database
     */
    public Optional<LoginResult> login(
            String email,
            char[] password
    ) throws SQLException {

        if (email == null || email.isBlank()
                || password == null || password.length == 0) {
            return Optional.empty();
        }

        Optional<Credentials> account
                = credentialsRepository.findByEmail(email.trim());

        if (account.isEmpty()) {
            return Optional.empty();
        }

        Credentials credentials = account.get();

        if (!credentials.isActive()) {
            return Optional.empty();
        }

        boolean matches;

        try {
            matches = BCrypt.verifyer()
                    .verify(password, credentials.getPasswordHash()).verified;
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }

        if (!matches) {
            return Optional.empty();
        }

        Optional<User> user = userRepository.findByCredentialsId(
                credentials.getId(),
                credentials.getRole()
        );

        if (user.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new LoginResult(
                user.get(),
                credentials.getRole(),
                credentials.mustChangePassword()
        ));
    }

    /**
     * Restores a login by credential ID, excluding inactive accounts and accounts
     * that still require a password change.
     *
     * @param credentialsID account credential identifier
     * @return a login result when the account can be restored; otherwise empty
     * @throws SQLException if either repository cannot access the database
     */
    public Optional<LoginResult> restoreLogin(int credentialsID)
            throws SQLException {

        Optional<Credentials> account
                = credentialsRepository.findById(credentialsID);

        if (account.isEmpty()) {
            return Optional.empty();
        }

        Credentials credentials = account.get();

        if (!credentials.isActive()
                || credentials.mustChangePassword()) {
            return Optional.empty();
        }

        Optional<User> user
                = userRepository.findByCredentialsId(
                        credentials.getId(),
                        credentials.getRole()
                );

        return user.map(value -> new LoginResult(
                value,
                credentials.getRole(),
                false
        ));
    }

}
