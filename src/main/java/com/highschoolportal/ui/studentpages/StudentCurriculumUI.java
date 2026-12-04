package com.highschoolportal.ui.studentpages;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.highschoolportal.app.App;
import com.highschoolportal.model.Student;
import com.highschoolportal.model.Subject;
import com.highschoolportal.repository.StudentCurriculumRepository;
import com.highschoolportal.services.StudentCurriculumService;
import com.highschoolportal.services.StudentManagementService;
import com.highschoolportal.ui.RulesDialog;

/**
 * Displays a student's curriculum and supports selecting optional subjects before confirmation.
 */
public class StudentCurriculumUI extends JPanel {

        private final App app;
        private final StudentCurriculumService curriculumService;
        private final StudentManagementService studentManagementService;

        private JComboBox<AcademicYearOption> academicYearCombo;
        private JLabel yearLabel;
        private JLabel selectionCountLabel;
        private JLabel selectionStatusLabel;

        private JTabbedPane tabs;

        private JTable availableTable;
        private DefaultTableModel availableModel;
        private List<Subject> availableSubjects = new ArrayList<>();

        private JList<Subject> selectedList;
        private DefaultListModel<Subject> selectedListModel;

        private JButton addButton;
        private JButton removeButton;
        private JButton instructionsButton;
        private JButton confirmButton;
        private JButton backButton;

        private JTable coreSubjectsTable;
        private JTable selectedSubjectsTable;

        private DefaultTableModel coreModel;
        private DefaultTableModel selectedModel;

        private int studentID;
        private int selectedAcademicYearID;

        private int minimumOptionalSubjects;
        private int maximumOptionalSubjects;

        private int existingOptionalCount;

        private boolean curriculumComplete;
        private boolean academicYearEnded;

        private final String ruleSet =
            """
                Table1: Available Optional Subjects
                Table2: Pending Subject Selection
                
                1) Before clicking on 'Add Subject', you need to select a row from Table1.
                2) Before clicking on 'Remove Subject', you need to select a row from Table2.
            """
        ;

        /**
         * Creates the curriculum tabs and loads the logged-in student's academic years on display.
         *
         * @param app application controller used for session access and navigation
         */
        public StudentCurriculumUI(App app) {

                this.app = app;
                this.curriculumService = new StudentCurriculumService();
                this.studentManagementService = new StudentManagementService();

                // if (!(app.getCurrentUser() instanceof Student student)) {
                //         // JOptionPane.showMessageDialog(
                //         //                 this,
                //         //                 "A logged-in student is required to view the curriculum.");
                //         return;
                // }

                initializeComponents();

                addComponentListener(new ComponentAdapter() {
                        /**
                         * Loads curriculum data when this page becomes visible.
                         *
                         * @param event component visibility event
                         */
                        @Override
                        public void componentShown(ComponentEvent event) {
                                Student student = (Student) app.getCurrentUser();
                                if (student == null) {
                                        JOptionPane.showMessageDialog(
                                        app.getCurrentFrame(),
                                        "A logged-in student is required to view the curriculum.");

                                        return;
                                }

                                studentID = student.getUserID();
                                loadAcademicYears();
                        }
                });
                // loadAcademicYears();
        }

