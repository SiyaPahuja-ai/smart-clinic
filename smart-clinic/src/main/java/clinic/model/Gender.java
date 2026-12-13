package clinic.model;

public enum Gender {
    M("Male"), F("Female"), O("Other");
    private final String label;
    Gender(String label) { this.label = label; }
    @Override public String toString() { return label; }
    /** Accepts M/F/O or full words (any case); returns null when unknown. */
    public static Gender parse(String s) {
        if (s == null || s.isBlank()) return null;
        switch (Character.toUpperCase(s.trim().charAt(0))) {
            case 'M': return M;
            case 'F': return F;
            case 'O': return O;
            default:  return null;
        }
    }
}
