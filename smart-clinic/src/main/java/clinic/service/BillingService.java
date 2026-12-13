package clinic.service;

import clinic.io.AppConfig;
import clinic.model.*;
import clinic.util.FeePolicy;
import clinic.util.TextUtil;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** E5: fee = base fee passed through swappable lambda policies, IN THIS ORDER (order matters). */
public class BillingService {
    public static final class NamedPolicy {
        public final String name; public final FeePolicy policy; public volatile boolean enabled;
        NamedPolicy(String name, FeePolicy policy, boolean enabled) { this.name = name; this.policy = policy; this.enabled = enabled; }
    }
    private final List<NamedPolicy> policies = new CopyOnWriteArrayList<>();

    public BillingService(AppConfig cfg) {
        policies.add(new NamedPolicy("Senior discount (20%)", (fee, p, a) -> p.getAge() >= 60 ? fee * 0.80 : fee, cfg.getBool("billing.senior", true)));
        policies.add(new NamedPolicy("Emergency surcharge (50%)", (fee, p, a) -> a.getPriority() == Priority.EMERGENCY ? fee * 1.50 : fee, cfg.getBool("billing.emergency", true)));
        policies.add(new NamedPolicy("Free follow-up (7 days)", (fee, p, a) -> p.hadVisitWithin(a.getDoctorId(), 7) ? 0.0 : fee, cfg.getBool("billing.followup", true)));
    }
    public List<NamedPolicy> policies() { return policies; }
    public void setEnabled(String name, boolean on) { for (NamedPolicy p : policies) if (p.name.equals(name)) p.enabled = on; }

    public double finalFee(Doctor d, Patient p, Appointment a) {
        FeePolicy[] active = policies.stream().filter(x -> x.enabled).map(x -> x.policy).toArray(FeePolicy[]::new);
        return new BillableVisit(d, p, a).calculateFee(active);
    }
    /** Right-aligned receipt text. */
    public String receipt(Doctor d, Patient p, Visit v, String token) {
        StringBuilder sb = new StringBuilder();
        sb.append("------------- RECEIPT -------------\n");
        sb.append(TextUtil.pad("Token", 14)).append(TextUtil.padLeft(token, 17)).append('\n');
        sb.append(TextUtil.pad("Patient", 14)).append(TextUtil.padLeft(p.getName(), 17)).append('\n');
        sb.append(TextUtil.pad("Doctor", 14)).append(TextUtil.padLeft(d.getName(), 17)).append('\n');
        sb.append(TextUtil.pad("Base fee", 14)).append(TextUtil.padLeft(String.format("Rs %.2f", d.getFee()), 17)).append('\n');
        sb.append(TextUtil.pad("Charged", 14)).append(TextUtil.padLeft(String.format("Rs %.2f", v.getFeeCharged()), 17)).append('\n');
        sb.append("-----------------------------------\n");
        return sb.toString();
    }
}
