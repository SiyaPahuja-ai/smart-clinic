package clinic.util;

import clinic.model.Billable;
import clinic.model.Person;
import java.util.List;

/** Small generic helpers: bounded types and wildcards (Lecture 24). */
public final class GenericUtil {
    private GenericUtil() {}
    public static <T extends Comparable<T>> T maxOf(List<T> list) {
        T best = null;
        for (T t : list) if (best == null || t.compareTo(best) > 0) best = t;
        return best;
    }
    /** ? extends = we only READ from the list. */
    public static String describeAll(List<? extends Person> people) {
        StringBuilder sb = new StringBuilder();
        for (Person p : people) sb.append(p).append('\n');
        return sb.toString();
    }
    public static double totalFee(List<? extends Billable> items, FeePolicy... policies) {
        double sum = 0;
        for (Billable b : items) sum += b.calculateFee(policies);
        return sum;
    }
    /** ? super = we only WRITE into the list. */
    public static void fill(List<? super Integer> out, int n) { for (int i = 1; i <= n; i++) out.add(i); }
}
