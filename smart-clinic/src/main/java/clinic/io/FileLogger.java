package clinic.io;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Appends timestamped lines to logs/clinic.log; synchronized so threads never interleave lines. */
public final class FileLogger {
    private static final FileLogger INSTANCE = new FileLogger("logs/clinic.log");
    public static FileLogger get() { return INSTANCE; }

    private final File file;
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public FileLogger(String path) {
        file = new File(path);
        File dir = file.getAbsoluteFile().getParentFile();
        if (dir != null) dir.mkdirs();
    }
    public File file() { return file; }
    public void info(String m) { write("INFO ", m); }
    public void warn(String m) { write("WARN ", m); }
    public void error(String m) { write("ERROR", m); }
    public void error(String m, Throwable t) { write("ERROR", m + " :: " + t); }

    public synchronized void write(String level, String msg) {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8)) {   // append mode
            w.write(LocalDateTime.now().format(F) + " [" + level + "] [" + Thread.currentThread().getName() + "] " + msg + System.lineSeparator());
        } catch (IOException e) { System.err.println("log failed: " + e.getMessage()); }
    }
    /** Last n lines (for the System Monitor log tail). */
    public synchronized List<String> tail(int n) {
        Deque<String> d = new ArrayDeque<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) { d.addLast(line); if (d.size() > n) d.removeFirst(); }
        } catch (IOException e) { /* no log yet */ }
        return new ArrayList<>(d);
    }
}
