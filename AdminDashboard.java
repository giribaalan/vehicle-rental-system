package com.vrs.ui;

import com.vrs.dao.MaintenanceDAO;
import com.vrs.dao.RentalDAO;
import com.vrs.dao.VehicleDAO;
import com.vrs.model.Rental;
import com.vrs.model.Vehicle;
import com.vrs.service.ReportService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class AdminDashboard extends JFrame {

    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final RentalDAO rentalDAO = new RentalDAO();
    private final MaintenanceDAO maintenanceDAO = new MaintenanceDAO();
    private final ReportService reportService = new ReportService();

    private DefaultTableModel vehicleModel;
    private JTable vehicleTable;
    private DefaultTableModel rentalModel;

    public AdminDashboard() {
        setTitle("Vehicle Rental System - Admin Dashboard");
        setSize(900, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Manage Vehicles", buildVehiclePanel());
        tabs.addTab("All Rentals", buildRentalPanel());
        tabs.addTab("Reports", buildReportsPanel());
        add(tabs, BorderLayout.CENTER);

        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        top.add(logout);
        add(top, BorderLayout.NORTH);
    }

    // ---------------- Vehicle management ----------------
    private JPanel buildVehiclePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        vehicleModel = new DefaultTableModel(new String[]{"ID", "Name", "Type", "Rent/Day", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        vehicleTable = new JTable(vehicleModel);
        refreshVehicles();

        JButton addBtn = new JButton("Add Vehicle");
        JButton editBtn = new JButton("Edit Selected");
        JButton deleteBtn = new JButton("Delete Selected");
        JButton maintenanceBtn = new JButton("Log Maintenance Issue");

        addBtn.addActionListener(e -> showVehicleForm(null));
        editBtn.addActionListener(e -> {
            Vehicle v = getSelectedVehicle();
            if (v != null) showVehicleForm(v);
        });
        deleteBtn.addActionListener(e -> deleteSelectedVehicle());
        maintenanceBtn.addActionListener(e -> logMaintenance());

        JPanel btnPanel = new JPanel();
        btnPanel.add(addBtn);
        btnPanel.add(editBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(maintenanceBtn);

        panel.add(new JScrollPane(vehicleTable), BorderLayout.CENTER);
        panel.add(btnPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshVehicles() {
        vehicleModel.setRowCount(0);
        try {
            List<Vehicle> vehicles = vehicleDAO.getAllVehicles();
            for (Vehicle v : vehicles) {
                vehicleModel.addRow(new Object[]{v.getVehicleId(), v.getVehicleName(), v.getType(),
                        String.format("Rs.%.2f", v.getRentPerDay()), v.getStatus()});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load vehicles: " + ex.getMessage());
        }
    }

    private Vehicle getSelectedVehicle() {
        int row = vehicleTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a vehicle first.");
            return null;
        }
        int id = (int) vehicleModel.getValueAt(row, 0);
        try {
            return vehicleDAO.findById(id);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            return null;
        }
    }

    private void showVehicleForm(Vehicle existing) {
        JTextField nameField = new JTextField(existing != null ? existing.getVehicleName() : "");
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"Car", "Bike"});
        if (existing != null) typeBox.setSelectedItem(existing.getType());
        JTextField rentField = new JTextField(existing != null ? String.valueOf(existing.getRentPerDay()) : "");
        JComboBox<String> statusBox = new JComboBox<>(new String[]{"Available", "Rented", "Maintenance"});
        if (existing != null) statusBox.setSelectedItem(existing.getStatus());

        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Name:")); form.add(nameField);
        form.add(new JLabel("Type:")); form.add(typeBox);
        form.add(new JLabel("Rent/Day:")); form.add(rentField);
        form.add(new JLabel("Status:")); form.add(statusBox);

        int result = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add Vehicle" : "Edit Vehicle", JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) return;

        try {
            double rent = Double.parseDouble(rentField.getText().trim());
            Vehicle v = existing != null ? existing : new Vehicle();
            v.setVehicleName(nameField.getText().trim());
            v.setType((String) typeBox.getSelectedItem());
            v.setRentPerDay(rent);
            v.setStatus((String) statusBox.getSelectedItem());

            boolean ok = existing == null ? vehicleDAO.addVehicle(v) : vehicleDAO.updateVehicle(v);
            if (ok) refreshVehicles();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid rent amount.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }

    private void deleteSelectedVehicle() {
        Vehicle v = getSelectedVehicle();
        if (v == null) return;
        int confirm = JOptionPane.showConfirmDialog(this, "Delete " + v.getVehicleName() + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            vehicleDAO.deleteVehicle(v.getVehicleId());
            refreshVehicles();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Cannot delete (may have rental history): " + ex.getMessage());
        }
    }

    private void logMaintenance() {
        Vehicle v = getSelectedVehicle();
        if (v == null) return;
        String desc = JOptionPane.showInputDialog(this, "Describe the issue:");
        if (desc == null || desc.trim().isEmpty()) return;
        try {
            maintenanceDAO.logIssue(v.getVehicleId(), desc.trim(), Date.valueOf(java.time.LocalDate.now()));
            vehicleDAO.setStatus(v.getVehicleId(), "Maintenance");
            refreshVehicles();
            JOptionPane.showMessageDialog(this, "Maintenance logged; vehicle marked Under Maintenance.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }

    // ---------------- Rentals ----------------
    private JPanel buildRentalPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        rentalModel = new DefaultTableModel(new String[]{"Rental ID", "Customer ID", "Vehicle ID",
                "Start", "End", "Total", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable rentalTable = new JTable(rentalModel);
        refreshRentals();

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> refreshRentals());

        panel.add(new JScrollPane(rentalTable), BorderLayout.CENTER);
        panel.add(refreshBtn, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshRentals() {
        rentalModel.setRowCount(0);
        try {
            List<Rental> rentals = rentalDAO.getAllRentals();
            for (Rental r : rentals) {
                rentalModel.addRow(new Object[]{r.getRentalId(), r.getCustomerId(), r.getVehicleId(),
                        r.getStartDate(), r.getEndDate(), String.format("Rs.%.2f", r.getTotalAmount()), r.getStatus()});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load rentals: " + ex.getMessage());
        }
    }

    // ---------------- Reports ----------------
    private JPanel buildReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JTextArea reportArea = new JTextArea();
        reportArea.setEditable(false);
        reportArea.setFont(new Font("Monospaced", Font.PLAIN, 13));

        JButton generateBtn = new JButton("Generate Revenue Report");
        generateBtn.addActionListener(e -> {
            try {
                double total = reportService.totalRevenue();
                long active = reportService.activeRentalCount();
                Map<String, Double> monthly = reportService.monthlyRevenue();

                StringBuilder sb = new StringBuilder();
                sb.append("======= REVENUE REPORT =======\n");
                sb.append(String.format("Total Revenue (Completed): Rs.%.2f%n", total));
                sb.append("Active Rentals: ").append(active).append("\n\n");
                sb.append("Monthly Breakdown:\n");
                for (Map.Entry<String, Double> entry : monthly.entrySet()) {
                    sb.append(String.format("  %s : Rs.%.2f%n", entry.getKey(), entry.getValue()));
                }
                reportArea.setText(sb.toString());
            } catch (SQLException ex) {
                reportArea.setText("Error generating report: " + ex.getMessage());
            }
        });

        panel.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        panel.add(generateBtn, BorderLayout.SOUTH);
        return panel;
    }
}
