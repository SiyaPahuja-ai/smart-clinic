package clinic.model;

public class User {
    private int id;
    private final String username;
    private String passwordHash, salt;
    private final Role role;
    private Integer doctorId;          // link for DOCTOR accounts
    private boolean mustChange;

    public User(int id, String username, String passwordHash, String salt, Role role) {
        this.id = id; this.username = username; this.passwordHash = passwordHash; this.salt = salt; this.role = role;
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getSalt() { return salt; }
    public void setCredentials(String hash, String salt) { this.passwordHash = hash; this.salt = salt; }
    public Role getRole() { return role; }
    public Integer getDoctorId() { return doctorId; }
    public void setDoctorId(Integer d) { this.doctorId = d; }
    public boolean isMustChange() { return mustChange; }
    public void setMustChange(boolean m) { this.mustChange = m; }
    @Override public String toString() { return username + " (" + role + ")"; }
}
