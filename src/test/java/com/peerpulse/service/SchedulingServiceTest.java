package com.peerpulse.service;

import static org.junit.jupiter.api.Assertions.*;

import com.peerpulse.db.Database;
import com.peerpulse.db.FeedbackDAO;
import com.peerpulse.db.SchedulingDAO;
import com.peerpulse.model.Role;
import com.peerpulse.model.SessionSlot;
import com.peerpulse.model.Status;
import com.peerpulse.model.User;
import com.peerpulse.support.TestDb;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SchedulingServiceTest extends TestDb {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 28, 12, 0);

    private final SchedulingService scheduling =
            new SchedulingService(new SchedulingDAO(), clockAt(NOW));

    @Test
    void mentorPublishesEditsAndRemovesWithoutOverlap() {
        User mentor = user("ada@yorku.ca", "Ada Mentor", Role.MENTOR, "Java");
        LocalDateTime day = NOW.plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);

        int first = scheduling.createSession(mentor, day, day.plusHours(1));
        int adjacent = scheduling.createSession(mentor, day.plusHours(1), day.plusHours(2));
        assertEquals(2, scheduling.mentorSessions(mentor).size());

        IllegalArgumentException overlap = assertThrows(IllegalArgumentException.class,
                () -> scheduling.createSession(mentor, day.plusMinutes(30), day.plusMinutes(90)));
        assertTrue(overlap.getMessage().contains("already have a session"));

        scheduling.editSession(mentor, adjacent, day.plusHours(2), day.plusHours(3));
        SessionSlot moved = scheduling.mentorSessions(mentor).stream()
                .filter(slot -> slot.id() == adjacent).findFirst().orElseThrow();
        assertEquals(day.plusHours(2), moved.startTime());
        assertEquals(day.plusHours(3), moved.endTime());

        assertThrows(IllegalArgumentException.class,
                () -> scheduling.editSession(mentor, adjacent, day.plusMinutes(30), day.plusMinutes(90)));
        assertEquals(day.plusHours(2), scheduling.mentorSessions(mentor).stream()
                .filter(slot -> slot.id() == adjacent).findFirst().orElseThrow().startTime());

        scheduling.removeSession(mentor, first);
        assertTrue(scheduling.mentorSessions(mentor).stream().noneMatch(slot -> slot.id() == first));
        int republished = scheduling.createSession(mentor, day, day.plusHours(1));
        assertNotEquals(first, republished);
    }

    @Test
    void menteeBooksCancelsAndRebooksWithoutDoubleBooking() {
        User mentor = user("ada@yorku.ca", "Ada Mentor", Role.MENTOR, "Java");
        User other = user("grace@yorku.ca", "Grace Mentor", Role.MENTOR, "Python");
        User mentee = user("ann@yorku.ca", "Ann Mentee", Role.MENTEE, "Java");
        User otherMentee = user("bob@yorku.ca", "Bob Mentee", Role.MENTEE, "Java");
        LocalDateTime day = NOW.plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);

        int morning = scheduling.createSession(mentor, day, day.plusHours(1));
        int later = scheduling.createSession(mentor, day.plusHours(2), day.plusHours(3));
        int sameTime = scheduling.createSession(other, day, day.plusHours(1));

        assertEquals(3, scheduling.availableSessions(mentee).size());
        int bookingId = scheduling.book(mentee, morning);
        assertEquals(1, scheduling.myBookings(mentee).size());
        assertTrue(scheduling.availableSessions(mentee).stream().noneMatch(slot -> slot.id() == morning));

        assertThrows(IllegalArgumentException.class, () -> scheduling.book(otherMentee, morning));
        assertThrows(IllegalArgumentException.class, () -> scheduling.book(mentee, sameTime));

        int second = scheduling.book(mentee, later);
        scheduling.cancel(mentee, bookingId);
        assertEquals(1, scheduling.myBookings(mentee).size());
        assertTrue(scheduling.availableSessions(mentee).stream().anyMatch(slot -> slot.id() == morning));

        int rebooked = scheduling.book(mentee, morning);
        assertNotEquals(bookingId, rebooked);
        assertEquals(2, scheduling.myBookings(mentee).size());
        assertNotEquals(0, second);
    }

    @Test
    void bookedSessionCompletesOnlyAfterItEnds() {
        User mentor = user("ada@yorku.ca", "Ada Mentor", Role.MENTOR, "Java");
        User mentee = user("ann@yorku.ca", "Ann Mentee", Role.MENTEE, "Java");
        LocalDateTime start = NOW.plusHours(2);
        int sessionId = scheduling.createSession(mentor, start, start.plusHours(1));
        scheduling.book(mentee, sessionId);

        assertThrows(IllegalArgumentException.class, () -> scheduling.completeSession(mentor, sessionId));

        SchedulingService after = new SchedulingService(new SchedulingDAO(), clockAt(start.plusHours(1)));
        after.completeSession(mentor, sessionId);
        assertEquals("COMPLETED", scheduling.mentorSessions(mentor).get(0).status());
        assertEquals(1, new FeedbackDAO().findAwaitingFeedback(mentor.id()).size());
        assertThrows(IllegalArgumentException.class, () -> scheduling.editSession(mentor, sessionId,
                start.plusDays(1), start.plusDays(1).plusHours(1)));
    }

    @Test
    void rejectsPastSlotsAndInactiveCallers() {
        User mentor = user("ada@yorku.ca", "Ada Mentor", Role.MENTOR, "Java");
        assertThrows(IllegalArgumentException.class,
                () -> scheduling.createSession(mentor, NOW.minusHours(1), NOW.plusHours(1)));
        User pending = new User(mentor.id(), mentor.email(), "x", mentor.fullName(), Role.MENTOR, Status.PENDING);
        assertThrows(SecurityException.class,
                () -> scheduling.createSession(pending, NOW.plusHours(1), NOW.plusHours(2)));
    }

    @Test
    void touchingEndpointsAreNotConflicts() {
        LocalDateTime ten = LocalDateTime.of(2026, 11, 29, 10, 0);
        LocalDateTime eleven = ten.plusHours(1);
        LocalDateTime noon = ten.plusHours(2);
        assertFalse(SchedulingRules.overlaps(ten, eleven, eleven, noon));
        assertTrue(SchedulingRules.overlaps(ten, eleven, ten.plusMinutes(30), noon));
    }

    @Test
    void legacyOpenSessionsBecomeBookableSlots(@TempDir java.nio.file.Path dir) throws Exception {
        String url = "jdbc:sqlite:" + dir.resolve("legacy.db").toAbsolutePath();
        Database.setUrl(url);
        try (Connection c = DriverManager.getConnection(url); Statement s = c.createStatement()) {
            s.execute("""
                    CREATE TABLE users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        email TEXT NOT NULL UNIQUE,
                        password_hash TEXT NOT NULL,
                        full_name TEXT NOT NULL,
                        role TEXT NOT NULL,
                        status TEXT NOT NULL
                    )
                    """);
            s.execute("""
                    INSERT INTO users(email, password_hash, full_name, role, status)
                    VALUES ('ada@yorku.ca', 'x', 'Ada Mentor', 'MENTOR', 'ACTIVE'),
                           ('ann@yorku.ca', 'x', 'Ann Mentee', 'MENTEE', 'ACTIVE')
                    """);
            s.execute("""
                    CREATE TABLE sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        mentor_id INTEGER NOT NULL,
                        course_id INTEGER,
                        start_time TEXT NOT NULL,
                        duration_min INTEGER NOT NULL DEFAULT 60,
                        location TEXT,
                        status TEXT NOT NULL DEFAULT 'OPEN'
                    )
                    """);
            s.execute("""
                    INSERT INTO sessions(mentor_id, start_time, duration_min, status)
                    VALUES (1, '2026-12-01T10:00:00', 90, 'OPEN')
                    """);
        }

        Database.init();
        User mentor = new User(1, "ada@yorku.ca", "x", "Ada Mentor", Role.MENTOR, Status.ACTIVE);
        User mentee = new User(2, "ann@yorku.ca", "x", "Ann Mentee", Role.MENTEE, Status.ACTIVE);
        SchedulingService restored = new SchedulingService(new SchedulingDAO(), clockAt(NOW));

        List<SessionSlot> slots = restored.mentorSessions(mentor);
        assertEquals(1, slots.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0), slots.get(0).startTime());
        assertEquals(LocalDateTime.of(2026, 12, 1, 11, 30), slots.get(0).endTime());
        assertEquals("AVAILABLE", slots.get(0).status());

        int bookingId = restored.book(mentee, slots.get(0).id());
        assertEquals(1, restored.myBookings(mentee).size());
        restored.cancel(mentee, bookingId);
        assertDoesNotThrow(() -> restored.book(mentee, slots.get(0).id()));

        int created = restored.createSession(mentor,
                LocalDateTime.of(2026, 12, 1, 12, 0),
                LocalDateTime.of(2026, 12, 1, 13, 0));
        assertTrue(created > slots.get(0).id());
    }

    private static Clock clockAt(LocalDateTime time) {
        return Clock.fixed(time.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    }
}
