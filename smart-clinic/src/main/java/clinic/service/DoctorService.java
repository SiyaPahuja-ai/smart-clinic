package clinic.service;

import clinic.dao.DoctorDao;
import clinic.exception.ClinicException;
import clinic.exception.DataAccessException;
import clinic.exception.ValidationException;
import clinic.model.Doctor;
import clinic.util.Validators;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class DoctorService {
    private final DoctorDao dao; private final AuditService audit;
    private final Map<Integer, Doctor> byId = new LinkedHashMap<>();
    private final Map<String, Doctor> byCode = new HashMap<>();
    private final AtomicInteger version = new AtomicInteger();

    public DoctorService(DoctorDao dao, AuditService audit) { this.dao = dao; this.audit = audit; }

    public synchronized void load() throws ClinicException {
        byId.clear(); byCode.clear();
        for (Doctor d : dao.findAll()) { byId.put(d.getId(), d); byCode.put(d.getCode(), d); }
        version.incrementAndGet();
    }
    public int version() { return version.get(); }
    public synchronized List<Doctor> all() { return new ArrayList<>(byId.values()); }
    public synchronized List<Doctor> active() { return byId.values().stream().filter(Doctor::isActive).collect(Collectors.toList()); }
    public synchronized Doctor find(int id) { return byId.get(id); }
    public synchronized Doctor get(int id) throws ValidationException {
        Doctor d = byId.get(id);
        if (d == null) throw new ValidationException("doctor", "not found (#" + id + ")");
        return d;
    }
    public synchronized Doctor byCode(String code) { return byCode.get(code); }
    /** Sorted unique values for the combo box (TreeSet). */
    public synchronized TreeSet<String> specializations() {
        return byId.values().stream().map(Doctor::getSpecialization).collect(Collectors.toCollection(TreeSet::new));
    }
    public synchronized Doctor add(Doctor d) throws ClinicException {
        Validators.doctor(d);
        try { dao.save(d); }
        catch (DataAccessException e) { throw e.isConstraintViolation() ? new ValidationException("code", "already used") : e; }
        byId.put(d.getId(), d); byCode.put(d.getCode(), d); version.incrementAndGet();
        audit.log("DOCTOR_ADD", "doctor", d.getId());
        return d;
    }
    public synchronized void update(Doctor d) throws ClinicException {
        Validators.doctor(d);
        try { dao.save(d); }
        catch (DataAccessException e) { throw e.isConstraintViolation() ? new ValidationException("code", "already used") : e; }
        byCode.values().removeIf(x -> x.getId().intValue() == d.getId().intValue());
        byId.put(d.getId(), d); byCode.put(d.getCode(), d); version.incrementAndGet();
        audit.log("DOCTOR_UPDATE", "doctor", d.getId());
    }
    /** Doctors with history are deactivated, never deleted. */
    public synchronized void setActive(int id, boolean active) throws ClinicException {
        Doctor d = get(id); d.setActive(active); dao.save(d); version.incrementAndGet();
        audit.log(active ? "DOCTOR_ACTIVATE" : "DOCTOR_DEACTIVATE", "doctor", id);
    }
}
