package clinic.io;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Loads config.properties with FileInputStream + Properties (Lecture 25). Missing file -> defaults. */
public class AppConfig {
    private final Properties props = new Properties();

    public AppConfig() {}
    public AppConfig(String path) {
        try (InputStream in = new FileInputStream(path)) { props.load(in); }
        catch (IOException e) { System.err.println("config: " + path + " not readable, using defaults (" + e.getMessage() + ")"); }
    }
    public Properties props() { return props; }
    public AppConfig set(String k, String v) { props.setProperty(k, v); return this; }
    public String get(String k, String def) { return props.getProperty(k, def).trim(); }
    public int getInt(String k, int def) {
        try { return Integer.parseInt(props.getProperty(k, String.valueOf(def)).trim()); } catch (NumberFormatException e) { return def; }
    }
    public boolean getBool(String k, boolean def) { return Boolean.parseBoolean(props.getProperty(k, String.valueOf(def)).trim()); }

    public int agingMinutes() { return getInt("queue.agingMinutes", 30); }
    public int lateArrivalMinutes() { return getInt("queue.lateArrivalMinutes", 15); }
    public boolean enforceShift() { return getBool("queue.enforceShift", false); }
    public int defaultConsultMinutes() { return getInt("queue.defaultConsultMinutes", 10); }
    public int backupIntervalMinutes() { return getInt("backup.intervalMinutes", 5); }
    public int backupKeep() { return getInt("backup.keep", 7); }
}
