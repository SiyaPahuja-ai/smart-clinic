package clinic.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Value object: outcome of one consultation. */
public class Visit {
    private final int appointmentId, patientId, doctorId;
    private final LocalDate date;
    private final String diagnosis, prescription, notes;
    private final LocalDate followUpDate;
    private double feeCharged;
    private LocalDateTime completedAt;

    public Visit(int appointmentId, int patientId, int doctorId, LocalDate date, String diagnosis,
                 String prescription, String notes, LocalDate followUpDate) {
        this.appointmentId = appointmentId; this.patientId = patientId; this.doctorId = doctorId;
        this.date = date; this.diagnosis = diagnosis; this.prescription = prescription;
        this.notes = notes; this.followUpDate = followUpDate;
    }
    public int getAppointmentId() { return appointmentId; }
    public int getPatientId() { return patientId; }
    public int getDoctorId() { return doctorId; }
    public LocalDate getDate() { return date; }
    public String getDiagnosis() { return diagnosis; }
    public String getPrescription() { return prescription; }
    public String getNotes() { return notes; }
    public LocalDate getFollowUpDate() { return followUpDate; }
    public double getFeeCharged() { return feeCharged; }
    public void setFeeCharged(double f) { this.feeCharged = f; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime t) { this.completedAt = t; }
}
