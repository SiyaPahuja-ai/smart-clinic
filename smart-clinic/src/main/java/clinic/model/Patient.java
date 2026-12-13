package clinic.model;

import java.time.LocalDate;
import java.util.*;

public class Patient extends Person implements Comparable<Patient> {
    private Gender gender = Gender.O;
    private String address = "", bloodGroup = "";
    private LocalDate registeredOn = LocalDate.now();
    private final LinkedList<Visit> history = new LinkedList<>();   // newest first, cheap addFirst

    public Patient(int id, String name, int age, String phone) { super(id, name, age, phone); }

    @Override public String getRole() { return "PATIENT"; }
    public Gender getGender() { return gender; }
    public void setGender(Gender g) { this.gender = g; }
    public String getAddress() { return address; }
    public void setAddress(String a) { this.address = a == null ? "" : a; }
    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String b) { this.bloodGroup = b == null ? "" : b; }
    public LocalDate getRegisteredOn() { return registeredOn; }
    public void setRegisteredOn(LocalDate d) { this.registeredOn = d; }
    public boolean isSenior() { return age >= 60; }

    public synchronized void addVisit(Visit v) { history.addFirst(v); }
    public synchronized void setHistory(List<Visit> newestFirst) { history.clear(); history.addAll(newestFirst); }
    /** Snapshot copy, read-only (safe to iterate with a ListIterator while other threads add visits). */
    public synchronized List<Visit> getHistory() { return Collections.unmodifiableList(new ArrayList<>(history)); }
    public synchronized Visit lastVisit() { return history.peekFirst(); }
    public synchronized int totalVisits() { return history.size(); }
    /** True if this patient saw the given doctor within the last {@code days} days (free follow-up rule). */
    public synchronized boolean hadVisitWithin(int doctorId, int days) {
        LocalDate limit = LocalDate.now().minusDays(days);
        for (Visit v : history) if (v.getDoctorId() == doctorId && !v.getDate().isBefore(limit)) return true;
        return false;
    }
    @Override public int compareTo(Patient o) { return name.compareToIgnoreCase(o.name); }
    @Override public String toString() { return name + " - " + phone; }
}