        /**
         * Builds the academic-year selector, curriculum tabs, and page navigation controls.
         */
        private void initializeComponents() {

                setLayout(new BorderLayout(10, 10));
                setBorder(new EmptyBorder(15, 12, 15, 12));

                // ----------------------------------
                // TOP BAR
                // ----------------------------------

                JPanel top = new JPanel(new BorderLayout(10, 10));

                backButton = new JButton("Back to Homepage");
                confirmButton = new JButton("Confirm Selection");

                JPanel yearPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));

                yearPanel.add(new JLabel("Academic Year:"));

                academicYearCombo = new JComboBox<>();
                academicYearCombo.setPreferredSize(new Dimension(180, 28));

                yearPanel.add(academicYearCombo);

                top.add(backButton, BorderLayout.WEST);
                top.add(yearPanel, BorderLayout.CENTER);
                top.add(confirmButton, BorderLayout.EAST);

                add(top, BorderLayout.NORTH);

                // ----------------------------------
                // TABS
                // ----------------------------------

                tabs = new JTabbedPane();

                tabs.addTab("Current Curriculum", createCurriculumTab());
                tabs.addTab("Subject Selection", createSelectionTab());

                add(tabs, BorderLayout.CENTER);

                // ----------------------------------
                // LISTENERS
                // ----------------------------------

                academicYearCombo.addActionListener(e -> {
                        refreshSelectedAcademicYear();
                });

                backButton.addActionListener(e -> {
                        app.goBack();
                });

                confirmButton.addActionListener(e -> handleConfirm());
        }

        /**
         * Builds the tab for browsing available optionals and staging a selection.
         *
         * @return configured subject-selection panel
         */
        private JPanel createSelectionTab() {

                JPanel panel = new JPanel();

                panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

                // ----------------------------------
                // Selection Information
                // ----------------------------------

                selectionCountLabel = new JLabel("Current Selection: 0");

                selectionStatusLabel = new JLabel(" ");

                panel.add(selectionCountLabel);
                panel.add(Box.createVerticalStrut(5));
                panel.add(selectionStatusLabel);
                panel.add(Box.createVerticalStrut(10));

                // ----------------------------------
                // Available Subjects Table
                // ----------------------------------

                availableModel = new DefaultTableModel(
                                new Object[] { "Code", "Subject" },
                                0) {
                        /**
                         * Keeps available-subject rows read-only.
                         *
                         * @param row model row being queried
                         * @param column model column being queried
                         * @return {@code false} because subjects are selected using the action buttons
                         */
                        @Override
                        public boolean isCellEditable(int row, int column) {
                                return false;
                        }
                };

                availableTable = new JTable(availableModel);
                availableTable.setSelectionMode(
                                ListSelectionModel.SINGLE_SELECTION);

                JScrollPane availableScroll = new JScrollPane(availableTable);

                availableScroll.setBorder(
                                BorderFactory.createTitledBorder("Available Optional Subjects"));

                panel.add(availableScroll);
                panel.add(Box.createVerticalStrut(10));

                // ----------------------------------
                // Add Button
                // ----------------------------------

                addButton = new JButton("Add Subject");

                JPanel actionButtonsPanel =
                        new JPanel(
                                new FlowLayout(
                                        FlowLayout.CENTER,
                                        10,
                                        0
                                )
                        );

                actionButtonsPanel.add(addButton);
                // addButtonPanel.add(viewAvailableButton);

                // ----------------------------------
                // Remove Button
                // ----------------------------------

                removeButton = new JButton("Remove Subject");

                // removeButton.setAlignmentX(Component.CENTER_ALIGNMENT);
                // panel.add(removeButton);

                // ----------------------------------
                // Remove Button
                // ----------------------------------

                instructionsButton = new JButton("View Add/Remove Instructions");

                actionButtonsPanel.add(removeButton);
                actionButtonsPanel.add(instructionsButton);


                // ----------------------------------
                // Instructions Button
                // ----------------------------------


                panel.add(actionButtonsPanel);

                // addButton.setAlignmentX(Component.CENTER_ALIGNMENT);

                // panel.add(addButton);
                panel.add(Box.createVerticalStrut(10));

                // ----------------------------------
                // Pending Selection List
                // ----------------------------------

                selectedListModel = new DefaultListModel<>();

                selectedList = new JList<>(selectedListModel);

                selectedList.setSelectionMode(
                                ListSelectionModel.SINGLE_SELECTION);

                selectedList.setCellRenderer(new DefaultListCellRenderer() {

                        /**
                         * Displays each pending subject by its code and name.
                         *
                         * @param list list whose item is being rendered
                         * @param value value being rendered
                         * @param index item index
                         * @param isSelected whether the item is selected
                         * @param cellHasFocus whether the item has focus
                         * @return renderer label configured with the subject's code and name
                         */
                        @Override
                        public Component getListCellRendererComponent(
                                        JList<?> list,
                                        Object value,
                                        int index,
                                        boolean isSelected,
                                        boolean cellHasFocus) {

                                JLabel label = (JLabel) super.getListCellRendererComponent(
                                                list,
                                                value,
                                                index,
                                                isSelected,
                                                cellHasFocus);

                                if (value instanceof Subject subject) {
                                        label.setText(
                                                        subject.getSubjectCode()
                                                                        + " - "
                                                                        + subject.getSubjectName());
                                }

                                return label;
                        }
                });

                JScrollPane selectedScroll = new JScrollPane(selectedList);

                selectedScroll.setBorder(
                                BorderFactory.createTitledBorder("Pending Subject Selections"));

                panel.add(selectedScroll);
                // panel.add(Box.createVerticalStrut(10));

                // ----------------------------------
                // Listeners
                // ----------------------------------

                addButton.addActionListener(e -> handleAdd());

                removeButton.addActionListener(e -> handleRemove());

                instructionsButton.addActionListener(event -> {
                     new RulesDialog(app.getCurrentFrame(), "Curriculum Edit Rules", ruleSet);
                });

                return panel;
        }

        /**
         * Builds the tab showing the current core and selected optional subjects.
         *
         * @return configured curriculum display panel
         */
        private JPanel createCurriculumTab() {

                JPanel panel = new JPanel();

                panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

                // ----------------------------------
                // Academic Year Information
                // ----------------------------------

                yearLabel = new JLabel("Academic Year: ");

                yearLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

                panel.add(yearLabel);
                panel.add(Box.createVerticalStrut(10));

                // ----------------------------------
                // Core Subjects
                // ----------------------------------

                coreModel = new DefaultTableModel(
                                new Object[] { "Code", "Subject" },
                                0) {
                        /**
                         * Keeps the core-subject rows read-only.
                         *
                         * @param row model row being queried
                         * @param column model column being queried
                         * @return {@code false} because curriculum rows are display-only
                         */
                        @Override
                        public boolean isCellEditable(int row, int column) {
                                return false;
                        }
                };

                coreSubjectsTable = new JTable(coreModel);

                JScrollPane coreScroll = new JScrollPane(coreSubjectsTable);

                coreScroll.setBorder(
                                BorderFactory.createTitledBorder("Core Subjects"));

                panel.add(coreScroll);
                panel.add(Box.createVerticalStrut(15));

                // ----------------------------------
                // Selected Optional Subjects
                // ----------------------------------

                selectedModel = new DefaultTableModel(
                                new Object[] { "Code", "Subject" },
                                0) {
                        /**
                         * Keeps selected-subject rows read-only.
                         *
                         * @param row model row being queried
                         * @param column model column being queried
                         * @return {@code false} because curriculum rows are display-only
                         */
                        @Override
                        public boolean isCellEditable(int row, int column) {
                                return false;
                        }
                };

                selectedSubjectsTable = new JTable(selectedModel);

                JScrollPane selectedScroll = new JScrollPane(selectedSubjectsTable);

                selectedScroll.setBorder(
                                BorderFactory.createTitledBorder(
                                                "Selected Optional Subjects"));

                panel.add(selectedScroll);

                return panel;
        }

        // ----------------------------------
        // ACADEMIC YEARS
        // ----------------------------------

        /**
         * Loads the academic years in which this student is enrolled.
         */
        private void loadAcademicYears() {

                try {

                        Map<Integer, String> academicYears = studentManagementService
                                        .getStudentAcademicYears(studentID);

                        academicYearCombo.removeAllItems();

                        for (Map.Entry<Integer, String> entry : academicYears.entrySet()) {

                                academicYearCombo.addItem(
                                                new AcademicYearOption(
                                                                entry.getKey(),
                                                                entry.getValue()));
                        }

                        if (academicYearCombo.getItemCount() == 0) {

                                setEditingEnabled(false);

                                JOptionPane.showMessageDialog(
                                                this,
                                                "No academic-year enrolments were found.");

                                return;
                        }

                        academicYearCombo.setSelectedIndex(0);

                        refreshSelectedAcademicYear();

                } catch (SQLException exception) {

                        showDatabaseError(exception);
                }
        }

        /**
         * Loads rules and curriculum data for the currently selected academic year.
         */
        private void refreshSelectedAcademicYear() {

                if (academicYearCombo == null) {
                        return;
                }

                AcademicYearOption option = (AcademicYearOption) academicYearCombo.getSelectedItem();

                if (option == null) {
                        return;
                }

                selectedAcademicYearID = option.getAcademicYearID();

                selectedListModel.clear();

                try {

                        StudentCurriculumRepository.CurriculumInfo info = curriculumService.getCurriculumInfo(
                                        studentID,
                                        selectedAcademicYearID);

                        minimumOptionalSubjects = info.minOptionalSubjects();
                        maximumOptionalSubjects = info.maxOptionalSubjects();

                        curriculumComplete = info.complete();
                        academicYearEnded = info.ended();

                        existingOptionalCount = 0;

                        refreshCurriculumTab();
                        refreshSelectionTab();

                        yearLabel.setText(
                                        "Academic Year: " + info.academicYearName());

                        updateCounter();
                        updateEditingState();

                } catch (SQLException exception) {

                        showDatabaseError(exception);
                        setEditingEnabled(false);
                }
        }

        // ----------------------------------
        // CURRICULUM DISPLAY
        // ----------------------------------

        /**
         * Reloads core and selected optional subjects into the curriculum display tables.
         *
         * @throws SQLException if curriculum data cannot be retrieved
         */
        private void refreshCurriculumTab() throws SQLException {

                coreModel.setRowCount(0);
                selectedModel.setRowCount(0);

                List<Subject> coreSubjects = curriculumService.getCoreSubjects(
                                studentID,
                                selectedAcademicYearID);

                for (Subject subject : coreSubjects) {

                        coreModel.addRow(new Object[] {
                                        subject.getSubjectCode(),
                                        subject.getSubjectName()
                        });
                }

                List<Subject> selectedSubjects = curriculumService.getSelectedSubjects(
                                studentID,
                                selectedAcademicYearID);

                existingOptionalCount = selectedSubjects.size();

                for (Subject subject : selectedSubjects) {

                        selectedModel.addRow(new Object[] {
                                        subject.getSubjectCode(),
                                        subject.getSubjectName()
                        });
                }
        }

        // ----------------------------------
        // AVAILABLE SUBJECTS
        // ----------------------------------

        /**
         * Reloads optional subjects available for selection in the selected academic year.
         *
         * @throws SQLException if available subjects cannot be retrieved
         */
        private void refreshSelectionTab() throws SQLException {

                availableModel.setRowCount(0);
                availableSubjects.clear();

                List<Subject> subjects = curriculumService.getAvailableOptionals(
                                studentID,
                                selectedAcademicYearID);

                for (Subject subject : subjects) {

                        availableSubjects.add(subject);

                        availableModel.addRow(new Object[] {
                                        subject.getSubjectCode(),
                                        subject.getSubjectName()
                        });
                }
        }

        // ----------------------------------
        // ADD / REMOVE SUBJECTS
        // ----------------------------------

        /**
         * Adds the selected available subject to the pending selection if limits allow it.
         */
        private void handleAdd() {

                if (curriculumComplete || academicYearEnded) {
                        return;
                }

                int row = availableTable.getSelectedRow();

                if (row < 0) {
                        JOptionPane.showMessageDialog(
                                        this,
                                        "Select a subject first.");
                        return;
                }

                int modelRow = availableTable.convertRowIndexToModel(row);

                Subject subject = availableSubjects.get(modelRow);

                if (containsSubject(selectedListModel, subject.getSubjectID())) {
                        return;
                }

                int totalCount = existingOptionalCount + selectedListModel.size();

                if (totalCount >= maximumOptionalSubjects) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "You have reached the maximum number of optional subjects.");

                        return;
                }

                selectedListModel.addElement(subject);

                updateCounter();
        }

        /**
         * Removes the selected subject from the pending optional-subject selection.
         */
        private void handleRemove() {

                if (curriculumComplete || academicYearEnded) {
                        return;
                }

                Subject selected = selectedList.getSelectedValue();

                if (selected == null) {
                        JOptionPane.showMessageDialog(
                                        this,
                                        "Select a subject first.");
                        return;
                }

                selectedListModel.removeElement(selected);

                updateCounter();
        }

        /**
         * Checks whether a subject identifier is already present in a pending list.
         *
         * @param model pending subject list to inspect
         * @param subjectID subject identifier to search for
         * @return {@code true} if the list already contains the subject
         */
        private boolean containsSubject(
                        DefaultListModel<Subject> model,
                        int subjectID) {

                for (int i = 0; i < model.size(); i++) {

                        if (model.get(i).getSubjectID() == subjectID) {
                                return true;
                        }
                }

                return false;
        }

        // ----------------------------------
        // COUNTER AND EDITING STATE
        // ----------------------------------

        /**
         * Updates the optional-subject count and minimum/maximum summary.
         */
        private void updateCounter() {

                if (selectionCountLabel == null) {
                        return;
                }

                int totalCount = existingOptionalCount + selectedListModel.size();

                selectionCountLabel.setText(
                                "Optional Subjects: "
                                                + totalCount
                                                + " / "
                                                + maximumOptionalSubjects
                                                + " (Minimum: "
                                                + minimumOptionalSubjects
                                                + ")");
        }

        /**
         * Updates editing availability and the message describing the curriculum state.
         */
        private void updateEditingState() {

                boolean editable = !curriculumComplete && !academicYearEnded;

                setEditingEnabled(editable);

                if (curriculumComplete) {

                        selectionStatusLabel.setText(
                                        "Curriculum confirmed. Subject selection is locked.");

                } else if (academicYearEnded) {

                        selectionStatusLabel.setText(
                                        "This academic year has ended. Subject selection is locked.");

                } else {

                        selectionStatusLabel.setText(
                                        "Select your optional subjects and confirm when ready.");
                }
        }

        /**
         * Enables or disables subject-selection and curriculum confirmation controls.
         *
         * @param enabled whether editing controls should be enabled
         */
        private void setEditingEnabled(boolean enabled) {

                if (addButton != null) {
                        addButton.setEnabled(enabled);
                }

                if (removeButton != null) {
                        removeButton.setEnabled(enabled);
                }

                if (confirmButton != null) {
                        confirmButton.setEnabled(enabled);
                }

                if (availableTable != null) {
                        availableTable.setEnabled(enabled);
                }

                if (selectedList != null) {
                        selectedList.setEnabled(enabled);
                }
        }

        // ----------------------------------
        // CONFIRMATION
        // ----------------------------------

        /**
         * Validates the optional-subject count and confirms the curriculum with the service.
         */
        private void handleConfirm() {

                if (curriculumComplete || academicYearEnded) {
                        return;
                }

                int totalCount = existingOptionalCount + selectedListModel.size();

                if (totalCount < minimumOptionalSubjects) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "You must select at least "
                                                        + minimumOptionalSubjects
                                                        + " optional subjects.");

                        return;
                }

                if (totalCount > maximumOptionalSubjects) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "You cannot select more than "
                                                        + maximumOptionalSubjects
                                                        + " optional subjects.");

                        return;
                }

                int confirmation = JOptionPane.showConfirmDialog(
                                this,
                                "Are you sure you want to confirm your curriculum?",
                                "Confirm Curriculum",
                                JOptionPane.YES_NO_OPTION);

                if (confirmation != JOptionPane.YES_OPTION) {
                        return;
                }

                List<Integer> selectedSubjectIDs = new ArrayList<>();

                for (int i = 0; i < selectedListModel.size(); i++) {

                        selectedSubjectIDs.add(
                                        selectedListModel.get(i).getSubjectID());
                }

                try {

                        boolean confirmed = curriculumService.confirmCurriculum(
                                        studentID,
                                        selectedAcademicYearID,
                                        selectedSubjectIDs);

                        if (confirmed) {

                                JOptionPane.showMessageDialog(
                                                this,
                                                "Your curriculum has been confirmed successfully.");

                                selectedListModel.clear();

                                refreshSelectedAcademicYear();
                        }

} catch (SQLException | IllegalArgumentException | IllegalStateException exception) {

        JOptionPane.showMessageDialog(
                        this,
                        "Unable to confirm curriculum: "
                                        + exception.getMessage(),
                        "Curriculum Error",
                        JOptionPane.ERROR_MESSAGE);
}

        }
        // ----------------------------------
        // ERROR HANDLING
        // ----------------------------------

        /**
         * Shows a database error encountered while loading curriculum information.
         *
         * @param exception database exception to display
         */
        private void showDatabaseError(SQLException exception) {

                JOptionPane.showMessageDialog(
                                this,
                                "A database error occurred: "
                                                + exception.getMessage(),
                                "Database Error",
                                JOptionPane.ERROR_MESSAGE);
        }

        // ----------------------------------
        // ACADEMIC YEAR OPTION
        // ----------------------------------

        /**
         * Represents an academic-year choice in the curriculum selector.
         */
        private static class AcademicYearOption {

                private final int academicYearID;
                private final String academicYearName;

                /**
                 * Creates an academic-year selector item.
                 *
                 * @param academicYearID database identifier of the academic year
                 * @param academicYearName displayed academic-year name
                 */
                public AcademicYearOption(
                                int academicYearID,
                                String academicYearName) {

                        this.academicYearID = academicYearID;
                        this.academicYearName = academicYearName;
                }

                /**
                 * Gets the database identifier of the selected academic year.
                 *
                 * @return academic year ID
                 */
                public int getAcademicYearID() {
                        return academicYearID;
                }

                /**
                 * Returns the academic-year name for display in a Swing selector.
                 *
                 * @return displayed academic-year name
                 */
                @Override
                public String toString() {
                        return academicYearName;
                }
        }
}
