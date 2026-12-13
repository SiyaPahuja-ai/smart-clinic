package clinic.service;

import clinic.dao.AppointmentDao;
import clinic.dao.ConsultationDao;
import clinic.exception.ClinicException;
import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.model.Doctor;
import clinic.model.Visit;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** C5: reports implemented with Stream pipelines (and once more as a SQL aggregate for comparison). */
public class ReportService {
    private final AppointmentDao appts; private final ConsultationDao consultations; private final DoctorService doctors;
    public ReportService(AppointmentDao a, ConsultationDao c, DoctorService d) { appts = a; consultations = c; doctors = d; }

    private String doctorName(int id) { Doctor d = doctors.find(id); return d == null ? "#" + id : d.getName(); }

    public Map<String, Long> patientsPerDoctor(List<Appointment> day) {
        return day.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED)
                .collect(Collectors.groupingBy(a -> doctorName(a.getDoctorId()), TreeMap::new, Collectors.counting()));
    }
    public double avgWaitMinutes(List<Appointment> day) {
        return day.stream().filter(a -> a.getStartTime() != null && a.getCheckInTime() != null)
                .mapToLong(Appointment::waitMinutes).average().orElse(0);       // empty day -> 0, never divides by zero
    }
    public List<Appointment> longestWaits(List<Appointment> day, int n) {
        return day.stream().filter(a -> a.getStartTime() != null && a.getCheckInTime() != null)
                .sorted(Comparator.comparingLong(Appointment::waitMinutes).reversed()).limit(n).collect(Collectors.toList());
    }
    public Map<AppointmentStatus, Long> statusSummary(List<Appointment> day) {
        return day.stream().collect(Collectors.groupingBy(Appointment::getStatus,
                () -> new EnumMap<>(AppointmentStatus.class), Collectors.counting()));
    }
    public long uniquePatients(List<Appointment> day) {
        return day.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).map(Appointment::getPatientId).distinct().count();
    }
    public double noShowRatePct(List<Appointment> day) {
        long denom = day.stream().filter(a -> a.getStatus() != AppointmentStatus.CANCELLED).count();
        long ns = day.stream().filter(a -> a.getStatus() == AppointmentStatus.NO_SHOW).count();
        return denom == 0 ? 0 : ns * 100.0 / denom;
    }
    public Map<Integer, Long> peakHours(List<Appointment> day) {
        return day.stream().filter(a -> a.getCheckInTime() != null)
                .collect(Collectors.groupingBy(a -> a.getCheckInTime().getHour(), TreeMap::new, Collectors.counting()));
    }
    public Map<String, Long> waitHistogram(List<Appointment> day) {
        Map<String, Long> h = new LinkedHashMap<>();
        for (String k : new String[]{"0-5", "5-10", "10-15", "15-20", "20-30", "30+"}) h.put(k, 0L);
        day.stream().filter(a -> a.getStartTime() != null && a.getCheckInTime() != null).mapToLong(Appointment::waitMinutes).forEach(m -> {
            String k = m < 5 ? "0-5" : m < 10 ? "5-10" : m < 15 ? "10-15" : m < 20 ? "15-20" : m < 30 ? "20-30" : "30+";
            h.merge(k, 1L, Long::sum);
        });
        return h;
    }
    /** The same status counts computed by the database (GROUP BY) - JDBC vs Streams. */
    public Map<AppointmentStatus, Long> statusSummarySql(LocalDate d) throws ClinicException { return appts.countByStatus(d); }

    /** @param doctorId null = whole clinic, otherwise only that doctor (used for the DOCTOR role "My Stats"). */
    public DailyReport build(LocalDate date, Integer doctorId) throws ClinicException {
        List<Appointment> day = appts.findByDate(date).stream()
                .filter(a -> doctorId == null || a.getDoctorId() == doctorId).collect(Collectors.toList());
        List<Visit> visits = consultations.findByDate(date).stream()
                .filter(v -> doctorId == null || v.getDoctorId() == doctorId).collect(Collectors.toList());
        DailyReport r = new DailyReport();
        r.date = date; r.totalAppointments = day.size();
        r.perDoctor = patientsPerDoctor(day);
        r.seen = r.perDoctor.values().stream().mapToLong(Long::longValue).sum();
        r.uniquePatients = uniquePatients(day);
        r.status = statusSummary(day);
        r.avgWait = avgWaitMinutes(day);
        List<Appointment> top = longestWaits(day, 5);
        if (!top.isEmpty()) {
            r.maxWait = top.get(0).waitMinutes();
            r.maxWaitToken = token(top.get(0));
        }
        r.longestWaits = top.stream().map(a -> token(a) + "  " + a.waitMinutes() + " min").collect(Collectors.toList());
        r.noShowRatePct = noShowRatePct(day);
        r.waitHistogram = waitHistogram(day);
        r.peakHours = peakHours(day);
        r.revenue = visits.stream().mapToDouble(Visit::getFeeCharged).sum();
        return r;
    }
    private String token(Appointment a) {
        Doctor d = doctors.find(a.getDoctorId());
        return d == null || a.getTokenNo() == null ? "#" + a.getId() : TokenGenerator.format(d, a.getTokenNo());
    }
}
