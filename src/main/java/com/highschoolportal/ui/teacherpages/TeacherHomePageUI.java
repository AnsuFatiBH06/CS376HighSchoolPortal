package com.highschoolportal.ui.teacherpages;

import com.highschoolportal.app.App;
import com.highschoolportal.ui.PageNames;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class TeacherHomePageUI extends JPanel {
    private final App app;

    public TeacherHomePageUI(App app) {
        this.app = app;

        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        JLabel heading = new JLabel("Teacher Homepage");
        heading.setFont(heading.getFont().deriveFont(22f));
        add(heading, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton update = new JButton("Update Password");
        JButton request = new JButton("Request Password Reset");
        JButton logoutButton = new JButton("Logout");
        logoutButton.setBackground(Color.RED);
        actions.add(update); actions.add(request); actions.add(logoutButton);
        add(actions, BorderLayout.CENTER);
        update.addActionListener(event -> app.showPage(PageNames.UPDATE_PASSWORD));
        request.addActionListener(event -> app.showPage(PageNames.PASSWORD_RESET_REQUEST));
        logoutButton.addActionListener(event -> handleLogout());
    }

    private int showConfirmationPrompt(String message, String title) {
            return JOptionPane.showConfirmDialog(
                this,
                message,
                title,
                JOptionPane.YES_NO_OPTION
        );
    }

    private void handleLogout() {
        if (showConfirmationPrompt(
                                "Are you sure of logging out?", 
                                "Confirm Logout") == JOptionPane.YES_OPTION
                        ) {
                                app.logout();
                        }
    }
}
