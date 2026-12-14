import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class PrescriptionPanel extends JPanel {
    private static class Item {
        final int id; final String name;
        Item(int id, String name) { this.id = id; this.name = name; }
        public String toString() { return name; }
    }

    private final JTextField txtPatient = new JTextField(15), txtDoctor = new JTextField(15),
            txtDose = new JTextField(15), txtTime = new JTextField(15), txtStart = new JTextField(15),
            txtEnd = new JTextField(15), txtNotes = new JTextField(15), txtSearch = new JTextField(15);
    private final JComboBox<Item> cmbMedicine = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Patient", "Doctor",
            "Medicine", "Dose", "Time", "Start", "End", "Notes"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private int selectedId = -1;

    public PrescriptionPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(8, 2, 5, 5));
        form.setBorder(BorderFactory.createTitledBorder("Prescription Details"));
        form.add(new JLabel("Patient name:")); form.add(txtPatient);
        form.add(new JLabel("Doctor name:")); form.add(txtDoctor);
        form.add(new JLabel("Medicine:")); form.add(cmbMedicine);
        form.add(new JLabel("Dose (e.g. 1 tablet after food):")); form.add(txtDose);
        form.add(new JLabel("Reminder time (HH:mm, 24h):")); form.add(txtTime);
        form.add(new JLabel("Start date (yyyy-MM-dd):")); form.add(txtStart);
        form.add(new JLabel("End date (yyyy-MM-dd):")); form.add(txtEnd);
        form.add(new JLabel("Notes:")); form.add(txtNotes);

        JButton add = new JButton("Add"), upd = new JButton("Update"),
                del = new JButton("Delete"), clr = new JButton("Clear"), go = new JButton("Search");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btns.add(add); btns.add(upd); btns.add(del); btns.add(clr);
        btns.add(new JLabel("   Patient:")); btns.add(txtSearch); btns.add(go);

        JPanel north = new JPanel(new BorderLayout());
        north.add(form, BorderLayout.CENTER);
        north.add(btns, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        add.addActionListener(e -> save(false));
        upd.addActionListener(e -> save(true));
        del.addActionListener(e -> delete());
        clr.addActionListener(e -> clearForm());
        go.addActionListener(e -> load(txtSearch.getText().trim()));

        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0) {
                selectedId = (int) model.getValueAt(r, 0);
                txtPatient.setText(str(r, 1)); txtDoctor.setText(str(r, 2));
                for (int i = 0; i < cmbMedicine.getItemCount(); i++)
                    if (cmbMedicine.getItemAt(i).name.equals(str(r, 3))) cmbMedicine.setSelectedIndex(i);
                txtDose.setText(str(r, 4)); txtTime.setText(str(r, 5));
                txtStart.setText(str(r, 6)); txtEnd.setText(str(r, 7)); txtNotes.setText(str(r, 8));
            }
        });
        loadMedicines();
        load("");
    }

    private String str(int r, int c) { Object o = model.getValueAt(r, c); return o == null ? "" : o.toString(); }

    public void loadMedicines() {
        cmbMedicine.removeAllItems();
        try (Connection c = DBConnection.getConnection();
             ResultSet rs = c.createStatement().executeQuery("SELECT id, name FROM medicine ORDER BY name")) {
            while (rs.next()) cmbMedicine.addItem(new Item(rs.getInt(1), rs.getString(2)));
        } catch (SQLException ex) { error(ex); }
    }

    public void load(String filter) {
        model.setRowCount(0);
        String sql = "SELECT p.id, p.patient_name, p.doctor_name, m.name, p.dose_instructions, "
                + "TIME_FORMAT(p.reminder_time,'%H:%i'), p.start_date, p.end_date, p.notes "
                + "FROM prescription p JOIN medicine m ON p.medicine_id = m.id "
                + "WHERE p.patient_name LIKE ? ORDER BY p.reminder_time";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, "%" + filter + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Object[] row = new Object[9];
                for (int i = 0; i < 9; i++) row[i] = rs.getObject(i + 1);
                model.addRow(row);
            }
        } catch (SQLException ex) { error(ex); }
    }

    private void save(boolean update) {
        if (update && selectedId < 0) { msg("Select a row first."); return; }
        if (txtPatient.getText().trim().isEmpty() || cmbMedicine.getSelectedItem() == null) {
            msg("Patient name and medicine are required."); return;
        }
        Time time; Date start, end;
        try {
            time = Time.valueOf(txtTime.getText().trim() + ":00");
            start = Date.valueOf(txtStart.getText().trim());
            end = Date.valueOf(txtEnd.getText().trim());
        } catch (IllegalArgumentException e) { msg("Check time (HH:mm) and dates (yyyy-MM-dd)."); return; }
        if (end.before(start)) { msg("End date cannot be before start date."); return; }

        String sql = update
                ? "UPDATE prescription SET patient_name=?, doctor_name=?, medicine_id=?, dose_instructions=?, "
                  + "reminder_time=?, start_date=?, end_date=?, notes=? WHERE id=?"
                : "INSERT INTO prescription (patient_name, doctor_name, medicine_id, dose_instructions, "
                  + "reminder_time, start_date, end_date, notes) VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, txtPatient.getText().trim());
            ps.setString(2, txtDoctor.getText().trim());
            ps.setInt(3, ((Item) cmbMedicine.getSelectedItem()).id);
            ps.setString(4, txtDose.getText().trim());
            ps.setTime(5, time); ps.setDate(6, start); ps.setDate(7, end);
            ps.setString(8, txtNotes.getText().trim());
            if (update) ps.setInt(9, selectedId);
            ps.executeUpdate();
            msg(update ? "Prescription updated." : "Prescription added.");
            clearForm(); load("");
        } catch (SQLException ex) { error(ex); }
    }

    private void delete() {
        if (selectedId < 0) { msg("Select a row first."); return; }
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM prescription WHERE id=?")) {
            ps.setInt(1, selectedId);
            ps.executeUpdate();
            clearForm(); load("");
        } catch (SQLException ex) { error(ex); }
    }

    private void clearForm() {
        txtPatient.setText(""); txtDoctor.setText(""); txtDose.setText(""); txtTime.setText("");
        txtStart.setText(""); txtEnd.setText(""); txtNotes.setText("");
        selectedId = -1; table.clearSelection();
    }

    private void msg(String m) { JOptionPane.showMessageDialog(this, m); }
    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
