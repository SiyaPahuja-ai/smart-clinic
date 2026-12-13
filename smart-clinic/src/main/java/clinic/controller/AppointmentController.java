package clinic.controller;

import clinic.AppContext;
import clinic.exception.ClinicException;
import clinic.model.*;
import clinic.service.SlotGrid;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.TreeMap;
import java.time.LocalTime;

public class AppointmentController {
    private final AppContext ctx;
    public AppointmentController(AppContext ctx) { this.ctx = ctx; }
    public Appointment book(int patientId, int doctorId, LocalDateTime slot, Priority p, String reason) throws ClinicException {
        return ctx.scheduler.book(patientId, doctorId, slot, p, reason);
    }
    public void reschedule(int id, LocalDateTime slot) throws ClinicException { ctx.scheduler.reschedule(id, slot); }
    public void cancel(int id) throws ClinicException { ctx.scheduler.cancel(id); }
    public void noShow(int id) throws ClinicException { ctx.scheduler.markNoShow(id); }
    public SlotGrid grid(LocalDate d) throws ClinicException { return ctx.scheduler.gridFor(d); }
    public List<Appointment> forDate(LocalDate d) throws ClinicException { return ctx.scheduler.forDate(d); }
    public TreeMap<LocalTime, Appointment> daySchedule(int doctorId, LocalDate d) throws ClinicException { return ctx.scheduler.daySchedule(doctorId, d); }
    public String patientName(int id) { try { return ctx.patients.get(id).getName(); } catch (ClinicException e) { return "#" + id; } }
    public String doctorName(int id) { Doctor d = ctx.doctors.find(id); return d == null ? "#" + id : d.getName(); }
    public String bookingSlip(Appointment a) {
        Doctor d = ctx.doctors.find(a.getDoctorId());
        StringBuilder sb = new StringBuilder();
        sb.append("BOOKING CONFIRMATION\n");
        sb.append("Patient : ").append(patientName(a.getPatientId())).append("    Doctor: ").append(doctorName(a.getDoctorId())).append('\n');
        sb.append("Slot    : ").append(clinic.util.TimeUtil.dateTime(a.getSlotStart())).append("    Priority: ").append(a.getPriority()).append('\n');
        sb.append("Token   : issued at check-in (").append(d == null ? "" : d.getCode()).append("-NNN)    ");
        sb.append("Est. wait now: ").append(d == null ? 0 : ctx.frontDesk.estimateWaitMinutes(d.getId())).append(" min\n");
        sb.append("Fee     : Rs ").append(d == null ? "?" : String.format("%.2f", d.getFee())).append("\nPlease arrive 10 minutes early.");
        return sb.toString();
    }
}
