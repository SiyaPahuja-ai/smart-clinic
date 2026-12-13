package clinic.service;

/** Observer: screens register to be told when a doctor's queue changes. */
public interface QueueListener { void onQueueChanged(int doctorId); }
