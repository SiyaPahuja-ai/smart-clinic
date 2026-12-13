package clinic.util;

import clinic.exception.ValidationException;

/** Functional interface (Lectures 21-22) with a default composition method. */
@FunctionalInterface
public interface Validator<T> {
    void validate(T t) throws ValidationException;
    default Validator<T> and(Validator<T> next) {
        return t -> { validate(t); next.validate(t); };
    }
}
