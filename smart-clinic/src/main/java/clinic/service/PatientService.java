package clinic.service;

import clinic.dao.ConsultationDao;
import clinic.dao.PatientDao;
import clinic.exception.*;
import clinic.io.FileLogger;
import clinic.model.Gender;
import clinic.model.Patient;
import clinic.util.TextUtil;
import clinic.util.Validator;
import clinic.util.Validators;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** C1: registration, validation, duplicate detection, search. Keeps ArrayList + HashMap indexes in memory. */
public class PatientService {
    private final PatientDao dao; private final ConsultationDao consultations; private final AuditService audit;
    private final List<Patient> patients = new ArrayList<>();
    private final Map<String, Patient> byPhone = new HashMap<>();
    private final Map<Integer, Patient> byId = new HashMap<>();
    private final LinkedHashSet<Integer> recent = new LinkedHashSet<>();     // last 10 touched, unique, ordered
    private final Validator<Patient> validator = Validators.patient();

    public PatientService(PatientDao dao, ConsultationDao consultations, AuditService audit) {
        this.dao = dao; this.consultations = consultations; this.audit = audit;
    }
    public synchronized void load() throws ClinicException {
        patients.clear(); byPhone.clear(); byId.clear();
        for (Patient p : dao.findAll()) index(p);
    }
    private void index(Patient p) { patients.add(p); byPhone.put(p.getPhone(), p); byId.put(p.getId(), p); }

    public synchronized Patient register(PatientForm f) throws ClinicException {
        Patient p = build(0, f);
        validator.validate(p);
        if (byPhone.containsKey(p.getPhone())) throw new ValidationException("phone", "already registered");
        try { dao.save(p); }
        catch (DataAccessException e) { throw e.isConstraintViolation() ? new ValidationException("phone", "already registered") : e; }
        index(p);
        audit.log("PATIENT_REGISTER", "patient", p.getId());
        FileLogger.get().info("Registered " + p.getName());
        return p;
    }
    private static Patient build(int id, PatientForm f) {
        Patient p = new Patient(id, TextUtil.titleCase(f.name()), f.age(), TextUtil.normalisePhone(f.phone()));
        p.setGender(f.gender() == null ? Gender.O : f.gender());
        p.setAddress(f.address() == null ? "" : f.address().trim().replaceAll("\\s+", " "));
        p.setBloodGroup(f.bloodGroup() == null ? "" : f.bloodGroup().trim().toUpperCase());
        return p;
    }
    /** Validate a form without saving (used by the CSV importer to produce reject reasons). */
    public void check(PatientForm f) throws ValidationException { validator.validate(build(0, f)); }

    public synchronized void update(int id, PatientForm f) throws ClinicException {
        Patient old = get(id);
        Patient edited = build(id, f);
        validator.validate(edited);
        Patient other = byPhone.get(edited.getPhone());
        if (other != null && other.getId().intValue() != id) throw new ValidationException("phone", "already registered");
        String oldPhone = old.getPhone();
        old.setName(edited.getName()); old.setAge(edited.getAge()); old.setPhone(edited.getPhone());
        old.setGender(edited.getGender()); old.setAddress(edited.getAddress()); old.setBloodGroup(edited.getBloodGroup());
        try { dao.save(old); }
        catch (DataAccessException e) { throw e.isConstraintViolation() ? new ValidationException("phone", "already registered") : e; }
        byPhone.remove(oldPhone); byPhone.put(old.getPhone(), old);
        audit.log("PATIENT_UPDATE", "patient", id);
    }
    public synchronized Patient get(int id) throws PatientNotFoundException {
        Patient p = byId.get(id);
        if (p == null) throw new PatientNotFoundException("#" + id);
        return p;
    }
    public synchronized Patient findByPhone(String phone) throws PatientNotFoundException {
        Patient p = byPhone.get(TextUtil.normalisePhone(phone));
        if (p == null) throw new PatientNotFoundException(phone);
        return p;
    }
    /** Sorted copy (Comparable) - callers can never modify service state. */
    public synchronized List<Patient> all() {
        List<Patient> copy = new ArrayList<>(patients);
        Collections.sort(copy);
        return Collections.unmodifiableList(copy);
    }
    public synchronized List<Patient> search(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        return patients.stream().filter(p -> p.getName().toLowerCase().contains(s) || p.getPhone().contains(s))
                .sorted().collect(Collectors.toList());
    }
    public synchronized List<Patient> registeredOn(LocalDate d) {
        return patients.stream().filter(p -> d.equals(p.getRegisteredOn())).sorted().collect(Collectors.toList());
    }
    public synchronized int count() { return patients.size(); }

    public synchronized void markRecent(int id) {
        recent.remove(id); recent.add(id);
        while (recent.size() > 10) recent.remove(recent.iterator().next());
    }
    public synchronized List<Patient> recent() {
        List<Patient> out = new ArrayList<>();
        for (Integer id : recent) { Patient p = byId.get(id); if (p != null) out.add(p); }
        Collections.reverse(out);
        return out;
    }
    /** Loads the visit history from the database into the LinkedList (newest first). */
    public Patient ensureHistory(Patient p) throws ClinicException {
        p.setHistory(consultations.findByPatient(p.getId()));
        return p;
    }
}
