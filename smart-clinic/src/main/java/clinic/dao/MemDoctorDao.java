package clinic.dao;

import clinic.exception.ClinicException;
import clinic.exception.DataAccessException;
import clinic.model.Doctor;
import clinic.repository.InMemoryRepository;
import java.util.concurrent.atomic.AtomicInteger;

public class MemDoctorDao extends InMemoryRepository<Doctor, Integer> implements DoctorDao {
    private final AtomicInteger seq = new AtomicInteger();
    @Override public synchronized void save(Doctor d) throws ClinicException {
        for (Doctor o : store.values())
            if (o.getId().intValue() != d.getId().intValue() && o.getCode().equals(d.getCode()))
                throw DataAccessException.duplicate("Doctor code already used");
        if (d.getId() == 0) d.setId(seq.incrementAndGet());
        store.put(d.getId(), d);
    }
}
