package clinic.dao;

import clinic.exception.ClinicException;
import clinic.exception.DataAccessException;
import clinic.model.Patient;
import clinic.repository.InMemoryRepository;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class MemPatientDao extends InMemoryRepository<Patient, Integer> implements PatientDao {
    private final AtomicInteger seq = new AtomicInteger();
    @Override public synchronized void save(Patient p) throws ClinicException {
        for (Patient o : store.values())
            if (o.getId().intValue() != p.getId().intValue() && o.getPhone().equals(p.getPhone()))
                throw DataAccessException.duplicate("Phone already registered");
        if (p.getId() == 0) p.setId(seq.incrementAndGet());
        store.put(p.getId(), p);
    }
    @Override public synchronized Optional<Patient> findByPhone(String phone) {
        return store.values().stream().filter(p -> p.getPhone().equals(phone)).findFirst();
    }
}
