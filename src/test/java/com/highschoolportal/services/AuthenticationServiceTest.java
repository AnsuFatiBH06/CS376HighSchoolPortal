
package com.highschoolportal.services;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.highschoolportal.model.Credentials;
import com.highschoolportal.model.User;
import com.highschoolportal.repository.CredentialsRepository;
import com.highschoolportal.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Tests login and remembered-login behavior with fake credential and user repositories. */
class AuthenticationServiceTest {

    private FakeCredentialsRepository credentialsRepo;
    private FakeUserRepository userRepo;
    private AuthenticationService service;

    private final String email = "test@example.com";
    private final String password = "TestPassword123!";

    /** Creates fresh fakes and a matching test user before each scenario. */
    @BeforeEach
    void setup() {
        credentialsRepo = new FakeCredentialsRepository();
        userRepo = new FakeUserRepository();

        service = new AuthenticationService(
                credentialsRepo,
                userRepo
        );

        userRepo.user = Optional.of(
                new User(1, "Test", "User", email, 1)
        );
    }

    /**
     * Builds a test account with the requested status and password-change flag.
     * @param status account status to assign
     * @param mustChangePassword whether login should require a password change
     * @return a credential containing a BCrypt hash of the test password
     */
    private Credentials account(
            Credentials.Status status,
            boolean mustChangePassword) {

        String hash = BCrypt.withDefaults()
                .hashToString(4, password.toCharArray());

        return new Credentials(
                1,
                Credentials.Role.Admin,
                hash,
                status,
                mustChangePassword
        );
    }

    /** Verifies a correct password authenticates an active account. */
    @Test
    void correctPasswordAllowsLogin() throws SQLException {
        credentialsRepo.account = Optional.of(
                account(Credentials.Status.Active, false)
        );

        var result = service.login(
                email, password.toCharArray()
        );

        assertTrue(result.isPresent());
        assertEquals(Credentials.Role.Admin, result.get().role());
        assertEquals(1, result.get().user().getCredentialsID());
    }

    /** Verifies an incorrect password does not authenticate. */
    @Test
    void incorrectPasswordIsRejected() throws SQLException {
        credentialsRepo.account = Optional.of(
                account(Credentials.Status.Active, false)
        );

        var result = service.login(
                email, "WrongPassword!".toCharArray()
        );

        assertTrue(result.isEmpty());
    }

    /** Verifies an unknown email does not authenticate. */
    @Test
    void unknownEmailIsRejected() throws SQLException {
        credentialsRepo.account = Optional.empty();

        assertTrue(
                service.login(email, password.toCharArray()).isEmpty()
        );
    }

    /** Verifies inactive credentials cannot authenticate. */
    @Test
    void inactiveAccountIsRejected() throws SQLException {
        credentialsRepo.account = Optional.of(
                account(Credentials.Status.Inactive, false)
        );

        assertTrue(
                service.login(email, password.toCharArray()).isEmpty()
        );
    }

    /** Verifies a required password change is exposed in the login result. */
    @Test
    void requiredPasswordChangeIsReturned() throws SQLException {
        credentialsRepo.account = Optional.of(
                account(Credentials.Status.Active, true)
        );

        var result = service.login(
                email, password.toCharArray()
        );

        assertTrue(result.isPresent());
        assertTrue(result.get().mustChangePassword());
    }

    /** Verifies remembered login is refused while a password change is required. */
    @Test
    void rememberedLoginRejectsPasswordChangeRequirement()
            throws SQLException {

        credentialsRepo.account = Optional.of(
                account(Credentials.Status.Active, true)
        );

        assertTrue(service.restoreLogin(1).isEmpty());
    }

    /** Verifies remembered login restores an active account. */
    @Test
    void rememberedLoginRestoresActiveAccount()
            throws SQLException {

        credentialsRepo.account = Optional.of(
                account(Credentials.Status.Active, false)
        );

        var result = service.restoreLogin(1);

        assertTrue(result.isPresent());
        assertEquals(Credentials.Role.Admin, result.get().role());
    }

    /** Supplies a configurable credential for authentication tests. */
    static class FakeCredentialsRepository
            extends CredentialsRepository {

        Optional<Credentials> account = Optional.empty();

        /** Returns the configured credential irrespective of the lookup email.
         * @param email email used for the lookup
         * @return the configured optional account
         */
        @Override
        public Optional<Credentials> findByEmail(String email) {
            return account;
        }

        /** Returns the configured credential irrespective of the lookup ID.
         * @param credentialsID ID used for the lookup
         * @return the configured optional account
         */
        @Override
        public Optional<Credentials> findById(int credentialsID) {
            return account;
        }
    }

    /** Supplies a configurable user for authentication tests. */
    static class FakeUserRepository extends UserRepository {

        Optional<User> user = Optional.empty();

        /** Returns the configured user for any credentials and role.
         * @param credentialsID credential ID used for the lookup
         * @param role role used for the lookup
         * @return the configured optional user
         */
        @Override
        public Optional<User> findByCredentialsId(
                int credentialsID,
                Credentials.Role role) {
            return user;
        }
    }
}
