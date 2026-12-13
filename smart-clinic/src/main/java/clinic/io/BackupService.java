package clinic.io;

import clinic.exception.ClinicException;
import clinic.util.TimeUtil;
import java.io.*;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;

/** E4: byte-for-byte backup (FileInputStream/FileOutputStream, 8 KB buffer) with rotation. */
public class BackupService {
    private final PatientCsvService csv; private final AppConfig cfg;
    private final File dir = new File("backups");
    private volatile LocalDateTime lastBackup;

    public BackupService(PatientCsvService csv, AppConfig cfg) { this.csv = csv; this.cfg = cfg; }
    public LocalDateTime lastBackup() { return lastBackup; }

    public static void backup(File src, File dst) throws IOException {
        try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
    }
    /** Writes patients.csv, byte-copies it (and the log) into backups/, keeps only the newest N of each. */
    public File snapshot() throws ClinicException {
        try {
            dir.mkdirs();
            File live = new File("patients.csv");
            csv.exportPatients(live);
            String stamp = LocalDateTime.now().format(TimeUtil.STAMP);
            File dst = new File(dir, "clinic_" + stamp + ".csv");
            backup(live, dst);
            File log = FileLogger.get().file();
            if (log.exists()) backup(log, new File(dir, "clinicLog_" + stamp + ".log"));
            rotate("clinic_", cfg.backupKeep()); rotate("clinicLog_", cfg.backupKeep());
            lastBackup = LocalDateTime.now();
            return dst;
        } catch (IOException e) { throw new ClinicException("Backup failed: " + e.getMessage(), e); }
    }
    /** Delete the oldest files beyond {@code keep} (File.listFiles + Comparator by lastModified). */
    void rotate(String prefix, int keep) {
        File[] files = dir.listFiles((d, name) -> name.startsWith(prefix));
        if (files == null || files.length <= keep) return;
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).thenComparing(File::getName));
        for (int i = 0; i < files.length - keep; i++) files[i].delete();
    }
}
