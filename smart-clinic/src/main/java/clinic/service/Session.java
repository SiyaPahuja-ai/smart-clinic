package clinic.service;

import clinic.model.User;

public class Session {
    private volatile User user;
    public User user() { return user; }
    public void set(User u) { this.user = u; }
    public String username() { User u = user; return u == null ? "system" : u.getUsername(); }
}
