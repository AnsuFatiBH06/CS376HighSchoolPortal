package com.highschoolportal.ui.adminpages;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import com.highschoolportal.app.App;
import com.highschoolportal.ui.PageNames;

/**
 * Provides system administrators navigation to school, manager, and password-request pages.
 */
public class SystemAdminHomePageUI extends JPanel {

    private final App app;

    private JButton pendingSuperManagersViewButton;
    private JButton existingSuperManagersViewButton;
    private JButton pendingSchoolsViewButton;
    private JButton existingSchoolsViewButton;
    private JButton rejectedSchoolsViewButton;
    private JButton viewPasswordRequestsButton;
    private JButton logoutButton;

    /**
     * Creates the administrator home page and initializes its navigation controls.
     *
     * @param app application controller used to navigate and log out
     */
    public SystemAdminHomePageUI(App app) {
        this.app = app;
        initializeComponents();
    }

    /**
     * Builds the administrator dashboard and wires each button to its destination.
     */
    public void initializeComponents() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JLabel heading = new JLabel("System Admin Homepage");
        heading.setFont(heading.getFont().deriveFont(22f));
        add(heading, BorderLayout.NORTH);

        JPanel actions = new JPanel(new GridLayout(0, 2, 8, 8));

        pendingSuperManagersViewButton = new JButton("Pending Super Managers");
        pendingSuperManagersViewButton.setFont(heading.getFont().deriveFont(16f));
        pendingSuperManagersViewButton.setPreferredSize(new Dimension(90, 70));

        existingSuperManagersViewButton = new JButton("Approved Super Managers");
        existingSuperManagersViewButton.setFont(heading.getFont().deriveFont(16f));

        pendingSchoolsViewButton = new JButton("Pending Schools");
        pendingSchoolsViewButton.setFont(heading.getFont().deriveFont(16f));

        existingSchoolsViewButton = new JButton("Existing Schools");
        existingSchoolsViewButton.setFont(heading.getFont().deriveFont(16f));

        rejectedSchoolsViewButton = new JButton("Rejected Schools");
        rejectedSchoolsViewButton.setFont(heading.getFont().deriveFont(16f));

        viewPasswordRequestsButton = new JButton("Password Reset Requests");
        viewPasswordRequestsButton.setFont(heading.getFont().deriveFont(16f));

        logoutButton = new JButton("Logout");
        logoutButton.setFont(heading.getFont().deriveFont(16f));
        logoutButton.setBackground(new Color(220, 70, 70));
        logoutButton.setForeground(Color.WHITE);
        
        actions.add(pendingSuperManagersViewButton);
        actions.add(existingSuperManagersViewButton);
        actions.add(pendingSchoolsViewButton);
        actions.add(existingSchoolsViewButton);
        actions.add(rejectedSchoolsViewButton);
        actions.add(viewPasswordRequestsButton);
        actions.add(logoutButton);

        JPanel actionWrapper = new JPanel(new BorderLayout());
        actionWrapper.add(actions, BorderLayout.NORTH);
        add(actionWrapper, BorderLayout.CENTER);

        pendingSuperManagersViewButton.addActionListener(event -> this.app.showPage(PageNames.ADMIN_PENDING_SUPER_MANAGERS));
        existingSuperManagersViewButton.addActionListener(event -> this.app.showPage(PageNames.ADMIN_APPROVED_SUPER_MANAGERS));
        pendingSchoolsViewButton.addActionListener(event -> this.app.showPage(PageNames.ADMIN_PENDING_SCHOOLS));
        existingSchoolsViewButton.addActionListener(event -> this.app.showPage(PageNames.ADMIN_APPROVED_SCHOOLS));
        rejectedSchoolsViewButton.addActionListener(event -> this.app.showPage(PageNames.ADMIN_REJECTED_SCHOOLS));
        viewPasswordRequestsButton.addActionListener(event -> this.app.showPage(PageNames.ADMIN_MANAGER_PASSWORD_RESET));
        logoutButton.addActionListener(event -> handleLogout());
    }

    /**
     * Prompts the administrator to confirm an action.
     *
     * @param message confirmation message
     * @param title dialog title
     * @return the option selected in the confirmation dialog
     */
    private int showConfirmationPrompt(String message, String title) {
            return JOptionPane.showConfirmDialog(
                this,
                message,
                title,
                JOptionPane.YES_NO_OPTION
        );
    }

    /**
     * Logs out only after the administrator confirms the request.
     */
    private void handleLogout() {
        if (showConfirmationPrompt(
                                "Are you sure of logging out?", 
                                "Confirm Logout") == JOptionPane.YES_OPTION
                        ) {
                                app.logout();
                        }
    }
}
