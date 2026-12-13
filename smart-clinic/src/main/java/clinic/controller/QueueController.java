package clinic.controller;

import clinic.AppContext;
import clinic.exception.ClinicException;
import clinic.model.*;
import clinic.service.QueueListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class QueueController {
    /** One display row: the serving patient first, then the waiting line in queue order. */
    public record Row(Appointment appt, String token, String patient, boolean serving) {}
    private final AppContext ctx;
    public QueueController(AppContext ctx) { this.ctx = ctx; }

    public List<Row> rows(int doctorId) {
        List<Row> out = new ArrayList<>();
        Appointment s = ctx.queue.servingFor(doctorId);
        if (s != null) out.add(row(s, true));
        for (Appointment a : ctx.queue.snapshot(doctorId)) out.add(row(a, false));
        return out;
    }
    private Row row(Appointment a, boolean serving) { return new Row(a, ctx.frontDesk.tokenLabel(a), patientName(a.getPatientId()), serving); }
    public String patientName(int id) { try { return ctx.patients.get(id).getName() + (ctx.patients.get(id).isSenior() ? " (" + ctx.patients.get(id).getAge() + ")" : ""); } catch (ClinicException e) { return "#" + id; } }
    public Appointment callNext(int doctorId) throws ClinicException { return ctx.frontDesk.callNext(doctorId); }
    public Appointment checkIn(int apptId, boolean emergency) throws ClinicException { return ctx.frontDesk.checkIn(apptId, emergency); }
    public Appointment walkIn(int patientId, int doctorId, boolean emergency) throws ClinicException { return ctx.frontDesk.walkIn(patientId, doctorId, emergency); }
    public void skip(int apptId) throws ClinicException { ctx.frontDesk.skip(apptId); }
    public List<Appointment> scheduledToday(int doctorId) throws ClinicException {
        return ctx.scheduler.forDate(LocalDate.now()).stream()
                .filter(a -> a.getDoctorId() == doctorId && a.getStatus() == AppointmentStatus.SCHEDULED).collect(Collectors.toList());
    }
    public String slip(Appointment a) { return ctx.frontDesk.slip(a); }
    public int estimate(int doctorId) { return ctx.frontDesk.estimateWaitMinutes(doctorId); }
    public int agingMinutes() { return ctx.config.agingMinutes(); }
    public void addListener(QueueListener l) { ctx.queue.addListener(l); }
    public void removeListener(QueueListener l) { ctx.queue.removeListener(l); }
}
