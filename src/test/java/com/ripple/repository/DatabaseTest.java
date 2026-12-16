package com.ripple.repository;

import com.ripple.TestDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseTest {

    @TempDir
    Path tempDir;

    @Test
    void initializeCreatesAllFourteenTables() throws SQLException {
        Database db = TestDatabase.create(tempDir);

        assertEquals(14, count(db,
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' "
                        + "AND name NOT LIKE 'sqlite_%'"));
    }

    @Test
    void initializeSeedsLookupsOnlyOnce() throws SQLException {
        Database db = TestDatabase.create(tempDir);
        db.initialize(); // second app start
        assertEquals(4, count(db, "SELECT COUNT(*) FROM donation_types"));
        assertEquals(3, count(db, "SELECT COUNT(*) FROM event_categories"));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM donation_types WHERE name = 'Food Supplies' "
                + "AND tax_deductible = 0"));
    }

    @Test
    void initializeAddsTheSocialHandleColumnToAnOlderDatabase() throws SQLException {
        Database db = new Database(tempDir.resolve("old.db").toString());
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            // old donors table without social handle
            s.execute("CREATE TABLE donors (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, "
                    + "email TEXT, phone TEXT, preferred_channel TEXT NOT NULL)");
            s.execute("INSERT INTO donors (name, email, preferred_channel) VALUES ('Mona', 'm@x.com', 'EMAIL')");
        }

        db.initialize();
        db.initialize(); // shouldn't add the column again

        assertEquals(1, count(db, "SELECT COUNT(*) FROM pragma_table_info('donors') WHERE name = 'social_handle'"));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM donors WHERE name = 'Mona'")); // old rows are kept
    }

    @Test
    void initializeAddsTheDonationExtrasColumnsToAnOlderDatabase() throws SQLException {
        Database db = new Database(tempDir.resolve("old-donations.db").toString());
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            // old donations table without the extras
            s.execute("CREATE TABLE donations (id INTEGER PRIMARY KEY AUTOINCREMENT, donor_id INTEGER NOT NULL, "
                    + "donation_type_id INTEGER NOT NULL, method TEXT NOT NULL, amount REAL, transaction_ref TEXT, "
                    + "item_description TEXT, quantity INTEGER, estimated_value REAL, created_at TEXT NOT NULL)");
        }

        db.initialize();
        db.initialize(); // shouldn't add them again

        assertEquals(3, count(db, "SELECT COUNT(*) FROM pragma_table_info('donations') "
                + "WHERE name IN ('urgent', 'gift_honoree', 'anonymous')"));
    }

    @Test
    void foreignKeysAreSwitchedOn() throws SQLException {
        Database db = TestDatabase.create(tempDir);
        assertEquals(1, count(db, "PRAGMA foreign_keys"));
        // donation with a missing donor should fail
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            assertThrows(SQLException.class, () -> s.executeUpdate(
                    "INSERT INTO donations (donor_id, donation_type_id, method, created_at) "
                            + "VALUES (999, 1, 'CASH', '2026-01-01T10:00')"));
        }
    }

    @Test
    void lookupNamesAreUniqueIgnoringCase() throws SQLException {
        Database db = TestDatabase.create(tempDir);
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            assertThrows(SQLException.class, () -> s.executeUpdate(
                    "INSERT INTO donation_types (name) VALUES ('ZAKAT')"));
        }
    }

    private static int count(Database db, String sql) throws SQLException {
        try (Connection c = db.getConnection(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            return r.getInt(1);
        }
    }


@Test
void initializeCreatesTheThreeNewTables() throws SQLException {
    Database db = TestDatabase.create(tempDir);

    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='users'"));

    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='distributions'"));

    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='volunteer_hours'"));
}

@Test
void usernamesAreUniqueIgnoringCase() throws SQLException {
    Database db = TestDatabase.create(tempDir);

    try (Connection c = db.getConnection();
         Statement s = c.createStatement()) {

        s.executeUpdate("""
                INSERT INTO users (username, password_hash, role)
                VALUES ('admin', 'hash1', 'ADMIN')
                """);

        assertThrows(SQLException.class, () ->
                s.executeUpdate("""
                        INSERT INTO users (username, password_hash, role)
                        VALUES ('ADMIN', 'hash2', 'STAFF')
                        """));
    }
}



@Test
void deletingVolunteerDeletesTheirHours() throws SQLException {
    Database db = TestDatabase.create(tempDir);

    try (Connection c = db.getConnection();
         Statement s = c.createStatement()) {

        s.executeUpdate("""
                INSERT INTO volunteers (name)
                VALUES ('Mona')
                """);

        s.executeUpdate("""
                INSERT INTO volunteer_hours
                (volunteer_id, work_date, hours)
                VALUES (1, '2026-12-01', 5)
                """);

        s.executeUpdate("DELETE FROM volunteers WHERE id = 1");

        assertEquals(0, count(db,
                "SELECT COUNT(*) FROM volunteer_hours"));
    }
}

@Test
void deletingEventKeepsVolunteerHours() throws SQLException {
    Database db = TestDatabase.create(tempDir);

    try (Connection c = db.getConnection();
         Statement s = c.createStatement()) {

        s.executeUpdate("""
                INSERT INTO volunteers (name)
                VALUES ('Mona')
                """);

        
        s.executeUpdate("""
                INSERT INTO events
                (name, category_id, event_date)
                VALUES ('Workshop Event', 1, '2026-12-10')
                """);

        s.executeUpdate("""
                INSERT INTO volunteer_hours
                (volunteer_id, event_id, work_date, hours)
                VALUES (1, 1, '2026-12-01', 5)
                """);

        s.executeUpdate("DELETE FROM events WHERE id = 1");

        assertEquals(1, count(db,
                "SELECT COUNT(*) FROM volunteer_hours"));

        assertEquals(1, count(db,
                "SELECT COUNT(*) FROM volunteer_hours WHERE event_id IS NULL"));
    }
}

@Test
void deletingBeneficiaryWithDistributionsIsPrevented() throws SQLException {
    Database db = TestDatabase.create(tempDir);

    try (Connection c = db.getConnection();
         Statement s = c.createStatement()) {

        s.executeUpdate("""
                INSERT INTO beneficiaries (name)
                VALUES ('Ahmed')
                """);

        s.executeUpdate("""
                INSERT INTO distributions
                (beneficiary_id, item, quantity, estimated_value, distributed_on)
                VALUES (1, 'Food Package', 1, 500, '2026-12-01')
                """);

        assertThrows(SQLException.class, () ->
                s.executeUpdate("DELETE FROM beneficiaries WHERE id = 1"));
    }
}


@Test
void initializeMigratesOldEventsAndAttendeesWithoutLosingData()
        throws SQLException {

    Database db = new Database(tempDir.resolve("phase1.db").toString());

    // Create the old Phase 1 database structure.
    try (Connection c = db.getConnection();
         Statement s = c.createStatement()) {

        s.execute("""
                CREATE TABLE event_categories (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL UNIQUE COLLATE NOCASE,
                    description TEXT NOT NULL DEFAULT ''
                )
                """);

        s.execute("""
                INSERT INTO event_categories (name)
                VALUES ('Workshop')
                """);

        s.execute("""
                CREATE TABLE events (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    category_id INTEGER NOT NULL REFERENCES event_categories(id),
                    event_date TEXT NOT NULL,
                    location TEXT,
                    description TEXT
                )
                """);

        s.execute("""
                CREATE TABLE attendees (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    event_id INTEGER NOT NULL REFERENCES events(id),
                    name TEXT NOT NULL,
                    email TEXT,
                    phone TEXT
                )
                """);

        s.execute("""
                INSERT INTO events
                (name, category_id, event_date, location)
                VALUES ('Old Event', 1, '2026-12-20', 'Cairo')
                """);

        s.execute("""
                INSERT INTO attendees (event_id, name)
                VALUES (1, 'Mona')
                """);
    }

    // Run the migration.
    db.initialize();

    // Run it again to verify it is safe.
    db.initialize();

    // Verify that the columns exist.
    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM pragma_table_info('events') "
                    + "WHERE name = 'status'"));

    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM pragma_table_info('attendees') "
                    + "WHERE name = 'ticket_number'"));

    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM pragma_table_info('attendees') "
                    + "WHERE name = 'attended'"));

    // Verify that old data is preserved.
    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM events WHERE name = 'Old Event'"));

    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM attendees WHERE name = 'Mona'"));

    // Verify the default values.
    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM events WHERE status = 'OPEN'"));

    assertEquals(1, count(db,
            "SELECT COUNT(*) FROM attendees WHERE attended = 0"));
}

}
