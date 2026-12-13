package clinic.service;

import clinic.model.AppointmentStatus;
import clinic.util.TextUtil;
import java.time.LocalDate;
import java.util.*;

/** Result object of ReportService.build(); toText() renders it with StringBuilder. */
public class DailyReport {
    public LocalDate date;
    public int totalAppointments;
    public long seen, uniquePatients;
    public Map<String, Long> perDoctor = new TreeMap<>();
    public Map<AppointmentStatus, Long> status = new EnumMap<>(AppointmentStatus.class);
    public double avgWait, noShowRatePct, revenue;
    public long maxWait;
    public String maxWaitToken = "-";
    public Map<String, Long> waitHistogram = new LinkedHashMap<>();
    public Map<Integer, Long> peakHours = new TreeMap<>();
    public List<String> longestWaits = new ArrayList<>();

    public String toText() {
        StringBuilder sb = new StringBuilder();
        sb.append("SMART CLINIC VISIT TRACKER+ - DAILY REPORT\n");
        sb.append("Date: ").append(date).append("\n");
        sb.append("=".repeat(44)).append('\n');
        sb.append("Total appointments : ").append(totalAppointments).append('\n');
        sb.append("Total patients seen: ").append(seen).append('\n');
        sb.append("Unique patients    : ").append(uniquePatients).append('\n');
        sb.append(String.format("Average wait       : %.1f min%n", avgWait));
        sb.append("Longest wait       : ").append(maxWait).append(" min (").append(maxWaitToken).append(")\n");
        sb.append(String.format("No-show rate       : %.1f %%%n", noShowRatePct));
        sb.append(String.format("Revenue (consult)  : Rs %,.2f%n", revenue));
        sb.append("\nPatients per doctor\n");
        if (perDoctor.isEmpty()) sb.append("  (none)\n");
        perDoctor.forEach((k, v) -> sb.append("  ").append(TextUtil.pad(k, 16)).append(TextUtil.padLeft(String.valueOf(v), 4)).append('\n'));
        sb.append("\nAppointment status\n");
        long all = status.values().stream().mapToLong(Long::longValue).sum();
        status.forEach((k, v) -> sb.append("  ").append(TextUtil.pad(k.name(), 16)).append(TextUtil.padLeft(String.valueOf(v), 4))
                .append(String.format("  (%.1f%%)%n", all == 0 ? 0.0 : v * 100.0 / all)));
        sb.append("\nWaiting-time histogram (minutes)\n");
        waitHistogram.forEach((k, v) -> sb.append("  ").append(TextUtil.pad(k, 8)).append(TextUtil.padLeft(String.valueOf(v), 4))
                .append("  ").append("#".repeat((int) Math.min(40, v))).append('\n'));
        sb.append("\nPeak check-in hours\n");
        if (peakHours.isEmpty()) sb.append("  (none)\n");
        peakHours.forEach((h, v) -> sb.append(String.format("  %02d:00  %3d  %s%n", h, v, "#".repeat((int) Math.min(40, v)))));
        sb.append("\nTop 5 longest waits\n");
        if (longestWaits.isEmpty()) sb.append("  (none)\n");
        longestWaits.forEach(s -> sb.append("  ").append(s).append('\n'));
        return sb.toString();
    }
    public String toCsv() {
        StringBuilder sb = new StringBuilder("metric,value\n");
        sb.append("date,").append(date).append('\n').append("total_appointments,").append(totalAppointments).append('\n')
          .append("patients_seen,").append(seen).append('\n').append("unique_patients,").append(uniquePatients).append('\n')
          .append("avg_wait_min,").append(String.format("%.1f", avgWait)).append('\n')
          .append("max_wait_min,").append(maxWait).append('\n')
          .append("no_show_rate_pct,").append(String.format("%.1f", noShowRatePct)).append('\n')
          .append("revenue,").append(String.format("%.2f", revenue)).append('\n');
        perDoctor.forEach((k, v) -> sb.append("doctor_").append(TextUtil.csv(k)).append(',').append(v).append('\n'));
        status.forEach((k, v) -> sb.append("status_").append(k).append(',').append(v).append('\n'));
        return sb.toString();
    }
}
