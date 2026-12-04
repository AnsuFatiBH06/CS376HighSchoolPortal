package com.highschoolportal.ui.teacherpages;

import com.highschoolportal.app.App;
import com.highschoolportal.ui.PageNames;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Provides teachers navigation to attendance review, exam marks, students, and materials.
 */
public class TeacherHomePageUI extends JPanel {
    private final App app;

    /**
     * Creates the teacher dashboard and wires its workflow and account buttons.
     *
     * @param app application controller used for navigation and logout
     */
    public TeacherHomePageUI(App app) {
        this.app = app;

        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        JLabel heading = new JLabel("Teacher Homepage");
        heading.setFont(heading.getFont().deriveFont(22f));
        add(heading, BorderLayout.NORTH);
        JPanel actions = new JPanel(new GridLayout(0, 3, 8, 8));
        JButton update = new JButton("Update Password");
        JButton request = new JButton("Request Password Reset");
        JButton attendance = new JButton("Review Attendance");
        JButton marks = new JButton("Exam Marks");
        JButton students = new JButton("Subject Students");
        JButton materials = new JButton("Upload Teaching Material");
        JButton logoutButton = new JButton("Logout");

        update.setFont(heading.getFont().deriveFont(16f));
        update.setPreferredSize(new Dimension(90, 70));

        request.setFont(heading.getFont().deriveFont(16f));
        attendance.setFont(heading.getFont().deriveFont(16f));
        marks.setFont(heading.getFont().deriveFont(16f));
        students.setFont(heading.getFont().deriveFont(16f));
        materials.setFont(heading.getFont().deriveFont(16f));

        logoutButton.setFont(heading.getFont().deriveFont(16f));
        logoutButton.setBackground(new Color(220, 70, 70));
        logoutButton.setForeground(Color.WHITE);

        actions.add(update);
        actions.add(request);
        actions.add(attendance);
        actions.add(marks);
        actions.add(students);
        actions.add(materials);
        actions.add(logoutButton);
        JPanel actionWrapper = new JPanel(new BorderLayout());
        actionWrapper.add(actions, BorderLayout.NORTH);
        add(actionWrapper, BorderLayout.CENTER);
        update.addActionListener(event -> app.showPage(PageNames.UPDATE_PASSWORD));
        request.addActionListener(event -> app.showPage(PageNames.PASSWORD_RESET_REQUEST));
        attendance.addActionListener(event -> app.showPage(PageNames.TEACHER_ATTENDANCE));
        marks.addActionListener(event -> TeacherExamMarksUI.open(app));
        students.addActionListener(event -> app.showPage(PageNames.TEACHER_SUBJECT_STUDENTS));
        materials.addActionListener(event -> app.showPage(PageNames.TEACHER_UPLOAD_TEACHING_MATERIAL));
        logoutButton.addActionListener(event -> handleLogout());
    }

    /**
     * Displays a yes/no confirmation dialog.
     *
     * @param message confirmation message
     * @param title dialog title
     * @return selected dialog option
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
     * Logs out after the teacher confirms the action.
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
