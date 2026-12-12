package com.vrs.ui;

import com.vrs.dao.CustomerDAO;
import com.vrs.model.Customer;
import com.vrs.util.PasswordUtil;
import com.vrs.util.ValidationUtil;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

public class RegisterFrame extends JFrame {

    private final JTextField nameField = new JTextField(18);
    private final JTextField phoneField = new JTextField(18);
    private final JTextField addressField = new JTextField(18);
    private final JTextField emailField = new JTextField(18);
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);

    public RegisterFrame() {
        setTitle("Vehicle Rental System - Register");
        setSize(420, 420);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String[] labels = {"Full Name:", "Phone:", "Address:", "Email:", "Username:", "Password:"};
        JTextField[] fields = {nameField, phoneField, addressField, emailField, usernameField, passwordField};

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i;
            panel.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1;
            panel.add(fields[i], gbc);
        }

        JButton registerBtn = new JButton("Register");
        JButton backBtn = new JButton("Back to Login");
        gbc.gridx = 0; gbc.gridy = labels.length; gbc.gridwidth = 2;
        panel.add(registerBtn, gbc);
        gbc.gridy++;
        panel.add(backBtn, gbc);

        add(panel);

        registerBtn.addActionListener(e -> handleRegister());
        backBtn.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
    }

    private void handleRegister() {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String address = addressField.getText().trim();
        String email = emailField.getText().trim();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (!ValidationUtil.isNonEmpty(name) || !ValidationUtil.isNonEmpty(username) || !ValidationUtil.isNonEmpty(password)) {
            JOptionPane.showMessageDialog(this, "Name, username and password are required.");
            return;
        }
        if (!ValidationUtil.isValidPhone(phone)) {
            JOptionPane.showMessageDialog(this, "Enter a valid 10-digit phone number.");
            return;
        }
        if (!email.isEmpty() && !ValidationUtil.isValidEmail(email)) {
            JOptionPane.showMessageDialog(this, "Enter a valid email address.");
            return;
        }

        Customer c = new Customer();
        c.setName(name);
        c.setPhone(phone);
        c.setAddress(address);
        c.setEmail(email);
        c.setUsername(username);
        c.setPasswordHash(PasswordUtil.hash(password));

        try {
            boolean ok = new CustomerDAO().register(c);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Registration successful! Please log in.");
                new LoginFrame().setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Registration failed.");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error (username/email may already exist): " + ex.getMessage());
        }
    }
}
