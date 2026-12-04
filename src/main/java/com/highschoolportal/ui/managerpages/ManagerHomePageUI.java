
package com.highschoolportal.ui.managerpages;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import com.highschoolportal.app.App;
import com.highschoolportal.model.Manager;
import com.highschoolportal.model.Manager.SuperManagerStatus;
import com.highschoolportal.services.SchoolAdministrationService;
import com.highschoolportal.services.SuperManagerService;
import com.highschoolportal.ui.PageNames;

/**
 * Presents school managers with navigation and school-account management actions.
 */
public class ManagerHomePageUI extends JPanel {

        private final App app;

        private JButton schoolRegButton;
        private JButton academicYearButton;
        private JButton subjectManagementButton;
        private JButton subjectAcademicYearManagementButton;
        private JButton teacherManagementButton;
        private JButton studentManagementButton;
        private JButton studentCreationButton;
        private JButton passwordRequestsButton;
        private JButton managerPasswordResetButton;
        private JButton superManagerButton;
        private JButton logoutButton;
        private JButton deleteSchoolButton;

        private final SchoolAdministrationService schoolAdministrationService = new SchoolAdministrationService();

        /**
         * Creates the manager dashboard and updates school-dependent controls when shown.
         *
         * @param app application controller for navigation, session access, and logout
         */
        public ManagerHomePageUI(App app) {
                this.app = app;
                initializeComponents();

                addComponentListener(new ComponentAdapter() {
                        /**
                         * Refreshes the enabled state of school actions when the page appears.
                         *
                         * @param event component visibility event
                         */
                        @Override
                        public void componentShown(ComponentEvent event) {
                                updateSchoolButtons();
                        }
                });
        }

