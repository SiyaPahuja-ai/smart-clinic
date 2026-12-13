package clinic.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Roles decide which screens appear in the sidebar (E6). */
public enum Role {
    ADMIN, RECEPTIONIST, DOCTOR;

    public Map<String, String> allowedScreens() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("dashboard", "Dashboard");
        switch (this) {
            case ADMIN:
                m.put("patients", "Patients"); m.put("appointments", "Appointments");
                m.put("queue", "Queue Desk"); m.put("consultation", "Consultation");
                m.put("history", "History"); m.put("reports", "Reports");
                m.put("importexport", "Import / Export"); m.put("monitor", "System Monitor");
                m.put("admin", "Administration");
                break;
            case RECEPTIONIST:
                m.put("patients", "Patients"); m.put("appointments", "Appointments");
                m.put("queue", "Queue Desk"); m.put("history", "History"); m.put("reports", "Reports");
                break;
            default:
                m.put("patients", "Patients"); m.put("appointments", "Appointments");
                m.put("queue", "Queue Desk"); m.put("consultation", "Consultation");
                m.put("history", "History"); m.put("reports", "My Stats");
        }
        return m;
    }
    public boolean canEditPatients() { return this != DOCTOR; }
    public boolean canBook() { return this != DOCTOR; }
    public boolean canSeeClinicalDetails() { return this != RECEPTIONIST; }
}
