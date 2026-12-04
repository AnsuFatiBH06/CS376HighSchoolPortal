package com.highschoolportal.ui.managerpages;

import com.highschoolportal.app.App;
import com.highschoolportal.services.PasswordResetService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Collects a manager's email and proposed password for administrator-reviewed reset.
 */
public class ManagerPasswordResetRequestUI extends JPanel {
    private final App app;
    private final PasswordResetService service = new PasswordResetService();

    private final JTextField emailField = new JTextField(25);
    private final JPasswordField newPasswordField = new JPasswordField(25);
    private final JPasswordField confirmPasswordField = new JPasswordField(25);

    /**
     * Creates the manager password-reset request form.
     *
     * @param app application controller used for return navigation
     */
    public ManagerPasswordResetRequestUI(App app) {
        this.app = app;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(24, 28, 24, 28));

        JLabel heading = new JLabel("Request Manager Password Reset");
        heading.setFont(heading.getFont().deriveFont(22f));
        add(heading, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.anchor = GridBagConstraints.WEST;

        addField(form, c, 0, "Email address:", emailField);
        addField(form, c, 1, "New password:", newPasswordField);
        addField(form, c, 2, "Confirm new password:", confirmPasswordField);

        JButton submitButton = new JButton("Submit Request");
        c.gridx = 1;
        c.gridy = 3;
        form.add(submitButton, c);

        add(form, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());

        JLabel note = new JLabel(
                "Your request will be reviewed by a System Administrator.");
        JButton backButton = new JButton("Back to Homepage");
        bottom.add(backButton, BorderLayout.WEST);
        bottom.add(note, BorderLayout.EAST);

        add(bottom, BorderLayout.SOUTH);

        submitButton.addActionListener(event -> submitRequest());
        backButton.addActionListener(event -> this.app.goBack());
    }

    /**
     * Places a labeled input component at the requested form row.
     *
     * @param form panel receiving the label and field
     * @param c grid constraints reused to position the components
     * @param row row index for the field
     * @param label text shown beside the field
     * @param field input component to add
     */
    private void addField(JPanel form, GridBagConstraints c,
                          int row, String label, JComponent field) {
        c.gridx = 0;
        c.gridy = row;
        form.add(new JLabel(label), c);

        c.gridx = 1;
        form.add(field, c);
    }

    /**
     * Validates matching password entries and submits a manager reset request.
     */
    private void submitRequest() {
        String email = emailField.getText().trim();
        String newPassword = new String(newPasswordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());

        if (!newPassword.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this,
                    "The new password and confirmation password do not match.",
                    "Password Reset",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            service.submitManagerRequest(email, newPassword);

            emailField.setText("");
            newPasswordField.setText("");
            confirmPasswordField.setText("");

            JOptionPane.showMessageDialog(this,
                    "Your password reset request has been submitted.\n"
                            + "A System Administrator must approve it.");

        } catch (Exception exception) {
            JOptionPane.showMessageDialog(this,
                    exception.getMessage(),
                    "Password Reset",
                    JOptionPane.WARNING_MESSAGE);
        }
    }
}