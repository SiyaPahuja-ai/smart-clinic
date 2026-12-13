package clinic.repository;

import clinic.exception.ClinicException;
import java.util.List;
import java.util.Optional;

/** One data-access contract for every entity (Lecture 24). save() inserts when the id is 0, otherwise updates. */
public interface Repository<T, ID> {
    void save(T item) throws ClinicException;
    Optional<T> findById(ID id) throws ClinicException;
    List<T> findAll() throws ClinicException;
    void delete(ID id) throws ClinicException;
}
