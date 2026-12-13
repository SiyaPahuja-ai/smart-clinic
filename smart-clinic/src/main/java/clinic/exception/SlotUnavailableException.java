package clinic.exception;

import clinic.model.Doctor;
import java.time.LocalDateTime;
import java.util.List;

/** Slot already taken; carries the nearest free alternatives. */
public class SlotUnavailableException extends ClinicException {
    private final transient List<LocalDateTime> alternatives;
    public SlotUnavailableException(Doctor d, LocalDateTime slot, List<LocalDateTime> alternatives) {
        super("Slot " + slot.toLocalTime() + " with " + d.getName() + " is not available"
              + (alternatives.isEmpty() ? "" : ". Nearest free: " + alternatives.stream()
                    .map(t -> t.toLocalTime().toString()).reduce((a, b) -> a + ", " + b).orElse("")));
        this.alternatives = alternatives;
    }
    public List<LocalDateTime> getAlternatives() { return alternatives; }
}
