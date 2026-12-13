package clinic.util;

import clinic.model.Appointment;
import clinic.model.Patient;

@FunctionalInterface
public interface FeePolicy { double apply(double fee, Patient p, Appointment a); }
