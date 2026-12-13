package clinic.exception;

import java.sql.SQLException;

/** Wraps SQLException so upper layers never import java.sql (Lecture 4 propagation). */
public class DataAccessException extends ClinicException {
    private final boolean constraint;
    public DataAccessException(String msg) { super(msg); this.constraint = false; }
    public DataAccessException(String msg, Throwable cause) {
        super(msg, cause);
        boolean c = false;
        for (Throwable t = cause; t != null && !c; t = t.getCause()) {
            if (t instanceof java.sql.SQLIntegrityConstraintViolationException) c = true;
            String m = t.getMessage();
            if (t instanceof SQLException && m != null) {
                String l = m.toLowerCase();
                if (l.contains("unique constraint") || l.contains("duplicate entry") || l.contains("constraint failed")) c = true;
            }
        }
        this.constraint = c;
    }
    /** Simulates a UNIQUE violation for in-memory storage. */
    public static DataAccessException duplicate(String msg) {
        return new DataAccessException(msg, new java.sql.SQLIntegrityConstraintViolationException("Duplicate entry"));
    }
    /** True when the failure was a UNIQUE / integrity violation (e.g. double booking). */
    public boolean isConstraintViolation() { return constraint; }
}
