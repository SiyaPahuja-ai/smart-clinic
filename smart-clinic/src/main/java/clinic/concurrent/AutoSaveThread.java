package clinic.concurrent;

import clinic.exception.ClinicException;
import clinic.io.BackupService;
import clinic.io.FileLogger;

/** Daemon: periodic CSV snapshot + byte-copy of the log. Shows TIMED_WAITING in the monitor. */
public class AutoSaveThread extends Thread {
    private final BackupService backup; private final long intervalMs;
    private volatile boolean running = true;
    public AutoSaveThread(BackupService backup, long intervalMs) {
        this.backup = backup; this.intervalMs = intervalMs; setDaemon(true); setName("autosave");
    }
    public void shutdown() { running = false; interrupt(); }
    @Override public void run() {
        while (running) {
            try {
                Thread.sleep(intervalMs);
                backup.snapshot();
            } catch (InterruptedException e) { break; }
            catch (ClinicException e) { FileLogger.get().error("autosave failed", e); }
        }
    }
}
