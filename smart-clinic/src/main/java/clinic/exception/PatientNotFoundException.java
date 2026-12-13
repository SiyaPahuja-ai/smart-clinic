package clinic.exception;

public class PatientNotFoundException extends ClinicException {
    public PatientNotFoundException(String what) { super("Patient not found: " + what); }
}
