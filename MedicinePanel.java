import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class MedicinePanel extends JPanel {
    private final JTextField txtName = new JTextField(15), txtStrength = new JTextField(15),
            txtStock = new JTextField(15), txtExpiry = new JTextField(15), txtSearch = new JTextField(15);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Name", "Strength", "Stock", "Expiry"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final Runnable onChange;
    private int selectedId = -1;

    public MedicinePanel(Runnable onChange) {
        this.onChange = onChange;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(4, 2, 5, 5));
        form.setBorder(BorderFactory.createTitledBorder("Medicine Details"));
        form.add(new JLabel("Name:")); form.add(txtName);
        form.add(new JLabel("Strength (e.g. 500 mg):")); form.add(txtStrength);
        form.add(new JLabel("Stock (units):")); form.add(txtStock);
        form.add(new JLabel("Expiry (yyyy-MM-dd):")); form.add(txtExpiry);

        JButton add = new JButton("Add"), upd = new JButton("Update"),
                del = new JButton("Delete"), clr = new JButton("Clear");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btns.add(add); btns.add(upd); btns.add(del); btns.add(clr);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton go = new JButton("Search");
        search.add(new JLabel("Search by name:")); search.add(txtSearch); search.add(go);

        JPanel north = new JPanel(new BorderLayout());
        north.add(form, BorderLayout.CENTER);
        JPanel south = new JPanel(new GridLayout(2, 1));
        south.add(btns); south.add(search);
        north.add(south, BorderLayout.SOUTH);

        add(north, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        add.addActionListener(e -> addMedicine());
        upd.addActionListener(e -> updateMedicine());
        del.addActionListener(e -> deleteMedicine());
        clr.addActionListener(e -> clearForm());
        go.addActionListener(e -> load(txtSearch.getText().trim()));

        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0) {
                selectedId = (int) model.getValueAt(r, 0);
                txtName.setText(model.getValueAt(r, 1).toString());
                txtStrength.setText(String.valueOf(model.getValueAt(r, 2)));
                txtStock.setText(model.getValueAt(r, 3).toString());
                txtExpiry.setText(model.getValueAt(r, 4).toString());
            }
        });
        load("");
    }

    public void load(String filter) {
        model.setRowCount(0);
        String sql = "SELECT id, name, strength, stock, expiry_date FROM medicine WHERE name LIKE ? ORDER BY name";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, "%" + filter + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next())
                model.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getDate(5)});
        } catch (SQLException ex) { error(ex); }
    }

    private boolean valid() {
        if (txtName.getText().trim().isEmpty()) { msg("Name is required."); return false; }
        try { Integer.parseInt(txtStock.getText().trim()); }
        catch (NumberFormatException e) { msg("Stock must be a number."); return false; }
        try { Date.valueOf(txtExpiry.getText().trim()); }
        catch (IllegalArgumentException e) { msg("Expiry must be in yyyy-MM-dd format."); return false; }
        return true;
    }

    private void addMedicine() {
        if (!valid()) return;
        String sql = "INSERT INTO medicine (name, strength, stock, expiry_date) VALUES (?,?,?,?)";
        run(sql, "Medicine added.");
    }

    private void updateMedicine() {
        if (selectedId < 0) { msg("Select a row first."); return; }
        if (!valid()) return;
        String sql = "UPDATE medicine SET name=?, strength=?, stock=?, expiry_date=? WHERE id=?";
        run(sql, "Medicine updated.");
    }

    private void run(String sql, String success) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, txtName.getText().trim());
            ps.setString(2, txtStrength.getText().trim());
            ps.setInt(3, Integer.parseInt(txtStock.getText().trim()));
            ps.setDate(4, Date.valueOf(txtExpiry.getText().trim()));
            if (sql.startsWith("UPDATE")) ps.setInt(5, selectedId);
            ps.executeUpdate();
            msg(success);
            clearForm(); load(""); onChange.run();
        } catch (SQLException ex) { error(ex); }
    }

    private void deleteMedicine() {
        if (selectedId < 0) { msg("Select a row first."); return; }
        if (JOptionPane.showConfirmDialog(this, "Delete this medicine and its prescriptions?",
                "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM medicine WHERE id=?")) {
            ps.setInt(1, selectedId);
            ps.executeUpdate();
            clearForm(); load(""); onChange.run();
        } catch (SQLException ex) { error(ex); }
    }

    private void clearForm() {
        txtName.setText(""); txtStrength.setText(""); txtStock.setText(""); txtExpiry.setText("");
        selectedId = -1; table.clearSelection();
    }

    private void msg(String m) { JOptionPane.showMessageDialog(this, m); }
    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
