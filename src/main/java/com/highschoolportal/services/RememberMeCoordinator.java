
package com.highschoolportal.services;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;
import java.util.OptionalInt;

/** Coordinates local token storage, token validation, account restoration, and rotation. */
public class RememberMeCoordinator {

    private final RememberMeService tokens =
            new RememberMeService();

    private final LocalTokenStore store =
            new LocalTokenStore();

    private final AuthenticationService auth =
            new AuthenticationService();

    /**
     * Creates and stores a remember-me token for the account.
     *
     * @param credentialsID account credential identifier
     * @throws SQLException if token persistence in the repository fails
     * @throws IOException if the local token cannot be stored
     */
    public void remember(int credentialsID)
            throws SQLException, IOException {

        String token = tokens.createToken(credentialsID);

        try {
            store.save(token);
        } catch (IOException e) {
            tokens.revokeToken(token);
            throw e;
        }
    }

    /**
     * Restores the saved login, removing invalid tokens and rotating valid ones.
     *
     * @return the restored login when the saved token and account are valid
     * @throws SQLException if token validation, revocation, or account lookup fails
     * @throws IOException if local token storage cannot be read, removed, or rotated
     */
    public Optional<AuthenticationService.LoginResult> restore()
            throws SQLException, IOException {

        Optional<String> saved = store.load();

        if (saved.isEmpty()) {
            return Optional.empty();
        }

        String oldToken = saved.get();

        OptionalInt id = tokens.validateToken(oldToken);

        if (id.isEmpty()) {
            store.delete();
            return Optional.empty();
        }

        Optional<AuthenticationService.LoginResult> result =
                auth.restoreLogin(id.getAsInt());

        if (result.isEmpty()) {
            tokens.revokeToken(oldToken);
            store.delete();
            return Optional.empty();
        }

        // Rotate the token after successful restoration
        remember(id.getAsInt());
        tokens.revokeToken(oldToken);

        return result;
    }

    /**
     * Removes the local token and revokes it in the repository when present.
     *
     * @throws SQLException if repository revocation fails
     * @throws IOException if the local token cannot be read or deleted
     */
    public void forget() throws SQLException, IOException {
        Optional<String> saved = store.load();

        store.delete();

        if (saved.isPresent()) {
            tokens.revokeToken(saved.get());
        }
    }
}
