package clinic.model;

public enum AppointmentStatus {
    SCHEDULED, CHECKED_IN, IN_CONSULTATION, COMPLETED, CANCELLED, NO_SHOW, RESCHEDULED;

    /** Only forward transitions are legal; COMPLETED, CANCELLED, NO_SHOW, RESCHEDULED are terminal. */
    public boolean canMoveTo(AppointmentStatus next) {
        switch (this) {
            case SCHEDULED:       return next == CHECKED_IN || next == CANCELLED || next == NO_SHOW || next == RESCHEDULED;
            case CHECKED_IN:      return next == IN_CONSULTATION || next == NO_SHOW;
            case IN_CONSULTATION: return next == COMPLETED;
            default:              return false;
        }
    }
}
