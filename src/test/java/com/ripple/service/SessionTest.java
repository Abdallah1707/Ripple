package com.ripple.service;

import com.ripple.model.User;
import com.ripple.model.UserRole;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests who is logged in and what the session says about their role. */
class SessionTest {

    private static final User ADMIN = new User(1, "admin", UserRole.ADMIN, true);
    private static final User STAFF = new User(2, "sara", UserRole.STAFF, true);

    private final Session session = new Session();

    @Test
    void nobodyIsLoggedInAtFirst() {
        assertFalse(session.isLoggedIn());
        assertFalse(session.isAdmin());
        assertEquals(Optional.empty(), session.currentUser());
    }

    @Test
    void staffAreLoggedInButNotAdmin() {
        session.logIn(STAFF);

        assertTrue(session.isLoggedIn());
        assertFalse(session.isAdmin());
        assertEquals(Optional.of(STAFF), session.currentUser());
    }

    @Test
    void loggingOutEndsTheAdminRights() {
        session.logIn(ADMIN);
        assertTrue(session.isAdmin());

        session.logOut();

        assertFalse(session.isLoggedIn());
        assertFalse(session.isAdmin());
    }

    @Test
    void anAdminMadeStaffLosesTheirRightsAtOnce() {
        session.logIn(ADMIN);

        session.userChanged(new User(1, "admin", UserRole.STAFF, true));

        assertTrue(session.isLoggedIn());
        assertFalse(session.isAdmin());
    }

    @Test
    void aDeactivatedUserIsLoggedOut() {
        session.logIn(ADMIN);

        session.userChanged(new User(1, "admin", UserRole.ADMIN, false));

        assertFalse(session.isLoggedIn());
    }

    @Test
    void changingSomeoneElseChangesNothing() {
        session.userChanged(STAFF); // nobody logged in yet
        assertFalse(session.isLoggedIn());

        session.logIn(ADMIN);
        session.userChanged(new User(2, "sara", UserRole.STAFF, false));

        assertEquals(Optional.of(ADMIN), session.currentUser());
    }
}
