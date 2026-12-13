package clinic.service;

import clinic.dao.AppointmentDao;
import clinic.dao.ConsultationDao;
import clinic.exception.ClinicException;
import clinic.model.*;
import java.time.*;
import java.util.*;

/** Demo data: 4 doctors, 30 patients (5 seniors, 2 with long history), today's and tomorrow's appointments, demo users. */
public final class Seeder {
    private Seeder() {}
    private static final String[] NAMES = {"Rajesh Kumar", "Sunita Devi", "Gurpreet Gill", "Harbhajan Singh", "Kamla Sharma",
        "Anita Sharma", "Rohit Verma", "Priya Nair", "Manpreet Kaur", "Amit Patel", "Neha Joshi", "Vikram Bedi", "Simran Kaur",
        "Deepak Rao", "Pooja Khan", "Arun Mehta", "Jasleen Kaur", "Sanjay Gupta", "Ritu Singh", "Karan Malhotra", "Tanya Arora",
        "Mohit Chopra", "Divya Sethi", "Naveen Reddy", "Aisha Siddiqui", "Lakshay Bansal", "Komal Thakur", "Yash Dhawan", "Ira Kapoor", "Mohan Lal"};
    private static final String[] BLOOD = {"A+", "B+", "O+", "AB+", "O-", "A-", "B-"};
    private static final String[] DIAG = {"Viral fever", "Hypertension review", "Seasonal allergy", "Acid reflux", "Migraine", "Sinusitis", "Back strain"};

    public static void seed(DoctorService doctors, PatientService patients, AppointmentDao appts, ConsultationDao consults,
                            AuthService auth) throws ClinicException {
        Doctor mehta = doctors.add(new Doctor(0, "Dr. Mehta", "CARD", "Cardiology", 400, LocalTime.of(9, 0), LocalTime.of(17, 0), 15));
        doctors.add(new Doctor(0, "Dr. Rao", "GEN", "General Medicine", 300, LocalTime.of(9, 0), LocalTime.of(17, 0), 15));
        doctors.add(new Doctor(0, "Dr. Singh", "PED", "Paediatrics", 350, LocalTime.of(10, 0), LocalTime.of(16, 0), 15));
        doctors.add(new Doctor(0, "Dr. Khan", "ENT", "ENT", 450, LocalTime.of(9, 0), LocalTime.of(13, 0), 15));
        List<Doctor> docs = doctors.all();

        int[] seniorAges = {62, 68, 72, 75, 81};
        List<Patient> ps = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            int age = i < 5 ? seniorAges[i] : 6 + (i * 7) % 52;
            ps.add(patients.register(new PatientForm(NAMES[i], age, i % 2 == 0 ? Gender.M : Gender.F,
                    "98765" + String.format("%05d", 43210 + i), "Phase " + (1 + i % 11) + ", Mohali", BLOOD[i % BLOOD.length])));
        }
        LocalDate today = LocalDate.now();
        Map<String, Integer> tok = new HashMap<>();
        Set<String> used = new HashSet<>();

