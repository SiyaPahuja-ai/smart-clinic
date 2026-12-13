package clinic.service;

import clinic.dao.AppointmentDao;
import clinic.dao.ConsultationDao;
import clinic.exception.*;
import clinic.model.*;
import clinic.util.Validators;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** C4: record the outcome of a visit and expose history. */
public class ConsultationService {
    private final ConsultationDao dao; private final AppointmentDao appts; private final QueueManager queue;
    private final DoctorService doctors; private final PatientService patients; private final BillingService billing;
    private final AuditService audit;

    public ConsultationService(ConsultationDao dao, AppointmentDao appts, QueueManager queue, DoctorService doctors,
                               PatientService patients, BillingService billing, AuditService audit) {
        this.dao = dao; this.appts = appts; this.queue = queue; this.doctors = doctors;
        this.patients = patients; this.billing = billing; this.audit = audit;
    }
    public Appointment current(int doctorId) { return queue.servingFor(doctorId); }

    public Visit complete(int apptId, String diagnosis, String prescription, String notes, LocalDate followUp) throws ClinicException {
        Validators.required("diagnosis").validate(diagnosis == null ? null : diagnosis.trim());
        Validators.maxLen("diagnosis", 200).validate(diagnosis);
        Validators.maxLen("prescription", 2000).validate(prescription);
        Validators.maxLen("notes", 2000).validate(notes);
        if (followUp != null && !followUp.isAfter(LocalDate.now())) throw new ValidationException("followUp", "must be a future date");

        Appointment a = queue.findServing(apptId);                 // the live object owned by the queue
        if (a == null) a = appts.findById(apptId).orElseThrow(() -> new ValidationException("appointment", "not found"));
        if (a.getStatus() != AppointmentStatus.IN_CONSULTATION)
            throw new ValidationException("status", "appointment is not in consultation (is " + a.getStatus() + ")");

        Doctor d = doctors.get(a.getDoctorId());
        Patient p = patients.get(a.getPatientId());
        patients.ensureHistory(p);
        Visit v = new Visit(apptId, p.getId(), d.getId(), a.getVisitDate(), diagnosis.trim(),
                prescription == null ? "" : prescription.trim(), notes == null ? "" : notes.trim(), followUp);
        v.setFeeCharged(billing.finalFee(d, p, a));
        LocalDateTime end = LocalDateTime.now();
        dao.complete(apptId, end, v);                              // one transaction; failure leaves IN_CONSULTATION for retry
        a.transitionTo(AppointmentStatus.COMPLETED); a.setEndTime(end);
        double minutes = a.getStartTime() == null ? 0 : Duration.between(a.getStartTime(), end).toMillis() / 60000.0;
        queue.finish(d.getId(), minutes);
        p.addVisit(v);
        audit.log("CONSULT_COMPLETE", "appointment", apptId);
        return v;
    }
    /** Newest-first history (LinkedList inside Patient). */
    public List<Visit> history(int patientId) throws ClinicException {
        return patients.ensureHistory(patients.get(patientId)).getHistory();
    }
    public List<Visit> followUpsOn(LocalDate d) throws ClinicException { return dao.findFollowUps(d); }
}