        /**
         * Builds dashboard buttons and connects them to manager workflows.
         */
        public void initializeComponents() {
                setLayout(new BorderLayout(12, 12));
                setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

                JLabel heading = new JLabel("Manager Homepage");
                heading.setFont(heading.getFont().deriveFont(22f));
                add(heading, BorderLayout.NORTH);

                JPanel actions = new JPanel(new GridLayout(0, 2, 8, 12));

                superManagerButton = new JButton("Super Manager Status");
                superManagerButton.setFont(heading.getFont().deriveFont(16f));

                superManagerButton.addActionListener(event -> {
                        Manager manager = (Manager) app.getCurrentUser();
                        SuperManagerStatus superManagerStatus = manager.getSuperManagerStatus();

                        if (superManagerStatus == SuperManagerStatus.NONE) {
                                if (showConfirmationPrompt(
                                                "Are you sure you would like to request the super manager status?",
                                                "Confirm Super Manager Request") == JOptionPane.YES_OPTION) {

                                        if (new SuperManagerService().requestSuperStatus(manager)) {
                                                superManagerButton.setEnabled(false);
                                                JOptionPane.showMessageDialog(
                                                                this,
                                                                "Super Manager request submitted\n"
                                                                                + "Your patience is appreciated as we review your request");
                                                manager.setSuperManagerStatus(SuperManagerStatus.PENDING);
                                        } else {
                                                showError("Super Manager request failed.\nPlease try again later.");
                                        }
                                }
                        } else if (superManagerStatus == SuperManagerStatus.PENDING) {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "Hey there!\n"
                                                                + "We are reviewing your super manager request at the moment.\n"
                                                                + "Please come back later to check your status condition.");
                        } else {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "Ladies & Gents!\n"
                                                                + "We've got our super manager on board at the moment.\n"
                                                                + "You do not need to press on this button anymore...it's just there to remind you of how cool you are :)");
                        }
                });

                schoolRegButton = new JButton("School Management");
                schoolRegButton.setFont(heading.getFont().deriveFont(16f));
                schoolRegButton.setPreferredSize(new Dimension(90, 70));

                academicYearButton = new JButton("Academic Year Management");
                academicYearButton.setFont(heading.getFont().deriveFont(16f));

                subjectManagementButton = new JButton("Subject Management");
                subjectManagementButton.setFont(heading.getFont().deriveFont(16f));

                subjectAcademicYearManagementButton = new JButton("Assign Subject to AcadYear");
                subjectAcademicYearManagementButton.setFont(heading.getFont().deriveFont(16f));

                teacherManagementButton = new JButton("Teacher Management");
                teacherManagementButton.setFont(heading.getFont().deriveFont(16f));

                studentManagementButton = new JButton("Student Management");
                studentManagementButton.setFont(heading.getFont().deriveFont(16f));

                studentCreationButton = new JButton("Create Student");
                studentCreationButton.setFont(heading.getFont().deriveFont(16f));

                passwordRequestsButton = new JButton("Password Reset Requests");
                passwordRequestsButton.setFont(heading.getFont().deriveFont(16f));

                managerPasswordResetButton = new JButton("Reset your password");
                managerPasswordResetButton.setFont(heading.getFont().deriveFont(16f));

                deleteSchoolButton = new JButton("Delete My School");
                deleteSchoolButton.setBackground(new Color(220, 70, 70));
                deleteSchoolButton.setForeground(Color.WHITE);
                deleteSchoolButton.setFont(heading.getFont().deriveFont(16f));

                logoutButton = new JButton("Logout");
                logoutButton.setBackground(new Color(220, 70, 70));
                logoutButton.setForeground(Color.WHITE);
                logoutButton.setFont(heading.getFont().deriveFont(16f));

                actions.add(superManagerButton);
                actions.add(schoolRegButton);
                actions.add(managerPasswordResetButton);
                actions.add(passwordRequestsButton);
                actions.add(academicYearButton);
                actions.add(teacherManagementButton);
                actions.add(subjectManagementButton);
                actions.add(subjectAcademicYearManagementButton);
                actions.add(studentManagementButton);
                actions.add(studentCreationButton);
                actions.add(deleteSchoolButton);
                actions.add(logoutButton);

                JPanel actionWrapper = new JPanel(new BorderLayout());
                actionWrapper.add(actions, BorderLayout.NORTH);
                add(actionWrapper, BorderLayout.CENTER);

                schoolRegButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_SCHOOL_SIGNUP));
                academicYearButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_ACADEMIC_YEAR_MANAGEMENT));
                subjectManagementButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_SUBJECT_MANAGEMENT));
                subjectAcademicYearManagementButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_SUBJECT_ACADEMICYEAR));
                passwordRequestsButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_PASSWORD_MANAGEMENT));
                managerPasswordResetButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_PASSWORD_RESET_REQUEST));
                teacherManagementButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_TEACHER_MANAGEMENT));
                studentManagementButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_STUDENT_MANAGEMENT));
                studentCreationButton.addActionListener(event -> this.app.showPage(PageNames.MANAGER_CREATE_STUDENT));
                deleteSchoolButton.addActionListener(event -> deleteMySchool());
                logoutButton.addActionListener(event -> handleLogout());

                updateSchoolButtons();
        }

        /**
         * Confirms and deletes the manager's school while retaining the manager account.
         */
        private void deleteMySchool() {
                Manager manager = (Manager) app.getCurrentUser();

                if (manager == null || manager.getSchoolID() <= 0) {
                        showError("You are not currently assigned to a school.");
                        updateSchoolButtons();
                        return;
                }

                int confirmation = JOptionPane.showConfirmDialog(
                                this,
                                "WARNING: This action cannot be undone.\n\n"
                                                + "Deleting your school will permanently delete its "
                                                + "students, teachers, academic years, subjects, "
                                                + "enrolments and associated records.\n\n"
                                                + "Your Manager account and login credentials will remain.\n\n"
                                                + "Are you sure you want to continue?",
                                "Confirm School Deletion",
                                JOptionPane.YES_NO_OPTION,
                                JOptionPane.WARNING_MESSAGE);

                if (confirmation != JOptionPane.YES_OPTION) {
                        return;
                }

                int finalConfirmation = JOptionPane.showConfirmDialog(
                                this,
                                "Please confirm one final time that you want to delete your school.",
                                "Final Confirmation",
                                JOptionPane.YES_NO_OPTION,
                                JOptionPane.WARNING_MESSAGE);

                if (finalConfirmation != JOptionPane.YES_OPTION) {
                        return;
                }

                try {
                        boolean deleted = schoolAdministrationService
                                        .deleteSchoolAndRetainManager(manager);

                        if (deleted) {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "Your school has been deleted successfully.\n"
                                                                + "Your Manager account has been retained.");

                                updateSchoolButtons();
                                app.showPage(PageNames.MANAGER_SCHOOL_SIGNUP);
                        } else {
                                showError("The school could not be deleted. "
                                                + "Please refresh and try again.");
                        }

                } catch (Exception exception) {
                        exception.printStackTrace();
                        showError(
                                        "School deletion failed.\n"
                                                        + "No changes should have been committed.\n\n"
                                                        + "Please check the database connection and schema.");
                }
        }

        /**
         * Logs out after the manager confirms the action.
         */
        private void handleLogout() {
                if (showConfirmationPrompt(
                                        "Are you sure of logging out?", 
                                        "Confirm Logout") == JOptionPane.YES_OPTION
                                ) {
                                        app.logout();
                                }
        }

        /**
         * Enables school-specific actions according to the current manager's school status.
         */
        private void updateSchoolButtons() {
                Manager manager = (Manager) app.getCurrentUser();

                boolean hasSchool = manager != null && manager.getSchoolID() > 0;
                boolean isntSuperManager = (manager != null) && (manager.getSuperManagerStatus() != SuperManagerStatus.APPROVED);

                deleteSchoolButton.setEnabled(hasSchool);
                schoolRegButton.setEnabled(!hasSchool);
                academicYearButton.setEnabled(hasSchool);
                subjectManagementButton.setEnabled(hasSchool);
                subjectAcademicYearManagementButton.setEnabled(hasSchool);
                studentManagementButton.setEnabled(hasSchool);
                studentCreationButton.setEnabled(hasSchool);
                teacherManagementButton.setEnabled(hasSchool);
                passwordRequestsButton.setEnabled(hasSchool);

                superManagerButton.setEnabled(isntSuperManager);
        }

        /**
         * Displays a yes/no confirmation dialog.
         *
         * @param message confirmation message
         * @param title dialog title
         * @return the selected dialog option
         */
        private int showConfirmationPrompt(String message, String title) {
                return JOptionPane.showConfirmDialog(
                                this, message, title, JOptionPane.YES_NO_OPTION);
        }

        /**
         * Shows an error message associated with the manager dashboard.
         *
         * @param message error details to display
         */
        private void showError(String message) {
                JOptionPane.showMessageDialog(
                                this, message, "Manager Homepage", JOptionPane.ERROR_MESSAGE);
        }
}
