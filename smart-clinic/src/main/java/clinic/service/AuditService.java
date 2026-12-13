package clinic.service;

import clinic.dao.UserDao;
import clinic.exception.DataAccessException;
import clinic.io.FileLogger;
import java.util.function.Supplier;

/** Every state-changing service call writes who did what (audit_log table + log file). */
public class AuditService {
    private final UserDao dao; private final Supplier<String> actor;
    public AuditService(UserDao dao, Supplier<String> actor) { this.dao = dao; this.actor = actor; }
    public void log(String action, String entity, int id) {
        String who = actor.get();
        FileLogger.get().info("AUDIT " + who + " " + action + " " + entity + "#" + id);
        try { dao.audit(who, action, entity, id); } catch (DataAccessException e) { FileLogger.get().error("audit failed", e); }
    }
}
