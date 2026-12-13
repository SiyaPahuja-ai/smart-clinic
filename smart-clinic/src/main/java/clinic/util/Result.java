package clinic.util;

/** Generic success-or-error holder for UI-friendly returns (Lecture 24). */
public final class Result<T> {
    private final T value; private final String error;
    private Result(T v, String e) { value = v; error = e; }
    public static <T> Result<T> ok(T v) { return new Result<>(v, null); }
    public static <T> Result<T> fail(String e) { return new Result<>(null, e); }
    public boolean isOk() { return error == null; }
    public T get() { return value; }
    public String error() { return error; }
}
