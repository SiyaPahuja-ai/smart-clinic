package clinic.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Thread-safe list of reminders/alerts shown on the dashboard. */
public class NotificationCenter {
    private final List<String> items = new ArrayList<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    public void add(String msg) {
        synchronized (items) {
            items.add(0, LocalDateTime.now().toLocalTime().withNano(0) + "  " + msg);
            while (items.size() > 50) items.remove(items.size() - 1);
        }
        listeners.forEach(Runnable::run);
    }
    public List<String> recent() { synchronized (items) { return new ArrayList<>(items); } }
    public void addListener(Runnable r) { listeners.add(r); }
}
