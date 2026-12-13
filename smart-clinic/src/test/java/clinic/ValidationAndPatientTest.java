package clinic;

import clinic.exception.*;
import clinic.model.Gender;
import clinic.service.PatientForm;
import clinic.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ValidationAndPatientTest {
    @Test void t01_badPhoneIsRejected() throws Exception {
        Fixture f = new Fixture();
        ValidationException e = assertThrows(ValidationException.class,
            () -> f.ctx.patients.register(new PatientForm("Anita", 30, Gender.F, "12345", "", "")));
        assertEquals("phone", e.getField());
    }
    @Test void t01b_otherFieldsRejected() throws Exception {
        Fixture f = new Fixture();
        assertEquals("age", assertThrows(ValidationException.class, () -> f.ctx.patients.register(new PatientForm("A", 150, Gender.F, "9876500001", "", ""))).getField());
        assertEquals("name", assertThrows(ValidationException.class, () -> f.ctx.patients.register(new PatientForm("  ", 20, Gender.F, "9876500002", "", ""))).getField());
        assertEquals("bloodGroup", assertThrows(ValidationException.class, () -> f.ctx.patients.register(new PatientForm("Z", 20, Gender.F, "9876500003", "", "Q+"))).getField());
    }
    @Test void t02_duplicatePhoneRejected() throws Exception {
        Fixture f = new Fixture();
        f.ctx.patients.register(new PatientForm("Anita", 30, Gender.F, "9876543210", "", ""));
        assertThrows(ValidationException.class, () -> f.ctx.patients.register(new PatientForm("Other", 31, Gender.F, "+91 98765-43210", "", "")));
    }
    @Test void titleCaseAndPhoneNormalisation() {
        assertEquals("Anita Sharma", TextUtil.titleCase(" aNiTa   sharMA "));
        assertEquals("9876543210", TextUtil.normalisePhone("+91 98765 43210"));
        assertEquals("9876543210", TextUtil.normalisePhone("09876543210"));
    }
    @Test void registerNormalisesAndLookupWorks() throws Exception {
        Fixture f = new Fixture();
        var p = f.ctx.patients.register(new PatientForm("  rAVI  kumar ", 41, Gender.M, "98 7654 3211", "  Sec  70 ", "o+"));
        assertEquals("Ravi Kumar", p.getName());
        assertEquals("O+", p.getBloodGroup());
        assertEquals(p, f.ctx.patients.findByPhone("9876543211"));
        assertThrows(PatientNotFoundException.class, () -> f.ctx.patients.findByPhone("9000000000"));
    }
    @Test void updateChangesPhoneIndex() throws Exception {
        Fixture f = new Fixture();
        var p = f.p[0];
        f.ctx.patients.update(p.getId(), new PatientForm("New Name", 33, Gender.F, "9111111111", "", ""));
        assertEquals("New Name", f.ctx.patients.findByPhone("9111111111").getName());
        assertEquals(1, f.ctx.patients.search("new name").size());
    }
    @Test void validatorsCompose() {
        Validator<String> v = Validators.required("x").and(Validators.maxLen("x", 3));
        assertThrows(ValidationException.class, () -> v.validate(""));
        assertThrows(ValidationException.class, () -> v.validate("abcd"));
    }
}
