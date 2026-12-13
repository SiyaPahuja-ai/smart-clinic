package clinic.exception;

/** Base checked exception for every business-rule failure (Lectures 3-4). */
public class ClinicException extends Exception {
    public ClinicException(String msg) { super(msg); }
    public ClinicException(String msg, Throwable cause) { super(msg, cause); }
}
