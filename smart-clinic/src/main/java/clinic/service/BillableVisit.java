package clinic.service;

import clinic.model.*;
import clinic.util.FeePolicy;

/** One billable consultation; implements the Billable interface (Lecture 1). */
public class BillableVisit implements Billable {
    private final Doctor doctor; private final Patient patient; private final Appointment appt;
    public BillableVisit(Doctor d, Patient p, Appointment a) { doctor = d; patient = p; appt = a; }
    @Override public double calculateFee(FeePolicy... policies) {
        double fee = doctor.getFee();
        for (FeePolicy fp : policies) fee = fp.apply(fee, patient, appt);
        return Math.max(0, Math.round(fee * 100.0) / 100.0);
    }
}
