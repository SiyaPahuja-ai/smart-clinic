package clinic.controller;

import clinic.AppContext;
import clinic.exception.ClinicException;
import clinic.model.*;
import clinic.util.TimeUtil;
import java.time.LocalDate;
import java.util.List;

public class ConsultationController {
    private final AppContext ctx;
    public ConsultationController(AppContext ctx) { this.ctx = ctx; }
    public Appointment current(int doctorId) { return ctx.consultations.current(doctorId); }
    public Appointment callNext(int doctorId) throws ClinicException { return ctx.frontDesk.callNext(doctorId); }
    public int waiting(int doctorId) { return ctx.queue.waitingCount(doctorId); }
    public Patient patient(Appointment a) throws ClinicException { return ctx.patients.get(a.getPatientId()); }

    /** Text for the doctor's "patient summary" box: demographics + last 3 visits. */
    public String summary(Appointment a) throws ClinicException {
        Patient p = ctx.patients.ensureHistory(patient(a));
        StringBuilder sb = new StringBuilder();
        sb.append(p.getName()).append("   age ").append(p.getAge()).append("   ").append(p.getGender())
          .append("   blood ").append(p.getBloodGroup().isEmpty() ? "?" : p.getBloodGroup()).append('\n');
        sb.append("Token ").append(ctx.frontDesk.tokenLabel(a)).append("   priority ").append(a.getPriority())
          .append("   waited ").append(a.waitMinutes()).append(" min\n");
        if (!a.getReason().isBlank()) sb.append("Reason: ").append(a.getReason()).append('\n');
        sb.append("\nLast visits:\n");
        List<Visit> h = p.getHistory();
        if (h.isEmpty()) sb.append("  (first visit)\n");
        for (int i = 0; i < Math.min(3, h.size()); i++)
            sb.append("  ").append(h.get(i).getDate().format(TimeUtil.DATE)).append("  ").append(h.get(i).getDiagnosis()).append('\n');
        return sb.toString();
    }
    public double feePreview(Appointment a) throws ClinicException {
        Patient p = ctx.patients.ensureHistory(patient(a));
        return ctx.billing.finalFee(ctx.doctors.get(a.getDoctorId()), p, a);
    }
    /** @return receipt text */
    public String complete(Appointment a, String diagnosis, String prescription, String notes, LocalDate followUp) throws ClinicException {
        Visit v = ctx.consultations.complete(a.getId(), diagnosis, prescription, notes, followUp);
        return ctx.billing.receipt(ctx.doctors.get(a.getDoctorId()), ctx.patients.get(a.getPatientId()), v, ctx.frontDesk.tokenLabel(a));
    }
    public List<Visit> history(int patientId) throws ClinicException { return ctx.consultations.history(patientId); }
    public String doctorName(int id) { Doctor d = ctx.doctors.find(id); return d == null ? "#" + id : d.getName(); }
}
