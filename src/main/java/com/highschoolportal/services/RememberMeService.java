
package com.highschoolportal.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.OptionalInt;

import com.highschoolportal.repository.RememberMeTokenRepository;

/** Creates, validates, hashes, and revokes persistent remember-me tokens. */
public class RememberMeService {

    private final RememberMeTokenRepository repository;
    private final SecureRandom secureRandom = new SecureRandom();

    /** Creates the service with the default token repository. */
    public RememberMeService() {
        this(new RememberMeTokenRepository());
    }

    /**
     * Creates the service with a specific token repository.
     *
     * @param repository repository used to persist token hashes
     */
    public RememberMeService(RememberMeTokenRepository repository) {
        this.repository = repository;
    }

    /**
     * Generates a random token and stores only its SHA-256 hash.
     *
     * @param credentialsID account credential identifier
     * @return the raw token to retain on the client
     * @throws IllegalArgumentException if the credential ID is not positive
     * @throws SQLException if the token hash cannot be saved
     */
    public String createToken(int credentialsID) throws SQLException {

        if (credentialsID <= 0) {
            throw new IllegalArgumentException("Invalid credentials ID");
        }

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        repository.save(credentialsID, hashToken(token));

        return token;
    }

    /**
     * Looks up the account associated with a nonblank token.
     *
     * @param token raw token to validate
     * @return the active account ID when the token is valid; otherwise empty
     * @throws SQLException if token lookup fails
     */
    public OptionalInt validateToken(String token)
            throws SQLException {

        if (token == null || token.isBlank()) {
            return OptionalInt.empty();
        }

        return repository.findValidCredentialsID(
                hashToken(token)
        );
    }

    /**
     * Revokes a nonblank token; null or blank values are ignored.
     *
     * @param token raw token to revoke
     * @throws SQLException if token revocation fails
     */
    public void revokeToken(String token) throws SQLException {

        if (token == null || token.isBlank()) {
            return;
        }

        repository.revoke(hashToken(token));
    }

    /**
     * Encodes a token's SHA-256 digest as lowercase hexadecimal.
     *
     * @param token token to hash
     * @return hexadecimal SHA-256 digest
     * @throws IllegalStateException if SHA-256 is unavailable
     */
    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable", e
            );
        }
    }
}
