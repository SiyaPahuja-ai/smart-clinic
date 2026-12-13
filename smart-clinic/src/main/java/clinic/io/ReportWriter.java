package clinic.io;

import clinic.exception.ClinicException;
import clinic.service.DailyReport;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

/** Writes report text/CSV with BufferedWriter (character streams). */
public class ReportWriter {
    private final File dir = new File("reports");
    public File writeText(DailyReport r) throws ClinicException { return write(r, "txt", r.toText()); }
    public File writeCsv(DailyReport r) throws ClinicException { return write(r, "csv", r.toCsv()); }
    private File write(DailyReport r, String ext, String body) throws ClinicException {
        dir.mkdirs();
        File f = new File(dir, "report_" + r.date.format(DateTimeFormatter.BASIC_ISO_DATE) + "." + ext);
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            w.write(body);
        } catch (IOException e) { throw new ClinicException("Cannot write report: " + e.getMessage(), e); }
        return f;
    }
}
