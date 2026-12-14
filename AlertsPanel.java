import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;


public class AlertsPanel extends JPanel {
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Medicine", "Stock", "Expiry", "Alert"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };

    public AlertsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> load());
        add(refresh, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        load();
    }

    public void load() {
        model.setRowCount(0);
        String sql = "SELECT name, stock, expiry_date, "
                + "CASE WHEN expiry_date < CURDATE() THEN 'EXPIRED' "
                + "WHEN expiry_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY) THEN 'Expiring soon' "
                + "ELSE 'Low stock - refill needed' END "
                + "FROM medicine WHERE stock <= 10 OR expiry_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY) "
                + "ORDER BY expiry_date";
        try (Connection c = DBConnection.getConnection();
             ResultSet rs = c.createStatement().executeQuery(sql)) {
            while (rs.next())
                model.addRow(new Object[]{rs.getString(1), rs.getInt(2), rs.getDate(3), rs.getString(4)});
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }
}
