package com.vrs.ui;

import com.vrs.dao.VehicleDAO;
import com.vrs.dao.CustomerDAO;
import com.vrs.dao.RentalDAO;
import com.vrs.model.*;
import com.vrs.service.RentalService;
import com.vrs.util.ReceiptGenerator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;

public class CustomerDashboard extends JFrame {

    private final Customer customer;
    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final RentalDAO rentalDAO = new RentalDAO();
    private final RentalService rentalService = new RentalService();

    private DefaultTableModel vehicleTableModel;
    private JTable vehicleTable;
    private DefaultTableModel rentalTableModel;
    private JTable rentalTable;

    public CustomerDashboard(Customer customer) {
        this.customer = customer;
        setTitle("Vehicle Rental System - Welcome " + customer.getName());
        setSize(850, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Browse Vehicles", buildBrowsePanel());
        tabs.addTab("My Bookings", buildBookingsPanel());
        add(tabs);

        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        top.add(logout);
        add(top, BorderLayout.NORTH);
    }

    private JPanel buildBrowsePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        JPanel filterPanel = new JPanel();
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"All", "Car", "Bike"});
        JTextField maxPriceField = new JTextField(6);
        JButton searchBtn = new JButton("Search");
        filterPanel.add(new JLabel("Type:"));
        filterPanel.add(typeBox);
        filterPanel.add(new JLabel("Max Price/day:"));
        filterPanel.add(maxPriceField);
        filterPanel.add(searchBtn);

        vehicleTableModel = new DefaultTableModel(new String[]{"ID", "Name", "Type", "Rent/Day", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        vehicleTable = new JTable(vehicleTableModel);
        loadVehicles(null, null);

        JButton bookBtn = new JButton("Book Selected Vehicle");
        bookBtn.addActionListener(e -> openBookingDialog());

        searchBtn.addActionListener(e -> {
            String type = (String) typeBox.getSelectedItem();
            Double maxPrice = null;
            try {
                if (!maxPriceField.getText().trim().isEmpty())
                    maxPrice = Double.parseDouble(maxPriceField.getText().trim());
            } catch (NumberFormatException ignored) {}
            loadVehicles(type, maxPrice);
        });

        panel.add(filterPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(vehicleTable), BorderLayout.CENTER);
        panel.add(bookBtn, BorderLayout.SOUTH);
        return panel;
    }

    private void loadVehicles(String type, Double maxPrice) {
        vehicleTableModel.setRowCount(0);
        try {
            List<Vehicle> vehicles = (type == null && maxPrice == null)
                    ? vehicleDAO.getAllVehicles()
                    : vehicleDAO.searchAvailable(type, maxPrice);
            for (Vehicle v : vehicles) {
                vehicleTableModel.addRow(new Object[]{v.getVehicleId(), v.getVehicleName(), v.getType(),
                        String.format("Rs.%.2f", v.getRentPerDay()), v.getStatus()});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load vehicles: " + ex.getMessage());
        }
    }

    private void openBookingDialog() {
        int row = vehicleTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a vehicle first.");
            return;
        }
        int vehicleId = (int) vehicleTableModel.getValueAt(row, 0);
        String status = (String) vehicleTableModel.getValueAt(row, 4);
        if (!"Available".equals(status)) {
            JOptionPane.showMessageDialog(this, "This vehicle is not currently available.");
            return;
        }

        JTextField startField = new JTextField(java.time.LocalDate.now().plusDays(1).toString());
        JTextField endField = new JTextField(java.time.LocalDate.now().plusDays(3).toString());
        JTextField couponField = new JTextField();
        JComboBox<String> modeBox = new JComboBox<>(new String[]{"Cash", "Card", "UPI"});

        JPanel form = new JPanel(new GridLayout(0, 2, 5, 5));
        form.add(new JLabel("Start Date (yyyy-mm-dd):")); form.add(startField);
        form.add(new JLabel("End Date (yyyy-mm-dd):")); form.add(endField);
        form.add(new JLabel("Coupon Code (optional):")); form.add(couponField);
        form.add(new JLabel("Payment Mode:")); form.add(modeBox);

        int result = JOptionPane.showConfirmDialog(this, form, "Book Vehicle", JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) return;

        try {
            Date start = Date.valueOf(startField.getText().trim());
            Date end = Date.valueOf(endField.getText().trim());
            RentalService.BookingResult res = rentalService.bookVehicle(
                    customer.getCustomerId(), vehicleId, start, end,
                    couponField.getText().trim(), (String) modeBox.getSelectedItem());

            JOptionPane.showMessageDialog(this, res.message);
            if (res.success) {
                loadVehicles(null, null);
                refreshBookings();
            }
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Invalid date format. Use yyyy-mm-dd.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }

    private JPanel buildBookingsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        rentalTableModel = new DefaultTableModel(
                new String[]{"Rental ID", "Vehicle ID", "Start", "End", "Total", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        rentalTable = new JTable(rentalTableModel);
        refreshBookings();

        JButton returnBtn = new JButton("Return Vehicle");
        JButton cancelBtn = new JButton("Cancel Booking");
        JButton receiptBtn = new JButton("Generate Receipt");

        returnBtn.addActionListener(e -> doReturn());
        cancelBtn.addActionListener(e -> doCancel());
        receiptBtn.addActionListener(e -> doReceipt());

        JPanel btnPanel = new JPanel();
        btnPanel.add(returnBtn);
        btnPanel.add(cancelBtn);
        btnPanel.add(receiptBtn);

        panel.add(new JScrollPane(rentalTable), BorderLayout.CENTER);
        panel.add(btnPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshBookings() {
        rentalTableModel.setRowCount(0);
        try {
            List<Rental> rentals = rentalDAO.getRentalsByCustomer(customer.getCustomerId());
            for (Rental r : rentals) {
                rentalTableModel.addRow(new Object[]{r.getRentalId(), r.getVehicleId(),
                        r.getStartDate(), r.getEndDate(), String.format("Rs.%.2f", r.getTotalAmount()), r.getStatus()});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load bookings: " + ex.getMessage());
        }
    }

    private int selectedRentalId() {
        int row = rentalTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a booking first.");
            return -1;
        }
        return (int) rentalTableModel.getValueAt(row, 0);
    }

    private void doReturn() {
        int rentalId = selectedRentalId();
        if (rentalId < 0) return;
        try {
            RentalService.BookingResult res = rentalService.returnVehicle(rentalId);
            JOptionPane.showMessageDialog(this, res.message);
            refreshBookings();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }

    private void doCancel() {
        int rentalId = selectedRentalId();
        if (rentalId < 0) return;
        try {
            RentalService.BookingResult res = rentalService.cancelBooking(rentalId);
            JOptionPane.showMessageDialog(this, res.message);
            refreshBookings();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }

    private void doReceipt() {
        int rentalId = selectedRentalId();
        if (rentalId < 0) return;
        try {
            Rental r = rentalDAO.findById(rentalId);
            Vehicle v = vehicleDAO.findById(r.getVehicleId());
            Customer c = new CustomerDAO().findById(r.getCustomerId());
            String path = ReceiptGenerator.generate(r, c, v);
            JOptionPane.showMessageDialog(this, "Receipt saved to: " + path);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }
}
