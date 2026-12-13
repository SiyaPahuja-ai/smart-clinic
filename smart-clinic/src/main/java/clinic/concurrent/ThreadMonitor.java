package clinic.concurrent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registry of engine threads; the System Monitor polls Thread.getState() (Lectures 11-12). */
public class ThreadMonitor {
    private final Map<String, Thread> threads = new LinkedHashMap<>();
    public synchronized void register(Thread t) { threads.put(t.getName(), t); }
    public synchronized void unregister(Thread t) { threads.remove(t.getName()); }
    public synchronized void clearTerminated() { threads.values().removeIf(t -> t.getState() == Thread.State.TERMINATED); }

    /** Rows: name, type, state, priority. */
    public List<String[]> snapshot() {
        List<String[]> rows = new ArrayList<>();
        for (Thread t : Thread.getAllStackTraces().keySet())
            if (t.getName().startsWith("AWT-EventQueue")) rows.add(new String[]{"Swing EDT", "user", t.getState().name(), String.valueOf(t.getPriority())});
        synchronized (this) {
            for (Thread t : threads.values())
                rows.add(new String[]{t.getName(), t.isDaemon() ? "daemon" : "user", t.getState().name(), String.valueOf(t.getPriority())});
        }
        return rows;
    }
    public synchronized String stateOf(String name) {
        Thread t = threads.get(name);
        return t == null ? "-" : t.getState().name();
    }
}
