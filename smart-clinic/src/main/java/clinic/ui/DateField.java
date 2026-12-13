package clinic.ui;

import clinic.util.TimeUtil;
import java.time.LocalDate;
import java.util.Calendar;
import java.util.Date;
import javax.swing.*;
import javax.swing.event.ChangeListener;

/** Built-in date picker substitute: a JSpinner with a dd-MMM-yyyy editor (no extra library needed). */
public class DateField extends JSpinner {
    public DateField(LocalDate initial) {
        super(new SpinnerDateModel(TimeUtil.toDate(initial), null, null, Calendar.DAY_OF_MONTH));
        setEditor(new JSpinner.DateEditor(this, "dd-MMM-yyyy"));
    }
    public LocalDate getDate() { return TimeUtil.toLocalDate((Date) getValue()); }
    public void setDate(LocalDate d) { setValue(TimeUtil.toDate(d)); }
    public void onChange(Runnable r) { addChangeListener((ChangeListener) e -> r.run()); }
}
