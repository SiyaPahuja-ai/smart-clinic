package clinic.model;

import clinic.util.FeePolicy;

public interface Billable { double calculateFee(FeePolicy... policies); }
