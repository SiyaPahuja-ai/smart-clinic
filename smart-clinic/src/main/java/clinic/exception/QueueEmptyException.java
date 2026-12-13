package clinic.exception;

public class QueueEmptyException extends ClinicException {
    public QueueEmptyException(int doctorId) { super("No patients waiting"); }
}
