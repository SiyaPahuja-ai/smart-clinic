package clinic.service;

import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.model.Doctor;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** boolean[doctors][slots] availability grid for one date (Lecture 2: multi-dimensional arrays). */
public class SlotGrid {
    private final boolean[][] booked;
    private final List<Doctor> rows;
    private final Map<Integer, Integer> rowOf = new HashMap<>();
    private final LocalDate day;

    public SlotGrid(List<Doctor> doctors, LocalDate day, List<Appointment> existing) {
        this.rows = doctors; this.day = day;
        int cols = doctors.stream().mapToInt(Doctor::slotCount).max().orElse(0);
        booked = new boolean[doctors.size()][cols];
        for (int i = 0; i < doctors.size(); i++) rowOf.put(doctors.get(i).getId(), i);
        for (Appointment a : existing) if (occupies(a)) mark(a.getDoctorId(), a.getSlotStart());
    }
    /** Cancelled / rescheduled rows free their slot. */
    public static boolean occupies(Appointment a) {
        return a.getSlotStart() != null && a.getStatus() != AppointmentStatus.CANCELLED && a.getStatus() != AppointmentStatus.RESCHEDULED;
    }
    public LocalDate day() { return day; }
    public List<Doctor> rows() { return rows; }
    public int cols() { return booked.length == 0 ? 0 : booked[0].length; }
    public int rowOf(int doctorId) { return rowOf.getOrDefault(doctorId, -1); }

    private int[] cell(int doctorId, LocalDateTime t) {
        int r = rowOf(doctorId); if (r < 0) return null;
        int c = rows.get(r).slotIndex(t);
        return (c < 0 || c >= cols()) ? null : new int[]{r, c};
    }
    public synchronized void mark(int doctorId, LocalDateTime slot) { int[] x = cell(doctorId, slot); if (x != null) booked[x[0]][x[1]] = true; }
    public synchronized void release(int doctorId, LocalDateTime slot) { int[] x = cell(doctorId, slot); if (x != null) booked[x[0]][x[1]] = false; }
    public synchronized boolean isFree(int r, int c) { return r >= 0 && r < booked.length && c >= 0 && c < cols() && !booked[r][c]; }
    public synchronized boolean isFree(int doctorId, LocalDateTime slot) { int[] x = cell(doctorId, slot); return x != null && !booked[x[0]][x[1]]; }
}
