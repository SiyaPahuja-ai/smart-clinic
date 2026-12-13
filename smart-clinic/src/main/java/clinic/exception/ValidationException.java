package clinic.exception;

/** Bad user input; carries the field name so the UI can highlight it. */
public class ValidationException extends ClinicException {
    private final String field;
    public ValidationException(String field, String msg) { super(field + ": " + msg); this.field = field; }
    public String getField() { return field; }
}
