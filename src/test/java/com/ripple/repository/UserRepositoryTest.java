package com.ripple.repository;

import com.ripple.TestDatabase;
import com.ripple.model.User;
import com.ripple.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests saving, finding and changing users. */
class UserRepositoryTest {

    @TempDir
    Path tempDir;

    private Database database;
    private UserRepository users;

    @BeforeEach
    void setUp() {
        database = TestDatabase.create(tempDir);
        users = new UserRepository(database);
    }

    @Test
    void aUserIsSavedAndLoadedBack() {
        User saved = users.insert(new User(0, "sara", UserRole.STAFF, true), "hash1");

        assertTrue(saved.id() > 0);
        assertEquals(Optional.of(saved), users.findById(saved.id()));
        assertEquals(Optional.of("hash1"), users.findPasswordHash(saved.id()));
    }

    @Test
    void usernamesAreFoundIgnoringCase() {
        User saved = users.insert(new User(0, "sara", UserRole.STAFF, true), "hash1");

        assertEquals(Optional.of(saved), users.findByUsername("SARA"));
        assertTrue(users.findByUsername("nobody").isEmpty());
    }

    @Test
    void usersAreListedByNameIgnoringCase() {
        users.insert(new User(0, "mona", UserRole.STAFF, true), "h");
        users.insert(new User(0, "Zeina", UserRole.STAFF, true), "h");
        users.insert(new User(0, "Ali", UserRole.ADMIN, true), "h");

        assertEquals(List.of("Ali", "mona", "Zeina"), users.findAll().stream().map(User::username).toList());
    }

    @Test
    void roleActiveAndPasswordCanChange() {
        User saved = users.insert(new User(0, "sara", UserRole.STAFF, true), "hash1");
        User changed = new User(saved.id(), "sara", UserRole.ADMIN, false);

        users.update(changed);
        users.updatePasswordHash(saved.id(), "hash2");

        // a new repository on the same file, like after a restart
        UserRepository afterRestart = new UserRepository(database);
        assertEquals(Optional.of(changed), afterRestart.findById(saved.id()));
        assertEquals(Optional.of("hash2"), afterRestart.findPasswordHash(saved.id()));
    }

    @Test
    void onlyActiveAdminsAreCounted() {
        assertEquals(0, users.count());

        users.insert(new User(0, "active.admin", UserRole.ADMIN, true), "h");
        users.insert(new User(0, "old.admin", UserRole.ADMIN, false), "h");
        users.insert(new User(0, "sara", UserRole.STAFF, true), "h");

        assertEquals(1, users.countActiveAdmins());
        assertEquals(3, users.count());
    }

    @Test
    void aUserThatDoesntExistIsEmpty() {
        assertTrue(users.findById(999).isEmpty());
        assertTrue(users.findPasswordHash(999).isEmpty());
    }
}
