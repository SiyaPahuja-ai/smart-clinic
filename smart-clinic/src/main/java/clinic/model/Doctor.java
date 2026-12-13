package clinic.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Doctor extends Person {
    private String code, specialization;
    private double fee;
    private LocalTime shiftStart, shiftEnd;
    private int slotMinutes = 15;
    private boolean active = true;

    public Doctor(int id, String name, String code, String specialization, double fee,
                  LocalTime shiftStart, LocalTime shiftEnd, int slotMinutes) {
        super(id, name, 0, "");
        this.code = code; this.specialization = specialization; this.fee = fee;
        this.shiftStart = shiftStart; this.shiftEnd = shiftEnd; this.slotMinutes = slotMinutes;
    }
    @Override public String getRole() { return "DOCTOR"; }
    public String getCode() { return code; }
    public void setCode(String c) { this.code = c; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String s) { this.specialization = s; }
    public double getFee() { return fee; }
    public void setFee(double f) { this.fee = f; }
    public LocalTime getShiftStart() { return shiftStart; }
    public void setShiftStart(LocalTime t) { this.shiftStart = t; }
    public LocalTime getShiftEnd() { return shiftEnd; }
    public void setShiftEnd(LocalTime t) { this.shiftEnd = t; }
    public int getSlotMinutes() { return slotMinutes; }
    public void setSlotMinutes(int m) { this.slotMinutes = m; }
    public boolean isActive() { return active; }
    public void setActive(boolean a) { this.active = a; }

    public int slotCount() {
        return slotMinutes <= 0 ? 0 : (int) (Duration.between(shiftStart, shiftEnd).toMinutes() / slotMinutes);
    }
    public LocalTime slotTime(int index) { return shiftStart.plusMinutes((long) index * slotMinutes); }
    /** Index = (time - shiftStart) / slotMinutes, or -1 when outside the shift or not on a slot boundary. */
    public int slotIndex(LocalTime t) {
        long m = Duration.between(shiftStart, t).toMinutes();
        if (m < 0 || m % slotMinutes != 0) return -1;
        int idx = (int) (m / slotMinutes);
        return idx < slotCount() ? idx : -1;
    }
    public int slotIndex(LocalDateTime t) { return slotIndex(t.toLocalTime()); }
    @Override public String toString() { return name + " - " + specialization + (active ? "" : " (inactive)"); }
}
