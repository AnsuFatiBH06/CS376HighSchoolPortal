package com.highschoolportal.ui.managerpages;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import java.sql.SQLException;
import java.util.List;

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

import com.highschoolportal.app.App;
import com.highschoolportal.model.Manager;
import com.highschoolportal.model.Subject;
import com.highschoolportal.services.SubjectManagementService;
import com.highschoolportal.ui.RulesDialog;

/**
 * Supports creation and browsing of the subjects registered for a manager's school.
 */
public class ManagerSubjectsUI extends JPanel {

    private final App app;
    private final SubjectManagementService subjectManagementService;

    private final JTextField nameField = new JTextField(18);
    private final JTextField codeField = new JTextField(18);

    private final String ruleSet =
            """
                1) All fields are required
                2) Subject Name should be between 3 and 45 characters
                3) Subject Name should match this regex:<br />^[A-Za-z0-9 '&-]+$
                4) Subject Code should be between 3 and 15 characters
                5) Subject Code can only include uppercase letters, numbers, and hyphens
            """
        ;

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{
                    "ID",
                    "Name",
                    "Code"
            }, 0) {

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable subjectsTable = new JTable(tableModel);

    private int selectedSubjectID = -1;

    /**
     * Creates the subject page with its standard subject-management service.
     *
     * @param app application controller used for navigation and session access
     */
    public ManagerSubjectsUI(App app) {
        this(app, new SubjectManagementService());
    }

    /**
     * Creates the subject page with an explicitly supplied service.
     *
     * @param app application controller used for navigation and session access
     * @param subjectManagementService service used to create and list subjects
     */
    ManagerSubjectsUI(App app, SubjectManagementService subjectManagementService) {
        this.app = app;
        this.subjectManagementService = subjectManagementService;

        initializeComponents();

        addComponentListener(new ComponentAdapter() {
            /**
             * Refreshes the subject list when this page becomes visible.
             *
             * @param event component visibility event
             */
            @Override
            public void componentShown(ComponentEvent event) {
                refreshSubjects();
            }
        });
    }

    /**
     * Configures the subject form, table, navigation, and event handlers.
     */
    private void initializeComponents() {

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JLabel heading = new JLabel("Subject Management");
        heading.setFont(heading.getFont().deriveFont(22f));

        add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        JPanel form = new JPanel(new GridBagLayout());

        form.setBorder(BorderFactory.createTitledBorder(
                "Create a new Subject"
        ));

        GridBagConstraints constraints = new GridBagConstraints();

        constraints.insets = new Insets(5, 7, 5, 7);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        addField(form, constraints, 0, "Subject Name", nameField);
        addField(form, constraints, 1, "Subject Code", codeField);


        // JLabel note = new JLabel(
        //         "Rules are saved separately for each academic year."
        // );

        constraints.gridx = 0;
        constraints.gridy = 6;
        constraints.gridwidth = 2;

        JButton ruleSetButton = new JButton("View Subject Rules");
        form.add(ruleSetButton, constraints);

        JButton createButton = new JButton("Create Subject");
        // JButton updateButton = new JButton("Update Selected Subject's Properties");
        JButton clearButton = new JButton("Clear Selection");

        JPanel actions = new JPanel();

        actions.add(createButton);
        // actions.add(updateButton);
        actions.add(clearButton);

        JPanel formContainer = new JPanel(new BorderLayout(5, 8));

        formContainer.add(form, BorderLayout.CENTER);
        formContainer.add(actions, BorderLayout.SOUTH);

        subjectsTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        subjectsTable.setAutoCreateRowSorter(true);

        JScrollPane tableScroll = new JScrollPane(subjectsTable);

        tableScroll.setBorder(BorderFactory.createTitledBorder(
                "Your Current Subjects -- If they did not load, Press on the 'Refresh Existing Subjects' button"
        ));

        content.add(formContainer, BorderLayout.NORTH);
        content.add(tableScroll, BorderLayout.CENTER);

        add(content, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());

        JButton backButton = new JButton("Back to Manager Home");
        bottom.add(backButton, BorderLayout.WEST);
        JButton refreshButton = new JButton("Refresh Existing Subjects");
        bottom.add(refreshButton, BorderLayout.EAST);

        add(bottom, BorderLayout.SOUTH);

        ruleSetButton.addActionListener(event -> {
            new RulesDialog(app.getCurrentFrame(), "Subject Creation Rules", ruleSet);
        });

        createButton.addActionListener(event -> {
            if (showConfirmationPrompt("Are you sure of creating this subject?",
                                        "Confirm Subject Creation") == JOptionPane.YES_OPTION) {
                createSubject();
            }
        });

        clearButton.addActionListener(event -> {
            if (showConfirmationPrompt("Are you sure of clearing your current form", 
                                        "Clear School Details") == JOptionPane.YES_OPTION) {
                clearForm();
            }
        });

        refreshButton.addActionListener(event -> refreshSubjects());
        
        backButton.addActionListener(event -> app.goBack());

        subjectsTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                loadSelectedSubject();
            }
        });
    }

    /**
     * Adds a labeled text field to the subject form at the specified row.
     *
     * @param panel form panel receiving the controls
     * @param constraints grid constraints used to position the controls
     * @param row form row index
     * @param label text displayed for the field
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
     * Validates and creates a subject for the logged-in manager's school.
     */
    private void createSubject() {

        Manager manager = (Manager) app.getCurrentUser();

        if (manager == null) {
            showError("There is no manager session. Please sign in as a school manager.");
            return;
        }

        try {
            String detailsValidError = SubjectManagementService.validateSubject(
                                                                                nameField.getText(),
                                                                                codeField.getText()
                                                                            );

            if (detailsValidError == null) {
                Subject created = subjectManagementService.createSubject(
                        manager,
                        nameField.getText(),
                        codeField.getText()
                );

                JOptionPane.showMessageDialog(
                        this,
                        "Subject '" + created.getSubjectName()
                                + "' was created successfully.",
                        "Subject created",
                        JOptionPane.INFORMATION_MESSAGE
                );

                clearForm();
                refreshSubjects();
            } else {
                showError(detailsValidError);
            }

        } catch (IllegalArgumentException | IllegalStateException exception) {

            showError(exception.getMessage());

        } catch (SQLException exception) {

            showError(databaseErrorMessage(exception));
        }
    }

    /**
     * Reloads subjects for the current manager into the table.
     */
    public void refreshSubjects() {

        tableModel.setRowCount(0);

        Manager manager = (Manager) app.getCurrentUser();

        if (manager == null || manager.getSchoolID() <= 0) {
            return;
        }

        try {
            List<Subject> subjectList = subjectManagementService.getSubjects(manager);

            for (Subject subject : subjectList) {
                // String isItCore = subject.getIsCore() ? "Core" : "Optional";
                tableModel.addRow(new Object[]{
                        subject.getSubjectID(),
                        subject.getSubjectName(),
                        subject.getSubjectCode()
                        // isItCore,
                        // subject.getPassMark(),
                        // subject.getMaxMark(),
                        // subject.getExamSeriesNumber()
                });
            }

        } catch (SQLException | IllegalStateException exception) {

            showError(databaseErrorMessage(exception));
        }
    }

    /**
     * Copies the selected table row's subject name and code into the form.
     */
    private void loadSelectedSubject() {
        int viewRow = subjectsTable.getSelectedRow();

        if (viewRow < 0) {
            return;
        }

        int row = subjectsTable.convertRowIndexToModel(viewRow);

        selectedSubjectID = (int) tableModel.getValueAt(row, 0);

        nameField.setText(String.valueOf(tableModel.getValueAt(row, 1)));
        codeField.setText(String.valueOf(tableModel.getValueAt(row, 2)));
        // optionalityField.setText(String.valueOf(tableModel.getValueAt(row, 3)));
        // passMarkField.setText(String.valueOf(tableModel.getValueAt(row, 4)));
        // maxMarkField.setText(String.valueOf(tableModel.getValueAt(row, 5)));
        // examSeriesNumberField.setText(String.valueOf(tableModel.getValueAt(row, 6)));
    }

    /**
     * Clears the subject form and table selection.
     */
    private void clearForm() {
        selectedSubjectID = -1;
        subjectsTable.clearSelection();

        nameField.setText("");
        codeField.setText("");
        // optionalityField.setText("core");

        // passMarkField.setText("60.0");
        // maxMarkField.setText("100.0");
        // examSeriesNumberField.setText("1");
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
     * Shows an error message in the subject-management page.
     *
     * @param message error details to display
     */
    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Subject",
                JOptionPane.ERROR_MESSAGE
        );
    }

    /**
     * Converts a subject database exception into an actionable UI message.
     *
     * @param exception exception raised while loading or saving subjects
     * @return message suitable for display, including exception details
     */
    private String databaseErrorMessage(Exception exception) {

        String message = exception.getMessage();

        // if (message != null
        //         && (message.contains("Unknown column")
        //         || message.contains("doesn't exist"))) {

        //     return "The database schema is missing the academic-year date columns. "
        //             + "Run the migration in "
        //             + "src/main/resources/db/migration/"
        //             + "V1_4__academic_year_dates_and_unique_name.sql "
        //             + "and try again.";
        // }

        return "The subject operation could not be completed. "
                + "Check the database connection and schema.\n"
                + (message == null
                ? exception.getClass().getSimpleName()
                : message);
    }
}