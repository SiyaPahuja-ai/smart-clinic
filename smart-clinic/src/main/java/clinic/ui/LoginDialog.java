package clinic.ui;

import clinic.AppContext;
import clinic.exception.ClinicException;
import clinic.model.User;
import java.awt.*;
import java.util.Arrays;
import java.util.function.Consumer;
import javax.swing.*;

/** E6: login window. Three wrong passwords lock the account for 30 s (enforced in AuthService). */
public class LoginDialog extends JFrame {
    private final JTextField user = new JTextField(16);
    private final JPasswordField pass = new JPasswordField(16);
    private final JLabel error = new JLabel(" ");

    public LoginDialog(AppContext ctx, Consumer<User> onSuccess) {
        super("Smart Clinic Visit Tracker+ - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JLabel title = new JLabel("Smart Clinic Visit Tracker+", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 20)); title.setForeground(UiTheme.NAVY);
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(5, 5, 5, 5);
        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Username"), c); c.gridx = 1; form.add(user, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Password"), c); c.gridx = 1; form.add(pass, c);
        error.setForeground(new Color(0xB00020)); error.setHorizontalAlignment(SwingConstants.CENTER);
        JButton login = UiTheme.primary("Log in", e -> attempt(ctx, onSuccess));
        JLabel hint = new JLabel("<html><center><small>Demo accounts: admin/admin123 (first run), priya/priya123, mehta/mehta123</small></center></html>", SwingConstants.CENTER);
        JPanel south = new JPanel(new GridLayout(0, 1, 0, 6)); south.add(error); south.add(login); south.add(hint);
        JPanel root = new JPanel(new BorderLayout(0, 10)); root.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        root.add(title, BorderLayout.NORTH); root.add(form, BorderLayout.CENTER); root.add(south, BorderLayout.SOUTH);
        setContentPane(root); getRootPane().setDefaultButton(login);
        pack(); setLocationRelativeTo(null);
    }
    private void attempt(AppContext ctx, Consumer<User> onSuccess) {
        char[] pw = pass.getPassword();
        try {
            User u = ctx.auth.login(user.getText(), pw);
            pass.setText("");
            if (u.isMustChange() && !forceChange(ctx, u)) return;
            ctx.session.set(u);
            ctx.audit.log("LOGIN", "user", u.getId());
            dispose(); onSuccess.accept(u);
        } catch (ClinicException e) {
            error.setText(e.getMessage()); pass.setText("");
        } finally { Arrays.fill(pw, '\0'); }
    }
    /** The default admin must choose a new password before continuing. */
    private boolean forceChange(AppContext ctx, User u) {
        while (true) {
            JPasswordField a = new JPasswordField(14), b = new JPasswordField(14);
            JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
            p.add(new JLabel("New password (min 6)")); p.add(a); p.add(new JLabel("Repeat")); p.add(b);
            if (JOptionPane.showConfirmDialog(this, p, "Change your password", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return false;
            if (!Arrays.equals(a.getPassword(), b.getPassword())) { JOptionPane.showMessageDialog(this, "Passwords do not match"); continue; }
            try { ctx.auth.changePassword(u, a.getPassword()); return true; }
            catch (ClinicException e) { JOptionPane.showMessageDialog(this, e.getMessage()); }
        }
    }
}
