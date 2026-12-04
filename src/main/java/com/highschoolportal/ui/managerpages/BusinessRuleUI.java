package com.highschoolportal.ui.managerpages;

import com.highschoolportal.app.App;
import com.highschoolportal.model.AcademicYear;
import com.highschoolportal.model.Manager;
import com.highschoolportal.services.BusinessRuleService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Manages academic years and the subject, exam-period, and completion rules for a school.
 */
public class BusinessRuleUI extends JPanel {

    private final App app;
    private final BusinessRuleService businessRuleService;

    private final JTextField nameField = new JTextField(18);
    private final JTextField startDateField = new JTextField(18);
    private final JTextField endDateField = new JTextField(18);
    private final JTextField minOptionalField = new JTextField("0", 18);
    private final JTextField maxOptionalField = new JTextField("0", 18);
    private final JTextField requiredPassedField = new JTextField("1", 18);

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[] {
                    "ID",
                    "Name",
                    "Start date",
                    "End date",
                    "Min optional",
                    "Max optional",
                    "Required passed",
                    "Ended"
            }, 0) {

        /**
         * Keeps academic-year rows read-only in the listing.
         *
         * @param row model row being queried
         * @param column model column being queried
         * @return {@code false} because changes use the form actions
         */
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable academicYearsTable = new JTable(tableModel);

    private int selectedAcademicYearID = -1;
    private JButton updateButton;
    private JButton endButton;

    /**
     * Creates the academic-year page with the standard business-rule service.
     *
     * @param app application controller used for navigation and manager session access
     */
    public BusinessRuleUI(App app) {
        this(app, new BusinessRuleService());

        addComponentListener(new ComponentAdapter() {
            /**
             * Refreshes the academic-year listing when this page becomes visible.
             *
             * @param event component visibility event
             */
            @Override
            public void componentShown(ComponentEvent event) {
                refreshAcademicYears();
            }
        });
    }

    /**
     * Creates the page with a supplied business-rule service.
     *
     * @param app application controller used for navigation and manager session access
     * @param businessRuleService service used to manage academic-year rules
     */
    BusinessRuleUI(App app, BusinessRuleService businessRuleService) {
        this.app = app;
        this.businessRuleService = businessRuleService;

        initializeComponents();

        addComponentListener(new ComponentAdapter() {
            /**
             * Refreshes the academic-year listing when this page becomes visible.
             *
             * @param event component visibility event
             */
            @Override
            public void componentShown(ComponentEvent event) {
                refreshAcademicYears();
            }
        });
    }

    /**
     * Builds the academic-year form, table, and rule-management controls.
     */
    private void initializeComponents() {

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JLabel heading = new JLabel("Academic Year Management");
        heading.setFont(heading.getFont().deriveFont(22f));

        add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        JPanel form = new JPanel(new GridBagLayout());

        form.setBorder(BorderFactory.createTitledBorder(
                "Academic year details and business rules"));

        GridBagConstraints constraints = new GridBagConstraints();

        constraints.insets = new Insets(5, 7, 5, 7);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        addField(form, constraints, 0, "Academic year name", nameField);
        addField(form, constraints, 1, "Start date (YYYY-MM-DD)", startDateField);
        addField(form, constraints, 2, "End date (YYYY-MM-DD)", endDateField);
        addField(form, constraints, 3, "Minimum optional subjects", minOptionalField);
        addField(form, constraints, 4, "Maximum optional subjects", maxOptionalField);
        addField(form, constraints, 5, "Required passed subjects", requiredPassedField);

        JLabel note = new JLabel(
                "Rules are saved separately for each academic year.");

        constraints.gridx = 0;
        constraints.gridy = 6;
        constraints.gridwidth = 2;

        form.add(note, constraints);

        JButton createButton = new JButton("Create Academic Year");
        updateButton = new JButton("Update Selected Year's Rules");
        endButton = new JButton("End Selected Academic Year");
        JButton clearButton = new JButton("Clear Selection");

        JButton examPeriodButton = new JButton("Enable/Disable Exam Period");

        JPanel actions = new JPanel();

        actions.add(createButton);
        actions.add(updateButton);
        actions.add(examPeriodButton);
        actions.add(endButton);
        actions.add(clearButton);

        JPanel formContainer = new JPanel(new BorderLayout(5, 8));

        formContainer.add(form, BorderLayout.CENTER);
        formContainer.add(actions, BorderLayout.SOUTH);

        academicYearsTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        academicYearsTable.setAutoCreateRowSorter(true);

        JScrollPane tableScroll = new JScrollPane(academicYearsTable);

        tableScroll.setBorder(BorderFactory.createTitledBorder(
                "Academic years for your school"));

        content.add(formContainer, BorderLayout.NORTH);
        content.add(tableScroll, BorderLayout.CENTER);

        add(content, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());

        JButton backButton = new JButton("Back to Manager Home");
        JButton refreshYearsButton = new JButton("Refresh Academic Years");

        bottom.add(backButton, BorderLayout.WEST);
        bottom.add(refreshYearsButton, BorderLayout.EAST);

        add(bottom, BorderLayout.SOUTH);

        createButton.addActionListener(event -> createAcademicYear());
        updateButton.addActionListener(event -> updateSelectedRules());
        examPeriodButton.addActionListener(event -> handleEnableDisableExamPeriod());
        endButton.addActionListener(event -> endSelectedAcademicYear());
        clearButton.addActionListener(event -> clearForm());
        backButton.addActionListener(event -> app.goBack());
        refreshYearsButton.addActionListener(event -> refreshAcademicYears());

        academicYearsTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                loadSelectedAcademicYear();
            }
        });
    }

    /**
     * Adds a labeled text input to the academic-year form.
     *
     * @param panel form panel receiving the controls
     * @param constraints grid constraints used to position the controls
     * @param row form row index
     * @param label text displayed for the input
     * @param field text field to add
     */
    private void addField(
            JPanel panel,
            GridBagConstraints constraints,
            int row,
            String label,
            JTextField field) {

        constraints.gridwidth = 1;
        constraints.gridx = 0;
        constraints.gridy = row;

        panel.add(new JLabel(label), constraints);

        constraints.gridx = 1;

        panel.add(field, constraints);
    }

    /**
     * Parses the form values and creates a new academic year for the current manager.
     */
    private void createAcademicYear() {

        Manager manager = (Manager) app.getCurrentUser();

        if (manager == null) {
            showError(
                    "There is no manager session. Please sign in as a school manager.");
            return;
        }

        try {
            LocalDate startDate = LocalDate.parse(startDateField.getText().trim());

            LocalDate endDate = LocalDate.parse(endDateField.getText().trim());

            int minOptional = parseInteger(
                    minOptionalField, "Minimum optional subjects");

            int maxOptional = parseInteger(
                    maxOptionalField, "Maximum optional subjects");

            int requiredPassed = parseInteger(
                    requiredPassedField, "Required passed subjects");

            AcademicYear created = businessRuleService.createAcademicYear(
                    manager,
                    nameField.getText(),
                    startDate,
                    endDate,
                    minOptional,
                    maxOptional,
                    requiredPassed);

            JOptionPane.showMessageDialog(
                    this,
                    "Academic year '" + created.getName()
                            + "' was created successfully.",
                    "Academic year created",
                    JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            refreshAcademicYears();

        } catch (DateTimeParseException exception) {

            showError(
                    "Enter dates in YYYY-MM-DD format, for example 2026-09-01.");

        } catch (NumberFormatException exception) {

            showError(exception.getMessage());

        } catch (IllegalArgumentException | IllegalStateException exception) {

            showError(exception.getMessage());

        } catch (SQLException exception) {

            showError(databaseErrorMessage(exception));
        }
    }

    /**
     * Saves updated subject-selection rules for the selected academic year.
     */
    private void updateSelectedRules() {

        Manager manager = (Manager) app.getCurrentUser();

        if (manager == null) {
            showError(
                    "There is no manager session. Please sign in as a school manager.");
            return;
        }

        if (selectedAcademicYearID <= 0) {
            showError("Select an academic year from the table first.");
            return;
        }

        try {
            int minOptional = parseInteger(
                    minOptionalField, "Minimum optional subjects");

            int maxOptional = parseInteger(
                    maxOptionalField, "Maximum optional subjects");

            int requiredPassed = parseInteger(
                    requiredPassedField, "Required passed subjects");

            businessRuleService.updateRules(
                    manager,
                    selectedAcademicYearID,
                    minOptional,
                    maxOptional,
                    requiredPassed);

            JOptionPane.showMessageDialog(
                    this,
                    "Academic-year rules updated successfully.",
                    "Rules updated",
                    JOptionPane.INFORMATION_MESSAGE);

            refreshAcademicYears();

        } catch (NumberFormatException exception) {

            showError(exception.getMessage());

        } catch (IllegalArgumentException | IllegalStateException exception) {

            showError(exception.getMessage());

        } catch (SQLException exception) {

            showError(databaseErrorMessage(exception));
        }
    }

    /**
     * Enables or disables the selected academic year's examination period.
     */
    private void handleEnableDisableExamPeriod() {
        Manager manager = (Manager) app.getCurrentUser();

        if (manager == null) {
            showError(
                    "There is no manager session. Please sign in as a school manager.");
            return;
        }

        if (selectedAcademicYearID <= 0) {
            showError("Select an academic year from the table first.");
            return;
        }

        Object[] options = {
                "Enable",
                "Disable",
                "Cancel"
        };

        int choice = JOptionPane.showOptionDialog(
                        this,
                        "Choose an action.",
                        "School Approval",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        options,
                        options[0]
                );

        try {
            switch (choice) {
                case 0 -> {
                    if (businessRuleService.enableExamPeriod(manager, selectedAcademicYearID)) {
                        JOptionPane.showMessageDialog(this, "You have successfuly enabled examination period for this academic year");
                    }
                }

                case 1 -> {
                    if (businessRuleService.disableExamPeriod(manager, selectedAcademicYearID)) {
                        JOptionPane.showMessageDialog(this, "You have successfuly disabled examination period for this academic year");
                    }
                }
                
            }
        } catch (Exception exception) {
            showError(exception.getMessage());
        }
    }

    /**
     * Confirms and marks the selected academic year as ended.
     */
    private void endSelectedAcademicYear() {

        Manager manager = (Manager) app.getCurrentUser();

        if (manager == null) {
            showError(
                    "There is no manager session. Please sign in as a school manager.");
            return;
        }

        if (selectedAcademicYearID <= 0) {
            showError("Select an academic year from the table first.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to end this academic year?\n\n"
                        + "This action cannot be undone.",
                "Confirm academic year completion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            businessRuleService.endAcademicYear(
                    manager,
                    selectedAcademicYearID);

            JOptionPane.showMessageDialog(
                    this,
                    "The academic year was ended successfully.",
                    "Academic year ended",
                    JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            refreshAcademicYears();

        } catch (IllegalArgumentException | IllegalStateException exception) {

            showError(exception.getMessage());

        } catch (SQLException exception) {

            showError(databaseErrorMessage(exception));
        }
    }

    /**
     * Parses an integer from a form field and reports which named value is invalid.
     *
     * @param field field containing the integer text
     * @param fieldName human-readable name used in the validation error
     * @return parsed integer value
     * @throws NumberFormatException if the field does not contain a whole number
     */
    private int parseInteger(JTextField field, String fieldName) {

        try {
            return Integer.parseInt(field.getText().trim());

        } catch (NumberFormatException exception) {

            throw new NumberFormatException(
                    fieldName + " must be a whole number.");
        }
    }

    /**
     * Reloads the current manager's academic years into the table.
     */
    private void refreshAcademicYears() {

        tableModel.setRowCount(0);

        Manager manager = (Manager) app.getCurrentUser();

        if (manager == null || manager.getSchoolID() <= 0) {
            return;
        }

        try {
            List<AcademicYear> years = businessRuleService.getAcademicYears(manager);

            for (AcademicYear year : years) {
                tableModel.addRow(new Object[] {
                        year.getAcademicYearID(),
                        year.getName(),
                        year.getStartDate(),
                        year.getEndDate(),
                        year.getMinOptionalSubjects(),
                        year.getMaxOptionalSubjects(),
                        year.getRequiredPassedSubjects(),
                        year.isEnded() ? "Yes" : "No"
                });
            }

        } catch (SQLException | IllegalStateException exception) {

            showError(databaseErrorMessage(exception));
        }
    }

    /**
     * Loads the selected academic year's rules into the form and updates ended-year controls.
     */
    private void loadSelectedAcademicYear() {

        int viewRow = academicYearsTable.getSelectedRow();

        if (viewRow < 0) {
            return;
        }

        int row = academicYearsTable.convertRowIndexToModel(viewRow);

        selectedAcademicYearID = (int) tableModel.getValueAt(row, 0);
        boolean ended = "Yes".equals(
                tableModel.getValueAt(row, 7));

        updateButton.setEnabled(!ended);
        endButton.setEnabled(!ended);
        nameField.setText(
                String.valueOf(tableModel.getValueAt(row, 1)));

        startDateField.setText(
                String.valueOf(tableModel.getValueAt(row, 2)));

        endDateField.setText(
                String.valueOf(tableModel.getValueAt(row, 3)));

        minOptionalField.setText(
                String.valueOf(tableModel.getValueAt(row, 4)));

        maxOptionalField.setText(
                String.valueOf(tableModel.getValueAt(row, 5)));

        requiredPassedField.setText(
                String.valueOf(tableModel.getValueAt(row, 6)));
    }

    /**
     * Clears the form and removes the current academic-year selection.
     */
    private void clearForm() {

        selectedAcademicYearID = -1;

        academicYearsTable.clearSelection();

        nameField.setText("");
        startDateField.setText("");
        endDateField.setText("");

        minOptionalField.setText("0");
        maxOptionalField.setText("0");
        requiredPassedField.setText("1");
        
        updateButton.setEnabled(false);
        endButton.setEnabled(false);
    }

    /**
     * Displays an academic-year operation error.
     *
     * @param message details to display
     */
    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Academic year",
                JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Produces a user-facing message for an academic-year persistence failure.
     *
     * @param exception exception raised by the persistence operation
     * @return actionable error message with available exception details
     */
    private String databaseErrorMessage(Exception exception) {

        String message = exception.getMessage();

        if (message != null
                && (message.contains("Unknown column")
                        || message.contains("doesn't exist"))) {

            return "The database schema may be missing required academic-year "
                    + "columns. Check that the academic-year migrations have "
                    + "been applied before using this feature.\n"
                    + message;
        }

        return "The academic-year operation could not be completed. "
                + "Check the database connection and schema.\n"
                + (message == null
                        ? exception.getClass().getSimpleName()
                        : message);
    }

    
}
