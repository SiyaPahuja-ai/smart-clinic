package clinic;

import clinic.model.*;
import clinic.service.*;
import clinic.util.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReportBillingTest {
    private static Appointment appt(int patient, int doctor, AppointmentStatus st, int wait, int hour) {
        Appointment a = new Appointment(patient, doctor, null, st, Priority.WALK_IN);
        LocalDateTime ci = LocalDate.now().atTime(hour, 0);
        a.setCheckInTime(ci);
        if (st == AppointmentStatus.COMPLETED || st == AppointmentStatus.IN_CONSULTATION) a.setStartTime(ci.plusMinutes(wait));
        a.setTokenNo(wait);
        return a;
    }
    private List<Appointment> tenRows() {
        List<Appointment> l = new ArrayList<>();
        for (int i = 0; i < 6; i++) l.add(appt(i + 1, 1, AppointmentStatus.COMPLETED, 10 * (i + 1) - 5 * (i % 2), 9 + i % 3));
        l.add(appt(7, 2, AppointmentStatus.COMPLETED, 10, 10));
        l.add(appt(7, 2, AppointmentStatus.COMPLETED, 20, 11));     // same patient twice -> unique count
        l.add(appt(9, 2, AppointmentStatus.NO_SHOW, 0, 12));
        l.add(appt(10, 2, AppointmentStatus.CANCELLED, 0, 12));
        return l;
    }
    @Test void t15_fixedDatasetGivesKnownNumbers() throws Exception {
        Fixture f = new Fixture();
        ReportService r = f.ctx.reports;
        List<Appointment> day = tenRows();
        // waits: 10-0=10? computed from rule 10*(i+1)-5*(i%2): 10,15,30,35,50,55  + 10,20
        assertEquals(8, day.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count());
        assertEquals((10 + 15 + 30 + 35 + 50 + 55 + 10 + 20) / 8.0, r.avgWaitMinutes(day), 1e-9);
        assertEquals(7, r.uniquePatients(day));
        assertEquals(55, r.longestWaits(day, 5).get(0).waitMinutes());
        assertEquals(5, r.longestWaits(day, 5).size());
        assertEquals(1L, r.statusSummary(day).get(AppointmentStatus.NO_SHOW));
        assertEquals(1 * 100.0 / 9, r.noShowRatePct(day), 1e-9);              // cancelled excluded from the denominator
        Map<String, Long> h = r.waitHistogram(day);          // waits 10,15,30,35,50,55,10,20
        assertEquals(2L, h.get("10-15")); assertEquals(1L, h.get("15-20")); assertEquals(1L, h.get("20-30")); assertEquals(4L, h.get("30+"));
        assertEquals(0L, h.get("0-5"));
    }
    @Test void t16_emptyDayIsAllZeros() throws Exception {
        Fixture f = new Fixture();
        ReportService r = f.ctx.reports;
        assertEquals(0.0, r.avgWaitMinutes(List.of()));
        assertEquals(0.0, r.noShowRatePct(List.of()));
        assertEquals(0, r.uniquePatients(List.of()));
        DailyReport rep = r.build(LocalDate.now(), null);
        assertEquals(0, rep.totalAppointments);
        assertTrue(rep.toText().contains("Total patients seen: 0"));
    }
    @Test void tiesKeepStableOrder() throws Exception {
        Fixture f = new Fixture();
        Appointment a = appt(1, 1, AppointmentStatus.COMPLETED, 10, 9), b = appt(2, 1, AppointmentStatus.COMPLETED, 10, 9);
        a.setId(1); b.setId(2);
        assertEquals(1, (int) f.ctx.reports.longestWaits(List.of(a, b), 2).get(0).getId());
    }
    @Test void streamsAndSqlAggregateAgree() throws Exception {
        AppContext ctx = AppContext.create(new clinic.io.AppConfig().set("storage", "memory").set("demo.seed", "true"));
        List<Appointment> day = ctx.scheduler.forDate(LocalDate.now());
        assertEquals(ctx.reports.statusSummary(day), ctx.reports.statusSummarySql(LocalDate.now()));
        DailyReport rep = ctx.reports.build(LocalDate.now(), null);
        assertEquals(14, rep.seen);
        assertTrue(rep.revenue > 0 && rep.avgWait > 0);
        assertEquals(4, rep.perDoctor.size());
        DailyReport mine = ctx.reports.build(LocalDate.now(), ctx.doctors.byCode("CARD").getId());
        assertTrue(mine.seen > 0 && mine.seen < rep.seen);
        assertEquals(4, ctx.doctors.all().size());
        assertEquals(30, ctx.patients.count());
        assertEquals(5, ctx.patients.all().stream().filter(Patient::isSenior).count());
        Patient rajesh = ctx.patients.all().stream().filter(p -> p.getName().equals("Rajesh Kumar")).findFirst().get();
        assertEquals(4, ctx.consultations.history(rajesh.getId()).size());     // the seeded 'long history' patient
    }
    @Test void t19_billingPolicyOrder() throws Exception {
        Fixture f = new Fixture();
        Patient senior = f.p[5];                                              // age 72
        Appointment emergency = new Appointment(senior.getId(), f.doc.getId(), null, AppointmentStatus.IN_CONSULTATION, Priority.EMERGENCY);
        Appointment normal = new Appointment(senior.getId(), f.doc.getId(), null, AppointmentStatus.IN_CONSULTATION, Priority.WALK_IN);
        assertEquals(320.0, f.ctx.billing.finalFee(f.doc, senior, normal));          // 400 * 0.8
        assertEquals(480.0, f.ctx.billing.finalFee(f.doc, senior, emergency));       // 400 * 0.8 * 1.5
        assertEquals(400.0, f.ctx.billing.finalFee(f.doc, f.p[0], normal));
        senior.addVisit(new Visit(1, senior.getId(), f.doc.getId(), LocalDate.now().minusDays(5), "x", "", "", null));
        assertEquals(0.0, f.ctx.billing.finalFee(f.doc, senior, emergency));         // free follow-up within 7 days wins (last policy)
        f.ctx.billing.setEnabled("Free follow-up (7 days)", false);
        assertEquals(480.0, f.ctx.billing.finalFee(f.doc, senior, emergency));
    }
    @Test void t20_genericsWorkWithBothRepositoriesAndTypes() throws Exception {
        assertEquals(9, (int) GenericUtil.maxOf(List.of(3, 9, 4)));
        assertEquals("pear", GenericUtil.maxOf(List.of("apple", "pear", "fig")));
        Result<String> bad = Result.fail("boom"), good = Result.ok("fine");
        assertFalse(bad.isOk()); assertEquals("boom", bad.error()); assertTrue(good.isOk()); assertEquals("fine", good.get());
        clinic.repository.InMemoryRepository<Doctor, Integer> repo = new clinic.repository.InMemoryRepository<>();
        Doctor d = new Doctor(7, "Dr. X", "XX", "ENT", 100, LocalTime.of(9, 0), LocalTime.of(10, 0), 15);
        repo.save(d);
        assertEquals(d, repo.findById(7).get());
        assertEquals(4, d.slotCount());
        repo.delete(7); assertTrue(repo.findById(7).isEmpty());
        List<Number> sink = new ArrayList<>(); GenericUtil.fill(sink, 3); assertEquals(3, sink.size());
    }
    @Test void slotCountsAndIndices() {
        Doctor d = new Doctor(1, "D", "DD", "S", 1, LocalTime.of(9, 0), LocalTime.of(13, 0), 15);
        assertEquals(16, d.slotCount());
        assertEquals(0, d.slotIndex(LocalTime.of(9, 0))); assertEquals(15, d.slotIndex(LocalTime.of(12, 45)));
        assertEquals(-1, d.slotIndex(LocalTime.of(13, 0))); assertEquals(-1, d.slotIndex(LocalTime.of(9, 10)));
        assertEquals(-1, d.slotIndex(LocalTime.of(8, 45)));
    }
}
