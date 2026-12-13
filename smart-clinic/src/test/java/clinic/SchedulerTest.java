package clinic;

import clinic.exception.*;
import clinic.model.*;
import java.time.LocalDateTime;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SchedulerTest {
    @Test void t03_pastSlotRejected() throws Exception {
        Fixture f = new Fixture();
        assertThrows(ValidationException.class, () -> f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), LocalDateTime.now().minusHours(2), null, ""));
    }
    @Test void outsideShiftAndOffBoundaryRejected() throws Exception {
        Fixture f = new Fixture();
        assertThrows(ValidationException.class, () -> f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 7), null, ""));
    }
    @Test void t04_twoThreadsSameSlotExactlyOneWins() throws Exception {
        Fixture f = new Fixture();
        LocalDateTime slot = Fixture.tomorrow(10, 0);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger(), conflict = new AtomicInteger();
        ExecutorService ex = Executors.newFixedThreadPool(4);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            ex.submit(() -> {
                try { go.await(); f.ctx.scheduler.book(f.p[idx].getId(), f.doc.getId(), slot, null, ""); ok.incrementAndGet(); }
                catch (SlotUnavailableException e) { conflict.incrementAndGet(); }
                catch (Exception e) { e.printStackTrace(); }
            });
        }
        go.countDown(); ex.shutdown(); ex.awaitTermination(10, TimeUnit.SECONDS);
        assertEquals(1, ok.get()); assertEquals(3, conflict.get());
    }
    @Test void conflictSuggestsAlternatives() throws Exception {
        Fixture f = new Fixture();
        f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, "");
        SlotUnavailableException e = assertThrows(SlotUnavailableException.class,
            () -> f.ctx.scheduler.book(f.p[1].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, ""));
        assertEquals(Fixture.tomorrow(10, 15), e.getAlternatives().get(0));
    }
    @Test void t05_rescheduleToTakenSlotKeepsOriginal() throws Exception {
        Fixture f = new Fixture();
        Appointment a = f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, "");
        f.ctx.scheduler.book(f.p[1].getId(), f.doc.getId(), Fixture.tomorrow(11, 0), null, "");
        assertThrows(SlotUnavailableException.class, () -> f.ctx.scheduler.reschedule(a.getId(), Fixture.tomorrow(11, 0)));
        assertEquals(Fixture.tomorrow(10, 0), a.getSlotStart());
        assertFalse(f.ctx.scheduler.gridFor(Fixture.tomorrow(10, 0).toLocalDate()).isFree(f.doc.getId(), Fixture.tomorrow(10, 0)));
    }
    @Test void rescheduleFreesOldSlot() throws Exception {
        Fixture f = new Fixture();
        Appointment a = f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, "");
        f.ctx.scheduler.reschedule(a.getId(), Fixture.tomorrow(12, 30));
        var g = f.ctx.scheduler.gridFor(Fixture.tomorrow(10, 0).toLocalDate());
        assertTrue(g.isFree(f.doc.getId(), Fixture.tomorrow(10, 0)));
        assertFalse(g.isFree(f.doc.getId(), Fixture.tomorrow(12, 30)));
        f.ctx.scheduler.book(f.p[1].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, "");   // old slot re-bookable
    }
    @Test void cancelFreesSlotAndOnlyFromScheduled() throws Exception {
        Fixture f = new Fixture();
        Appointment a = f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(9, 0), null, "");
        f.ctx.scheduler.cancel(a.getId());
        assertEquals(AppointmentStatus.CANCELLED, a.getStatus());
        f.ctx.scheduler.book(f.p[1].getId(), f.doc.getId(), Fixture.tomorrow(9, 0), null, "");
        assertThrows(ValidationException.class, () -> f.ctx.scheduler.cancel(a.getId()));
        assertThrows(ValidationException.class, () -> f.ctx.scheduler.reschedule(a.getId(), Fixture.tomorrow(14, 0)));
    }
    @Test void patientCannotBeInTwoPlacesAtOnce() throws Exception {
        Fixture f = new Fixture();
        Doctor d2 = f.ctx.doctors.add(new Doctor(0, "Dr. Two", "TWO", "ENT", 300, java.time.LocalTime.of(0, 0), java.time.LocalTime.of(23, 45), 15));
        f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, "");
        assertThrows(ValidationException.class, () -> f.ctx.scheduler.book(f.p[0].getId(), d2.getId(), Fixture.tomorrow(10, 0), null, ""));
    }
    @Test void inactiveDoctorNotBookable() throws Exception {
        Fixture f = new Fixture();
        f.ctx.doctors.setActive(f.doc.getId(), false);
        assertThrows(ValidationException.class, () -> f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, ""));
    }
    @Test void seniorGetsSeniorPriority() throws Exception {
        Fixture f = new Fixture();
        assertEquals(Priority.SENIOR, f.ctx.scheduler.book(f.p[5].getId(), f.doc.getId(), Fixture.tomorrow(10, 0), null, "").getPriority());
        assertEquals(Priority.APPOINTMENT, f.ctx.scheduler.book(f.p[0].getId(), f.doc.getId(), Fixture.tomorrow(10, 15), null, "").getPriority());
    }
    @Test void t06_stateMachine() {
        assertTrue(AppointmentStatus.SCHEDULED.canMoveTo(AppointmentStatus.CHECKED_IN));
        assertFalse(AppointmentStatus.COMPLETED.canMoveTo(AppointmentStatus.SCHEDULED));
        assertFalse(AppointmentStatus.CANCELLED.canMoveTo(AppointmentStatus.COMPLETED));
        Appointment a = new Appointment(1, 1, null, AppointmentStatus.CANCELLED, Priority.WALK_IN);
        assertThrows(IllegalStateException.class, () -> a.transitionTo(AppointmentStatus.COMPLETED));
    }
}
