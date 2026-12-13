package clinic.model;

import clinic.repository.Identifiable;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Appointment implements Identifiable<Integer> {
    private int id;
    private int patientId, doctorId;
    private LocalDate visitDate;
    private LocalDateTime slotStart;            // null for walk-ins
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;
    private Priority priority;
    private Integer tokenNo;
    private LocalDateTime checkInTime, startTime, endTime;
    private String reason = "";
    // runtime-only aging data (not persisted, so aging never distorts waiting-time reports)
    private transient LocalDateTime agedAt;
    private transient int promotions;

    public Appointment(int patientId, int doctorId, LocalDateTime slot, AppointmentStatus status, Priority priority) {
        this.patientId = patientId; this.doctorId = doctorId; this.slotStart = slot;
        this.visitDate = slot == null ? LocalDate.now() : slot.toLocalDate();
        this.status = status; this.priority = priority;
    }
    @Override public Integer getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getPatientId() { return patientId; }
    public int getDoctorId() { return doctorId; }
    public LocalDate getVisitDate() { return visitDate; }
    public void setVisitDate(LocalDate d) { this.visitDate = d; }
    public LocalDateTime getSlotStart() { return slotStart; }
    public void setSlotStart(LocalDateTime s) { this.slotStart = s; }
    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus s) { this.status = s; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority p) { this.priority = p; }
    public Integer getTokenNo() { return tokenNo; }
    public void setTokenNo(Integer t) { this.tokenNo = t; }
    public int tokenOrMax() { return tokenNo == null ? Integer.MAX_VALUE : tokenNo; }
    public LocalDateTime getCheckInTime() { return checkInTime; }
    public void setCheckInTime(LocalDateTime t) { this.checkInTime = t; this.agedAt = t; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime t) { this.startTime = t; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime t) { this.endTime = t; }
    public String getReason() { return reason; }
    public void setReason(String r) { this.reason = r == null ? "" : r; }
    public LocalDateTime getAgedAt() { return agedAt == null ? checkInTime : agedAt; }
    public void setAgedAt(LocalDateTime t) { this.agedAt = t; }
    public int getPromotions() { return promotions; }
    public void addPromotion() { promotions++; }
    public boolean isWalkIn() { return slotStart == null; }

    /** Guarded status change: illegal jumps are programming errors (unchecked, Lecture 3). */
    public void transitionTo(AppointmentStatus next) {
        if (!status.canMoveTo(next)) throw new IllegalStateException("Illegal status change " + status + " -> " + next);
        status = next;
    }
    /** Minutes between check-in and the start of consultation (0 if not started yet). */
    public long waitMinutes() {
        return (checkInTime == null || startTime == null) ? 0 : Duration.between(checkInTime, startTime).toMinutes();
    }
    @Override public String toString() { return "Appt#" + id + "[" + status + "," + priority + ",tok=" + tokenNo + "]"; }
}
