package clinic.ui;

import clinic.util.TimeUtil;
import java.time.LocalTime;
import java.util.Calendar;
import java.util.Date;
import javax.swing.*;

public class TimeField extends JSpinner {
    public TimeField(LocalTime initial) {
        super(new SpinnerDateModel(TimeUtil.toDate(initial), null, null, Calendar.MINUTE));
        setEditor(new JSpinner.DateEditor(this, "HH:mm"));
    }
    public LocalTime getTime() { return TimeUtil.toLocalTime((Date) getValue()); }
    public void setTime(LocalTime t) { setValue(TimeUtil.toDate(t)); }
}
