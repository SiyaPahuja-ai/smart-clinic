package clinic.controller;

import clinic.AppContext;
import clinic.exception.ClinicException;
import clinic.model.Patient;
import clinic.model.Visit;
import clinic.service.PatientForm;
import java.util.List;

/** MVC glue: translates view events into service calls. Views never talk to services directly. */
public class PatientController {
    private final AppContext ctx;
    public PatientController(AppContext ctx) { this.ctx = ctx; }
    public Patient register(PatientForm f) throws ClinicException { return ctx.patients.register(f); }
    public void update(int id, PatientForm f) throws ClinicException { ctx.patients.update(id, f); }
    public List<Patient> all() { return ctx.patients.all(); }
    public List<Patient> search(String q) { List<Patient> l = ctx.patients.search(q); return l.size() > 100 ? l.subList(0, 100) : l; }
    public List<Patient> registeredToday() { return ctx.patients.registeredOn(java.time.LocalDate.now()); }
    public List<Patient> recent() { return ctx.patients.recent(); }
    public void touch(Patient p) { ctx.patients.markRecent(p.getId()); }
    /** Visit info for the detail strip: loads history, returns "Last visit ... | Total visits ...". */
    public String visitSummary(Patient p) throws ClinicException {
        ctx.patients.ensureHistory(p);
        Visit v = p.lastVisit();
        return "Last visit: " + (v == null ? "none" : v.getDate() + " (" + v.getDiagnosis() + ")") + "   |   Total visits: " + p.totalVisits();
    }
}
