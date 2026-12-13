package clinic;

import clinic.exception.ClinicException;
import clinic.io.AppConfig;
import clinic.model.*;
import clinic.service.PatientForm;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Fresh in-memory application context with one all-day doctor and a few patients. */
final class Fixture {
    final AppContext ctx; final Doctor doc; final Patient[] p = new Patient[6];
    private static int phoneSeq = 0;

    Fixture() throws ClinicException {
        AppConfig cfg = new AppConfig().set("storage", "memory").set("demo.seed", "false");
        ctx = AppContext.create(cfg);
        doc = ctx.doctors.add(new Doctor(0, "Dr. Test", "TST", "General", 400, LocalTime.of(0, 0), LocalTime.of(23, 45), 15));
        for (int i = 0; i < p.length; i++) p[i] = newPatient("Patient " + (char) ('A' + i), i == 5 ? 72 : 30);
    }
    Patient newPatient(String name, int age) throws ClinicException {
        return ctx.patients.register(new PatientForm(name, age, Gender.M, "9" + String.format("%09d", 100000 + (++phoneSeq)), "", ""));
    }
    /** A slot tomorrow at the given hour (always in the future, always on a boundary). */
    static LocalDateTime tomorrow(int hour, int minute) { return LocalDate.now().plusDays(1).atTime(hour, minute); }
}