        // two patients with a long history (4 visits each, last one 9+ days ago so fees are not free follow-ups)
        for (int h = 0; h < 2; h++) {
            int[] daysAgo = {60, 35, 20, 9 + h};
            for (int k = 0; k < daysAgo.length; k++) {
                Doctor d = docs.get((h + k) % 2);
                LocalDate day = today.minusDays(daysAgo[k]);
                completed(appts, consults, ps.get(h), d, day.atTime(10, 15 * k), null, 6 + k, 9 + k, DIAG[(h + k) % DIAG.length], tok, used);
            }
        }
        // today: 14 completed, 2 cancelled, 2 no-show
        for (int i = 0; i < 14; i++) {
            Doctor d = docs.get(i % 4);
            Patient p = ps.get((i * 2 + 3) % 30);
            LocalDateTime slot = today.atTime(9, 0).plusMinutes(15L * (i / 4));
            LocalDateTime checkIn = slot.minusMinutes(i % 3 == 0 ? 5 : 0).plusMinutes(i * 2L);
            completed(appts, consults, p, d, checkIn, i % 5 == 0 ? null : slot, 4 + (i * 5) % 36, 8 + i % 8,
                    DIAG[i % DIAG.length], tok, used);
        }
        for (int i = 0; i < 2; i++) {
            Appointment c = new Appointment(ps.get(20 + i).getId(), docs.get(i).getId(), null, AppointmentStatus.CANCELLED, Priority.APPOINTMENT);
            c.setVisitDate(today); appts.save(c);
            Appointment ns = new Appointment(ps.get(22 + i).getId(), docs.get(i).getId(), today.atTime(12, 15 * i), AppointmentStatus.NO_SHOW, Priority.APPOINTMENT);
            appts.save(ns); used.add(docs.get(i).getId() + "|" + ns.getSlotStart());
        }
        // later today: scheduled
        LocalDateTime t0 = LocalDateTime.now().plusMinutes(20);
        t0 = t0.withMinute((t0.getMinute() / 15) * 15).withSecond(0).withNano(0).plusMinutes(15);
        int k = 0;
        for (Doctor d : docs) for (int j = 0; j < 2; j++) {
            LocalDateTime s = t0.plusMinutes(30L * j);
            if (!s.toLocalDate().equals(today) || d.slotIndex(s) < 0 || !used.add(d.getId() + "|" + s)) continue;
            Patient p = ps.get((k++ * 7 + 1) % 30);
            appts.save(new Appointment(p.getId(), d.getId(), s, AppointmentStatus.SCHEDULED, p.isSenior() ? Priority.SENIOR : Priority.APPOINTMENT));
        }
        // tomorrow: 8 scheduled
        for (int i = 0; i < 8; i++) {
            Doctor d = docs.get(i % 4);
            LocalDateTime s = today.plusDays(1).atTime(10, 0).plusMinutes(15L * (i / 4));
            Patient p = ps.get((i * 5 + 2) % 30);
            appts.save(new Appointment(p.getId(), d.getId(), s, AppointmentStatus.SCHEDULED, p.isSenior() ? Priority.SENIOR : Priority.APPOINTMENT));
        }
        auth.createUser("priya", "priya123".toCharArray(), Role.RECEPTIONIST, null, false);
        auth.createUser("mehta", "mehta123".toCharArray(), Role.DOCTOR, mehta.getId(), false);
    }

    private static void completed(AppointmentDao appts, ConsultationDao consults, Patient p, Doctor d, LocalDateTime checkIn,
                                  LocalDateTime slot, int waitMin, int consultMin, String diag, Map<String, Integer> tok,
                                  Set<String> used) throws ClinicException {
        if (slot != null && !used.add(d.getId() + "|" + slot)) slot = null;     // avoid slot clashes: treat as walk-in
        LocalDate day = checkIn.toLocalDate();
        Appointment a = new Appointment(p.getId(), d.getId(), slot, AppointmentStatus.IN_CONSULTATION,
                p.isSenior() ? Priority.SENIOR : (slot == null ? Priority.WALK_IN : Priority.APPOINTMENT));
        a.setVisitDate(day);
        a.setTokenNo(tok.merge(d.getId() + "|" + day, 1, Integer::sum));
        a.setCheckInTime(checkIn); a.setStartTime(checkIn.plusMinutes(waitMin));
        a.setReason("Consultation");
        appts.save(a);
        LocalDateTime end = a.getStartTime().plusMinutes(consultMin);
        Visit v = new Visit(a.getId(), p.getId(), d.getId(), day, diag, "Tab. as advised for 5 days", "", null);
        v.setFeeCharged(p.isSenior() ? d.getFee() * 0.8 : d.getFee());
        consults.complete(a.getId(), end, v);
        a.setStatus(AppointmentStatus.COMPLETED); a.setEndTime(end);
        appts.update(a);
    }
}
