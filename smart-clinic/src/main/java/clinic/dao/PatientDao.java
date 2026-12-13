package clinic.dao;

import clinic.exception.ClinicException;
import clinic.model.Patient;
import clinic.repository.Repository;
import java.util.Optional;

public interface PatientDao extends Repository<Patient, Integer> {
    Optional<Patient> findByPhone(String phone) throws ClinicException;
}
