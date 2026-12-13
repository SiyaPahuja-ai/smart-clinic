package clinic.model;

public enum Priority {
    EMERGENCY(0), SENIOR(1), APPOINTMENT(2), WALK_IN(3);
    private final int rank;
    Priority(int rank) { this.rank = rank; }
    public int rank() { return rank; }
    /** One level more urgent; never goes above EMERGENCY. */
    public Priority promote() { return rank == 0 ? this : values()[rank - 1]; }
    public static Priority fromRank(int r) { return values()[Math.max(0, Math.min(3, r))]; }
}
