package clinic.service;

import clinic.dao.UserDao;
import clinic.exception.ClinicException;
import clinic.exception.DataAccessException;
import clinic.exception.ValidationException;
import clinic.model.Role;
import clinic.model.User;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.*;

/** E6: SHA-256(salt + password) hashing, three-strikes lockout, default admin on first run. */
public class AuthService {
    private final UserDao dao;
    private final Map<String, Integer> failures = new HashMap<>();
    private final Map<String, Long> lockedUntil = new HashMap<>();
    private int lockSeconds = 30;
    private static final SecureRandom RNG = new SecureRandom();

    public AuthService(UserDao dao) { this.dao = dao; }
    public void setLockSeconds(int s) { this.lockSeconds = s; }

    public static String newSalt() { byte[] b = new byte[16]; RNG.nextBytes(b); return String.format("%032x", new BigInteger(1, b)); }
    public static String hash(String salt, char[] password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest((salt + new String(password)).getBytes(StandardCharsets.UTF_8));
            return String.format("%064x", new BigInteger(1, d));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public synchronized User login(String username, char[] password) throws ClinicException {
        try {
            String key = username == null ? "" : username.trim().toLowerCase();
            Long until = lockedUntil.get(key);
            if (until != null && System.currentTimeMillis() < until)
                throw new ClinicException("Too many failed attempts. Try again in " + ((until - System.currentTimeMillis()) / 1000 + 1) + " s");
            Optional<User> u = dao.findByUsername(key);
            if (u.isEmpty() || !u.get().getPasswordHash().equals(hash(u.get().getSalt(), password))) {
                int n = failures.merge(key, 1, Integer::sum);
                if (n >= 3) { lockedUntil.put(key, System.currentTimeMillis() + lockSeconds * 1000L); failures.remove(key); }
                throw new ClinicException("Invalid username or password");
            }
            failures.remove(key); lockedUntil.remove(key);
            return u.get();
        } finally { Arrays.fill(password, '\0'); }                    // never keep passwords around
    }
    public synchronized User createUser(String username, char[] password, Role role, Integer doctorId, boolean mustChange) throws ClinicException {
        try {
            if (username == null || !username.trim().matches("[A-Za-z0-9_.]{3,30}")) throw new ValidationException("username", "3-30 letters/digits");
            if (password.length < 6) throw new ValidationException("password", "at least 6 characters");
            if (role == Role.DOCTOR && doctorId == null) throw new ValidationException("doctor", "link a doctor to a DOCTOR account");
            String salt = newSalt();
            User u = new User(0, username.trim().toLowerCase(), hash(salt, password), salt, role);
            u.setDoctorId(role == Role.DOCTOR ? doctorId : null); u.setMustChange(mustChange);
            try { dao.save(u); }
            catch (DataAccessException e) { throw e.isConstraintViolation() ? new ValidationException("username", "already exists") : e; }
            return u;
        } finally { Arrays.fill(password, '\0'); }
    }
    public synchronized void changePassword(User u, char[] newPassword) throws ClinicException {
        try {
            if (newPassword.length < 6) throw new ValidationException("password", "at least 6 characters");
            String salt = newSalt();
            u.setCredentials(hash(salt, newPassword), salt); u.setMustChange(false);
            dao.save(u);
        } finally { Arrays.fill(newPassword, '\0'); }
    }
    public List<User> list() throws ClinicException { return dao.findAll(); }
    /** First run: admin / admin123, forced to change at first login. */
    public void ensureDefaultAdmin() throws ClinicException {
        if (dao.findByUsername("admin").isEmpty()) createUser("admin", "admin123".toCharArray(), Role.ADMIN, null, true);
    }
}
