import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

public class MainFrame extends JFrame {
    private final PrescriptionPanel prescriptionPanel = new PrescriptionPanel();
    private final AlertsPanel alertsPanel = new AlertsPanel();
    private final Set<String> alreadyFired = new HashSet<>();

    public MainFrame() {
        super("Medicine Reminder & Prescription Manager");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(950, 620);
        setLocationRelativeTo(null);

        MedicinePanel medicinePanel = new MedicinePanel(() -> {
            prescriptionPanel.loadMedicines();
            prescriptionPanel.load("");
            alertsPanel.load();
        });

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Medicines", medicinePanel);
        tabs.addTab("Prescriptions", prescriptionPanel);
        tabs.addTab("Alerts", alertsPanel);
        tabs.addChangeListener(e -> { alertsPanel.load(); prescriptionPanel.loadMedicines(); });
        add(tabs);

        // Check for due reminders every 20 seconds
        new Timer(20000, e -> checkReminders()).start();
    }

    private void checkReminders() {
        String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        String sql = "SELECT p.id, p.patient_name, m.name, p.dose_instructions "
                + "FROM prescription p JOIN medicine m ON p.medicine_id = m.id "
                + "WHERE TIME_FORMAT(p.reminder_time,'%H:%i') = ? "
                + "AND CURDATE() BETWEEN p.start_date AND p.end_date";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, now);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String key = rs.getInt(1) + "|" + LocalDate.now() + "|" + now;
                if (alreadyFired.add(key)) {
                    Toolkit.getDefaultToolkit().beep();
                    JOptionPane.showMessageDialog(this,
                            "Time to take medicine!\n\nPatient: " + rs.getString(2)
                                    + "\nMedicine: " + rs.getString(3)
                                    + "\nDose: " + rs.getString(4),
                            "Reminder", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        } catch (SQLException ignored) { }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
