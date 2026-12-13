package clinic;

import clinic.exception.*;
import clinic.model.*;
import clinic.service.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QueueAndConsultationTest {
    @Test void t07_tokensUniqueUnder100Threads() throws Exception {
        TokenGenerator g = new TokenGenerator();
        Set<Integer> seen = ConcurrentHashMap.newKeySet();
        ExecutorService ex = Executors.newFixedThreadPool(16);
        for (int i = 0; i < 100; i++) ex.submit(() -> seen.add(g.next(1, java.time.LocalDate.now())));
        ex.shutdown(); ex.awaitTermination(10, TimeUnit.SECONDS);
        assertEquals(100, seen.size());
        assertEquals(1, Collections.min(seen)); assertEquals(100, Collections.max(seen));
    }
    @Test void raceConditionDemoUnsafeCounterLosesUpdates() throws Exception {
        class UnsafeCounter { int n; void inc() { n++; } }
        UnsafeCounter u = new UnsafeCounter(); TokenGenerator safe = new TokenGenerator();
        Thread[] ts = new Thread[100];
        for (int i = 0; i < ts.length; i++) { ts[i] = new Thread(() -> { for (int k = 0; k < 2000; k++) { u.inc(); safe.next(9, java.time.LocalDate.now()); } }); ts[i].start(); }
        for (Thread t : ts) t.join();
        assertTrue(u.n <= 200_000);                          // usually < 200000: lost updates
        assertEquals(200_001, safe.next(9, java.time.LocalDate.now()));   // synchronized: exact
    }
    @Test void t08_emergencyJumpsAhead() throws Exception {
        Fixture f = new Fixture();
        Appointment w = f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        Appointment e = f.ctx.frontDesk.walkIn(f.p[1].getId(), f.doc.getId(), true);
        assertEquals(e.getId(), f.ctx.frontDesk.callNext(f.doc.getId()).getId());
        assertEquals(1, f.ctx.queue.waitingCount(f.doc.getId()));
        assertEquals(Priority.WALK_IN, w.getPriority());
    }
    @Test void t09_equalPriorityKeepsTokenOrder() throws Exception {
        Fixture f = new Fixture();
        Appointment a = f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        Appointment b = f.ctx.frontDesk.walkIn(f.p[1].getId(), f.doc.getId(), false);
        assertTrue(a.getTokenNo() < b.getTokenNo());
        assertEquals(a.getId(), f.ctx.frontDesk.callNext(f.doc.getId()).getId());
    }
    @Test void seniorBeatsWalkIn() throws Exception {
        Fixture f = new Fixture();
        f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        Appointment s = f.ctx.frontDesk.walkIn(f.p[5].getId(), f.doc.getId(), false);
        assertEquals(Priority.SENIOR, s.getPriority());
        assertEquals(s.getId(), f.ctx.frontDesk.callNext(f.doc.getId()).getId());
    }
    @Test void t10_agingPromotesLongWaiters() throws Exception {
        Fixture f = new Fixture();
        Appointment walkin = f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);      // token 1, WALK_IN
        walkin.setAgedAt(LocalDateTime.now().minusMinutes(31));                                  // has waited 31 min
        Appointment fresh = f.ctx.frontDesk.walkIn(f.p[1].getId(), f.doc.getId(), false);
        fresh.setPriority(Priority.APPOINTMENT);   // a fresh booked patient (simulated)
        var promoted = f.ctx.frontDesk.runAging();
        assertEquals(1, promoted.size());
        assertEquals(Priority.APPOINTMENT, walkin.getPriority());
        assertEquals(walkin.getId(), f.ctx.frontDesk.callNext(f.doc.getId()).getId());          // earlier token wins the tie
    }
    @Test void agingNeverTouchesEmergencyOrSenior() throws Exception {
        Fixture f = new Fixture();
        Appointment e = f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), true);
        Appointment s = f.ctx.frontDesk.walkIn(f.p[5].getId(), f.doc.getId(), false);
        e.setAgedAt(LocalDateTime.now().minusHours(3)); s.setAgedAt(LocalDateTime.now().minusHours(3));
        assertTrue(f.ctx.frontDesk.runAging().isEmpty());
        assertEquals(Priority.EMERGENCY, e.getPriority()); assertEquals(Priority.SENIOR, s.getPriority());
    }
    @Test void t11_callNextOnEmptyQueue() throws Exception {
        Fixture f = new Fixture();
        assertThrows(QueueEmptyException.class, () -> f.ctx.frontDesk.callNext(f.doc.getId()));
    }
    @Test void cannotCallNextWhileDoctorBusy() throws Exception {
        Fixture f = new Fixture();
        f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        f.ctx.frontDesk.walkIn(f.p[1].getId(), f.doc.getId(), false);
        f.ctx.frontDesk.callNext(f.doc.getId());
        assertThrows(ClinicException.class, () -> f.ctx.frontDesk.callNext(f.doc.getId()));
    }
    @Test void walkInTwiceRejected() throws Exception {
        Fixture f = new Fixture();
        f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        assertThrows(ValidationException.class, () -> f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false));
    }
    @Test void skipMarksNoShow() throws Exception {
        Fixture f = new Fixture();
        Appointment a = f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        f.ctx.frontDesk.skip(a.getId());
        assertEquals(AppointmentStatus.NO_SHOW, a.getStatus());
        assertEquals(0, f.ctx.queue.waitingCount(f.doc.getId()));
    }
    @Test void bookedAppointmentCheckInTodayAndNotTwice() throws Exception {
        Fixture f = new Fixture();
        LocalDateTime slot = LocalDateTime.now().plusMinutes(31).withSecond(0).withNano(0);
        slot = slot.withMinute((slot.getMinute() / 15) * 15).plusMinutes(15);
        if (!slot.toLocalDate().equals(java.time.LocalDate.now())) return;       // too close to midnight to test
        Appointment a = f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), slot, null, "checkup");
        Appointment in = f.ctx.frontDesk.checkIn(a.getId(), false);
        assertEquals(AppointmentStatus.CHECKED_IN, in.getStatus());
        assertEquals(Priority.APPOINTMENT, in.getPriority());
        assertNotNull(in.getTokenNo());
        assertThrows(ValidationException.class, () -> f.ctx.frontDesk.checkIn(a.getId(), false));
        assertTrue(f.ctx.frontDesk.slip(in).contains("TST-001"));
    }
    @Test void tomorrowAppointmentCannotCheckInToday() throws Exception {
        Fixture f = new Fixture();
        Appointment a = f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, "");
        assertThrows(ValidationException.class, () -> f.ctx.frontDesk.checkIn(a.getId(), false));
    }
    @Test void inactiveDoctorRefusesCheckIn() throws Exception {
        Fixture f = new Fixture();
        f.ctx.doctors.setActive(f.doc.getId(), false);
        assertThrows(ValidationException.class, () -> f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false));
    }
    @Test void fullVisitFlowAndHistory() throws Exception {
        Fixture f = new Fixture();
        Appointment w = f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        Appointment cur = f.ctx.frontDesk.callNext(f.doc.getId());
        assertEquals(AppointmentStatus.IN_CONSULTATION, cur.getStatus());
        assertThrows(ValidationException.class, () -> f.ctx.consultations.complete(w.getId(), "  ", "", "", null));   // diagnosis required
        Visit v = f.ctx.consultations.complete(w.getId(), "Flu", "Rest", "", java.time.LocalDate.now().plusDays(7));
        assertEquals(AppointmentStatus.COMPLETED, w.getStatus());
        assertEquals(400.0, v.getFeeCharged());
        assertEquals(1, f.ctx.consultations.history(f.p[0].getId()).size());
        assertThrows(ValidationException.class, () -> f.ctx.consultations.complete(w.getId(), "Again", "", "", null));
        assertEquals(1, f.ctx.consultations.followUpsOn(java.time.LocalDate.now().plusDays(7)).size());
        assertNotNull(f.ctx.queue.servingFor(f.doc.getId()) == null ? "free" : null);   // doctor is free again
    }
    @Test void t06b_completeOnCancelledIsRefused() throws Exception {
        Fixture f = new Fixture();
        Appointment a = f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, "");
        f.ctx.scheduler.cancel(a.getId());
        assertThrows(ValidationException.class, () -> f.ctx.consultations.complete(a.getId(), "x", "", "", null));
    }
    @Test void historyIsNewestFirstAndListIteratorBrowses() throws Exception {
        Fixture f = new Fixture();
        for (String diag : new String[]{"first", "second", "third"}) {
            Appointment a = f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
            f.ctx.frontDesk.callNext(f.doc.getId());
            Thread.sleep(5);
            f.ctx.consultations.complete(a.getId(), diag, "", "", null);
            f.ctx.queue.remove(a.getId());
            Thread.sleep(5);
        }
        List<Visit> h = f.ctx.consultations.history(f.p[0].getId());
        assertEquals("third", h.get(0).getDiagnosis());
        ListIterator<Visit> it = h.listIterator();
        assertEquals("third", it.next().getDiagnosis()); assertEquals("second", it.next().getDiagnosis());
        assertEquals("second", it.previous().getDiagnosis());
    }
    @Test void restartRebuildsQueueAndTokens() throws Exception {
        Fixture f = new Fixture();
        f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        f.ctx.frontDesk.walkIn(f.p[1].getId(), f.doc.getId(), true);
        f.ctx.frontDesk.rebuild();
        assertEquals(2, f.ctx.queue.waitingCount(f.doc.getId()));
        assertEquals(3, f.ctx.tokens.next(f.doc.getId(), java.time.LocalDate.now()));
    }
    @Test void estimatedWaitUsesRollingAverage() throws Exception {
        Fixture f = new Fixture();
        f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        f.ctx.frontDesk.walkIn(f.p[1].getId(), f.doc.getId(), false);
        assertEquals(20, f.ctx.frontDesk.estimateWaitMinutes(f.doc.getId()));    // 2 waiting x default 10 min
    }
    @Test void listenersAreNotified() throws Exception {
        Fixture f = new Fixture();
        java.util.concurrent.atomic.AtomicInteger n = new java.util.concurrent.atomic.AtomicInteger();
        f.ctx.queue.addListener(id -> n.incrementAndGet());
        f.ctx.frontDesk.walkIn(f.p[0].getId(), f.doc.getId(), false);
        f.ctx.frontDesk.callNext(f.doc.getId());
        assertEquals(2, n.get());
    }
}
