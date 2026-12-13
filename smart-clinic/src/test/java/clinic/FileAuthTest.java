package clinic;

import clinic.exception.*;
import clinic.io.*;
import clinic.model.Role;
import clinic.model.User;
import clinic.service.AuthService;
import java.io.File;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FileAuthTest {
    @Test void t17_csvImportThreeGoodTwoBad() throws Exception {
        Fixture f = new Fixture();
        Path dir = Files.createTempDirectory("clinic");
        Path in = dir.resolve("p.csv");
        Files.write(in, List.of("name,age,gender,phone,address",
            "Asha Rani,34,F,9812345670,Phase 3",
            "Bad Phone,40,M,12345,Sector 9",
            "Cara Dev,29,F,9812345671,",
            "No Age,abc,M,9812345672,x",
            "Dev Anand,51,M,9812345673,Mohali"));
        f.ctx.csv.setRejectsFile(dir.resolve("rejects.csv").toFile());
        PatientCsvService.ImportResult r = f.ctx.csv.importPatients(in.toFile());
        assertEquals(3, r.imported);
        assertEquals(2, r.rejects.size());
        List<String> lines = Files.readAllLines(dir.resolve("rejects.csv"));
        assertEquals(3, lines.size());
        assertTrue(lines.get(1).startsWith("3,") && lines.get(1).contains("phone"));
        assertTrue(lines.get(2).startsWith("5,"));
    }
    @Test void t18_missingFileGivesFriendlyException() throws Exception {
        Fixture f = new Fixture();
        ClinicException e = assertThrows(ClinicException.class, () -> f.ctx.csv.importPatients(new File("/no/such/file.csv")));
        assertTrue(e.getMessage().contains("file.csv"));
    }
    @Test void exportAndBackupCopiesBytesExactly() throws Exception {
        Fixture f = new Fixture();
        Path dir = Files.createTempDirectory("clinic");
        File out = dir.resolve("export.csv").toFile();
        assertEquals(6, f.ctx.csv.exportPatients(out));
        File copy = dir.resolve("copy.csv").toFile();
        BackupService.backup(out, copy);
        assertArrayEquals(Files.readAllBytes(out.toPath()), Files.readAllBytes(copy.toPath()));
        assertEquals(out.length(), copy.length());
    }
    @Test void backupRotationKeepsLastN() throws Exception {
        Fixture f = new Fixture();
        File dir = new File("backups"); dir.mkdirs();
        for (int i = 0; i < 12; i++) { File x = new File(dir, "clinic_old" + i + ".csv"); Files.writeString(x.toPath(), "x"); x.setLastModified(1_000_000L + i * 1000L); }
        f.ctx.backup.snapshot();
        File[] left = dir.listFiles((d, n) -> n.startsWith("clinic_") && n.endsWith(".csv"));
        assertEquals(f.ctx.config.backupKeep(), left.length);
        assertNotNull(f.ctx.backup.lastBackup());
    }
    @Test void reportFilesWritten() throws Exception {
        Fixture f = new Fixture();
        var rep = f.ctx.reports.build(java.time.LocalDate.now(), null);
        assertTrue(f.ctx.reportWriter.writeText(rep).exists());
        assertTrue(f.ctx.reportWriter.writeCsv(rep).exists());
    }
    @Test void loggerAppendsAndTails() {
        FileLogger.get().info("unit-test-line-xyz");
        assertTrue(FileLogger.get().tail(20).stream().anyMatch(s -> s.contains("unit-test-line-xyz")));
    }
    @Test void configLoadsPropertiesWithDefaults() {
        AppConfig c = new AppConfig("/definitely/missing.properties");
        assertEquals(30, c.agingMinutes()); assertEquals(7, c.backupKeep());
        assertEquals(5, c.set("x", "5").getInt("x", 1)); assertEquals(1, c.set("y", "nope").getInt("y", 1));
    }
    // ---------------- auth ----------------
    @Test void loginHashingAndRoles() throws Exception {
        Fixture f = new Fixture();
        User admin = f.ctx.auth.login("admin", "admin123".toCharArray());
        assertTrue(admin.isMustChange()); assertEquals(Role.ADMIN, admin.getRole());
        f.ctx.auth.createUser("riya", "secret1".toCharArray(), Role.RECEPTIONIST, null, false);
        assertEquals(Role.RECEPTIONIST, f.ctx.auth.login("RIYA", "secret1".toCharArray()).getRole());
        assertThrows(ClinicException.class, () -> f.ctx.auth.login("riya", "wrong".toCharArray()));
        assertNotEquals(AuthService.hash("salt1", "pw".toCharArray()), AuthService.hash("salt2", "pw".toCharArray()));
        assertEquals(64, AuthService.hash("s", "p".toCharArray()).length());
        assertTrue(Role.RECEPTIONIST.allowedScreens().size() < Role.ADMIN.allowedScreens().size());
        assertFalse(Role.DOCTOR.allowedScreens().containsKey("admin"));
    }
    @Test void threeWrongPasswordsLockLogin() throws Exception {
        Fixture f = new Fixture();
        for (int i = 0; i < 3; i++) assertThrows(ClinicException.class, () -> f.ctx.auth.login("admin", "nope".toCharArray()));
        ClinicException e = assertThrows(ClinicException.class, () -> f.ctx.auth.login("admin", "admin123".toCharArray()));
        assertTrue(e.getMessage().contains("Too many"));
    }
    @Test void passwordChangeAndValidation() throws Exception {
        Fixture f = new Fixture();
        User u = f.ctx.auth.login("admin", "admin123".toCharArray());
        assertThrows(ValidationException.class, () -> f.ctx.auth.changePassword(u, "abc".toCharArray()));
        f.ctx.auth.changePassword(u, "brandNew1".toCharArray());
        assertFalse(f.ctx.auth.login("admin", "brandNew1".toCharArray()).isMustChange());
        assertThrows(ValidationException.class, () -> f.ctx.auth.createUser("doc1", "secret1".toCharArray(), Role.DOCTOR, null, false));
        f.ctx.auth.createUser("dup_user", "secret1".toCharArray(), Role.ADMIN, null, false);
        assertThrows(ValidationException.class, () -> f.ctx.auth.createUser("dup_user", "secret1".toCharArray(), Role.ADMIN, null, false));
    }
}
