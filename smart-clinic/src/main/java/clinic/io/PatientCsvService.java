package clinic.io;

import clinic.dao.AppointmentDao;
import clinic.exception.*;
import clinic.model.*;
import clinic.service.DoctorService;
import clinic.service.PatientForm;
import clinic.service.PatientService;
import clinic.util.TextUtil;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/** E4: CSV import with reject report, and CSV export (Lectures 25-27). */
public class PatientCsvService {
    public static final class ImportResult {
        public final int imported; public final List<String> rejects; public final File rejectsFile;
        ImportResult(int i, List<String> r, File f) { imported = i; rejects = r; rejectsFile = f; }
    }
    private final PatientService patients; private final AppointmentDao appts; private final DoctorService doctors;
    private File rejectsFile = new File("rejects.csv");

    public PatientCsvService(PatientService p, AppointmentDao a, DoctorService d) { patients = p; appts = a; doctors = d; }
    public void setRejectsFile(File f) { rejectsFile = f; }

    /** Expected header: name,age,gender,phone,address. Good rows are saved; bad rows go to rejects.csv with a reason. */
    public ImportResult importPatients(File file) throws ClinicException {
        List<String> rejects = new ArrayList<>();
        int ok = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            br.readLine();                                   // skip header
            String line; int row = 1;                        // process line by line: never read the whole file
            while ((line = br.readLine()) != null) {
                row++;
                if (line.isBlank()) continue;
                StringTokenizer st = new StringTokenizer(line, ",");
                try {
                    if (st.countTokens() < 4) throw new NoSuchElementException("expected at least 4 columns");
                    String name = st.nextToken().trim();
                    int age = Integer.parseInt(st.nextToken().trim());
                    Gender g = Gender.parse(st.nextToken());
                    if (g == null) throw new ValidationException("gender", "use M, F or O");
                    String phone = st.nextToken().trim();
                    String address = st.hasMoreTokens() ? st.nextToken().trim() : "";
                    patients.register(new PatientForm(name, age, g, phone, address, ""));
                    ok++;
                } catch (NoSuchElementException | NumberFormatException | ValidationException | DataAccessException e) {   // multi-catch
                    rejects.add(row + "," + TextUtil.csv(line) + "," + TextUtil.csv(e.getMessage()));
                } catch (ClinicException e) {
                    rejects.add(row + "," + TextUtil.csv(line) + "," + TextUtil.csv(e.getMessage()));
                }
            }
        } catch (IOException e) {
            throw new ClinicException("Cannot read " + file.getName() + ": " + e.getMessage(), e);
        }
        writeRejects(rejects);
        return new ImportResult(ok, rejects, rejectsFile);
    }
    private void writeRejects(List<String> rejects) throws ClinicException {
        if (rejects.isEmpty()) return;
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(rejectsFile), StandardCharsets.UTF_8))) {
            w.write("row,line,reason"); w.newLine();
            for (String r : rejects) { w.write(r); w.newLine(); }
        } catch (IOException e) { throw new ClinicException("Cannot write rejects file", e); }
    }
    public int exportPatients(File out) throws ClinicException {
        List<Patient> list = patients.all();
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(out), StandardCharsets.UTF_8))) {
            w.write("name,age,gender,phone,address"); w.newLine();
            for (Patient p : list) {
                w.write(TextUtil.csv(p.getName()) + "," + p.getAge() + "," + p.getGender().name() + "," + p.getPhone() + "," + TextUtil.csv(p.getAddress()));
                w.newLine();
            }
        } catch (IOException e) { throw new ClinicException("Cannot write " + out.getName() + ": " + e.getMessage(), e); }
        return list.size();
    }
    public int exportAppointments(File out, LocalDate from, LocalDate to) throws ClinicException {
        int n = 0;
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(out), StandardCharsets.UTF_8))) {
            w.write("id,date,patient_id,patient,doctor,slot,status,priority,token,wait_min"); w.newLine();
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                for (Appointment a : appts.findByDate(d)) {
                    Doctor doc = doctors.find(a.getDoctorId());
                    String pname; try { pname = patients.get(a.getPatientId()).getName(); } catch (ClinicException e) { pname = "?"; }
                    w.write(a.getId() + "," + d + "," + a.getPatientId() + "," + TextUtil.csv(pname) + "," + TextUtil.csv(doc == null ? "?" : doc.getName())
                            + "," + (a.getSlotStart() == null ? "walk-in" : a.getSlotStart().toLocalTime()) + "," + a.getStatus() + ","
                            + a.getPriority() + "," + (a.getTokenNo() == null ? "" : a.getTokenNo()) + "," + a.waitMinutes());
                    w.newLine(); n++;
                }
            }
        } catch (IOException e) { throw new ClinicException("Cannot write " + out.getName() + ": " + e.getMessage(), e); }
        return n;
    }
}
