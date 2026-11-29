package com.peerpulse.db;

import java.nio.charset.StandardCharsets;
import java.sql.*;

public final class Database {
    private static String url = "jdbc:sqlite:peerpulse.db";

    private Database() {}

    public static void setUrl(String newUrl)  { url = newUrl; }

    public static Connection get() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
        }
        return c;
    }

    // Creates all the tables from schema.sql if they don't already exist
    public static void init() {
        try (Connection c = get(); Statement s = c.createStatement()) {

            String sql = new String(
                    Database.class.getResourceAsStream("/schema.sql").readAllBytes(),
                    StandardCharsets.UTF_8);

            for (String stmt : sql.split(";")) {
                if (!stmt.isBlank()) s.execute(stmt);
            }
            migrateLegacySessions(c);
        } catch (Exception e) {
            throw new RuntimeException("Database initialisation failed", e);
        }
    }

    /**
     * Earlier builds stored a duration and an OPEN status. Scheduling reads and writes
     * an end time and AVAILABLE / BOOKED / COMPLETED / CANCELLED.
     */
    private static void migrateLegacySessions(Connection c) throws SQLException {
        if (!columnExists(c, "sessions", "duration_min") || columnExists(c, "sessions", "end_time")) {
            return;
        }
        try (Statement pragma = c.createStatement()) {
            pragma.execute("PRAGMA foreign_keys = OFF");
        }
        c.setAutoCommit(false);
        try (Statement s = c.createStatement()) {
            s.execute("""
                    CREATE TABLE sessions_migrated (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        mentor_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        course_id INTEGER REFERENCES courses(id),
                        start_time TEXT NOT NULL,
                        end_time TEXT NOT NULL,
                        location TEXT,
                        status TEXT NOT NULL DEFAULT 'AVAILABLE'
                            CHECK (status IN ('AVAILABLE', 'BOOKED', 'COMPLETED', 'CANCELLED'))
                    )
                    """);
            s.execute("""
                    INSERT INTO sessions_migrated
                        (id, mentor_id, course_id, start_time, end_time, location, status)
                    SELECT id, mentor_id, course_id, start_time,
                           strftime('%Y-%m-%dT%H:%M:%S', start_time, '+' || duration_min || ' minutes'),
                           location,
                           CASE status
                               WHEN 'OPEN' THEN 'AVAILABLE'
                               WHEN 'AVAILABLE' THEN 'AVAILABLE'
                               WHEN 'BOOKED' THEN 'BOOKED'
                               WHEN 'COMPLETED' THEN 'COMPLETED'
                               WHEN 'CANCELLED' THEN 'CANCELLED'
                               ELSE 'AVAILABLE'
                           END
                    FROM sessions
                    """);
            s.execute("DROP TABLE sessions");
            s.execute("ALTER TABLE sessions_migrated RENAME TO sessions");
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
            try (Statement pragma = c.createStatement()) {
                pragma.execute("PRAGMA foreign_keys = ON");
            }
        }
    }

    private static boolean columnExists(Connection c, String table, String column) throws SQLException {
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
            return false;
        }
    }
}