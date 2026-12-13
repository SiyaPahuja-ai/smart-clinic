package clinic.util;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Date;

public final class TimeUtil {
    private TimeUtil() {}
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");
    public static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm");

    public static String time(LocalDateTime t) { return t == null ? "--" : t.format(TIME); }
    public static String dateTime(LocalDateTime t) { return t == null ? "--" : t.format(DATE_TIME); }
    public static Date toDate(LocalDate d) { return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant()); }
    public static LocalDate toLocalDate(Date d) { return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); }
    public static Date toDate(LocalTime t) { return Date.from(LocalDate.now().atTime(t).atZone(ZoneId.systemDefault()).toInstant()); }
    public static LocalTime toLocalTime(Date d) { return d.toInstant().atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0); }
}
