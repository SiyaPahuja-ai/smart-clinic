package clinic.repository;

/** Anything stored in a generic repository must expose its id (bounded type, Lecture 24). */
public interface Identifiable<ID> { ID getId(); }
