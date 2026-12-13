package clinic.util;

import clinic.exception.ValidationException;
import clinic.model.Doctor;
import clinic.model.Patient;
import java.time.Duration;
import java.util.Set;

/** Composable lambda validators (Lectures 21-22, 24). */
public final class Validators {
    private Validators() {}
    private static final Set<String> BLOOD = Set.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");

    public static final Validator<Patient> NAME_OK = p -> {
        if (p.getName() == null || p.getName().isBlank()) throw new ValidationException("name", "required");
        if (p.getName().length() > 80) throw new ValidationException("name", "max 80 characters");
    };
    public static final Validator<Patient> AGE_OK = p -> {
        if (p.getAge() < 0 || p.getAge() > 120) throw new ValidationException("age", "0-120 only");
    };
    public static final Validator<Patient> PHONE_OK = p -> {
        if (p.getPhone() == null || !p.getPhone().matches("[6-9]\\d{9}"))
            throw new ValidationException("phone", "10 digits starting with 6-9");
    };
    public static final Validator<Patient> BLOOD_OK = p -> {
        String b = p.getBloodGroup();
        if (b != null && !b.isEmpty() && !BLOOD.contains(b)) throw new ValidationException("bloodGroup", "unknown group " + b);
    };
    /** Default composition (default method and()). */
    public static Validator<Patient> patient() { return NAME_OK.and(AGE_OK).and(PHONE_OK).and(BLOOD_OK); }

    public static void doctor(Doctor d) throws ValidationException {
        if (d.getName() == null || d.getName().isBlank()) throw new ValidationException("name", "required");
        if (d.getCode() == null || !d.getCode().matches("[A-Z]{2,5}")) throw new ValidationException("code", "2-5 capital letters");
        if (d.getSpecialization() == null || d.getSpecialization().isBlank()) throw new ValidationException("specialization", "required");
        if (d.getFee() < 0) throw new ValidationException("fee", "cannot be negative");
        if (!d.getShiftEnd().isAfter(d.getShiftStart())) throw new ValidationException("shift", "end must be after start");
        if (d.getSlotMinutes() < 5 || d.getSlotMinutes() > 120) throw new ValidationException("slotMinutes", "5-120");
        long shift = Duration.between(d.getShiftStart(), d.getShiftEnd()).toMinutes();
        if (shift % d.getSlotMinutes() != 0) throw new ValidationException("slotMinutes", "must divide the shift length (" + shift + " min)");
    }
    public static Validator<String> required(String field) {
        return s -> { if (s == null || s.isBlank()) throw new ValidationException(field, "required"); };
    }
    public static Validator<String> maxLen(String field, int n) {
        return s -> { if (s != null && s.length() > n) throw new ValidationException(field, "max " + n + " characters"); };
    }
}
