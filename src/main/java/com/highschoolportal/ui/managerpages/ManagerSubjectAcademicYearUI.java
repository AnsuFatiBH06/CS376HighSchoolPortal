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
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import com.highschoolportal.app.App;
import com.highschoolportal.model.Manager;
import com.highschoolportal.model.Subject;
import com.highschoolportal.repository.SubjectAcademicYearRepository;
import com.highschoolportal.repository.SubjectAcademicYearRepository.AcademicYearOption;
import com.highschoolportal.services.SubjectAcademicYearService;
import com.highschoolportal.services.SubjectManagementService;
import com.highschoolportal.ui.RulesDialog;

public class ManagerSubjectAcademicYearUI extends JPanel {

    private final App app;

    private final SubjectAcademicYearService subjectAcadYearservice = new SubjectAcademicYearService();
    private final SubjectManagementService subjectManagementService = new SubjectManagementService();

    private final JComboBox<SubjectAcademicYearRepository.AcademicYearOption> academicYearCombo = new JComboBox<>();

    private final JCheckBox coreCheckBox = new JCheckBox("Core Subject");

    private final JTextField passMarkField = new JTextField("60.0", 15);

    private final JTextField maxMarkField = new JTextField("100.0", 15);

    private final JTextField examSeriesField = new JTextField("1", 15);

    private final JButton assignButton = new JButton("Assign Subject");

    private final JButton clearButton = new JButton("Clear Form");

    private final JButton ruleSetButton = new JButton("View Subject/AcademicYear Rules");

    private final JButton loadAcademicYearsButton = new JButton("Load Academic Years");

    private final JLabel ruleSet = new JLabel(
            """
            <html>
                <br />
                <p>1) All fields are required</p>
                <p>2) Pass Mark should be a decimal number (e.g. 65.0)</p>
                <p>3) Maximum Mark should be a decimal number (e.g. 100.0)</p>
                <p>4) Exam Series Number should be a positive integer (e.g. 2)</p>
            </html>
            """
        );

    private final DefaultTableModel tableModel = new DefaultTableModel(
                                                new Object[]{
                                                        "ID",
                                                        "Code",
                                                        "Name"
                                                },
                                                0) {

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable subjectsTable = new JTable(tableModel);

    private int selectedSubjectID = -1;

    public ManagerSubjectAcademicYearUI(App app) {
        this.app = app;

        initializeComponents();

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                refreshSubjects();
                refreshAcademicYears();
            }
        });
    }

    private void initializeComponents() {

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JLabel heading = new JLabel("Assign Subject to Academic Year");
        heading.setFont(heading.getFont().deriveFont(22f));

        add(heading, BorderLayout.NORTH);
        // academicYearCombo.setSize(15, 5);

        JPanel form = buildAssignmentForm();
        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(BorderFactory.createTitledBorder(
                "Assignment Form -- If Academic Years did not load, Press on the 'Load Academic Year' button"
        ));


        subjectsTable.setAutoCreateRowSorter(true);
        JScrollPane tableScroll = new JScrollPane(subjectsTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder(
                "Your Current Subjects -- If they did not load, Press on the 'Refresh Existing Subjects' button"
        ));

        subjectsTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                loadSelectedSubject();
            }
        });

        JSplitPane split = new JSplitPane(
                        JSplitPane.VERTICAL_SPLIT,
                        formScroll,
                        tableScroll
                    );

        split.setResizeWeight(0.45);

        add(split, BorderLayout.CENTER);

        JPanel down = new JPanel(new BorderLayout());
        JButton backButton = new JButton("Back to Homepage");
        JButton refreshButton = new JButton("Refresh Existing Subjects");
        down.add(refreshButton, BorderLayout.EAST);
        down.add(backButton, BorderLayout.WEST);

        backButton.addActionListener(
            event -> app.goBack()
        );

        refreshButton.addActionListener(
            event -> refreshSubjects()
        );

        assignButton.addActionListener(
            event -> {
                if (showConfirmationPrompt("Are you sure of assigning this subject?",
                                        "Confirm Subject Creation") == JOptionPane.YES_OPTION) {
                    assignSubject();
                }
            }
        );

        clearButton.addActionListener(event -> {
            if (showConfirmationPrompt("Are you sure of clearing your current form", 
                                        "Clear School Details") == JOptionPane.YES_OPTION) {
                clearForm();
            }
        });

        ruleSetButton.addActionListener(event -> {
            new RulesDialog(app.getCurrentFrame(), "Subject/AcademicYear Assignment Rules", ruleSet.getText());
        });

        loadAcademicYearsButton.addActionListener(event -> refreshAcademicYears());

        add(down, BorderLayout.SOUTH);
    }

    private JPanel buildAssignmentForm() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();

        c.insets = new Insets(5,5,5,5);

        addField(form, c, 0, "Academic Year", academicYearCombo);
        addField(form, c, 1, "Subject Type", coreCheckBox);
        addField(form, c, 2, "Pass Mark", passMarkField);
        addField(form, c, 3, "Max Mark", maxMarkField);
        addField(form, c, 4, "Exam Series Number", examSeriesField);

        JPanel buttons = new JPanel();

        buttons.add(assignButton);
        buttons.add(clearButton);
        buttons.add(ruleSetButton);
        buttons.add(loadAcademicYearsButton);

        c.gridx = 0;
        c.gridy = 5;
        c.gridwidth = 2;

        form.add(buttons, c);

        return form;
    }

    private void refreshAcademicYears() {

        academicYearCombo.removeAllItems();

        if(!(app.getCurrentUser() instanceof Manager manager)) {
            return;
        }

        try {
            for(var option : subjectAcadYearservice.getAcademicYears(manager)) {
                academicYearCombo.addItem(option);
            }
        }
        catch(Exception exception) {
            showError(exception.getMessage());
        }
    }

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

    private void addField(
            JPanel panel,
            GridBagConstraints constraints,
            int row,
            String label,
            JCheckBox checkBox) {

        constraints.gridwidth = 1;
        constraints.gridx = 0;
        constraints.gridy = row;

        panel.add(new JLabel(label), constraints);

        constraints.gridx = 1;

        panel.add(checkBox, constraints);
    }

    private void addField(
            JPanel panel,
            GridBagConstraints constraints,
            int row,
            String label,
            JComboBox<AcademicYearOption> comboBox) {

        constraints.gridwidth = 1;
        constraints.gridx = 0;
        constraints.gridy = row;

        panel.add(new JLabel(label), constraints);

        constraints.gridx = 1;

        panel.add(comboBox, constraints);
    }
    
    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Subject",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private int showConfirmationPrompt(String message, String title) {
            return JOptionPane.showConfirmDialog(
                this,
                message,
                title,
                JOptionPane.YES_NO_OPTION
        );
    }

    private void assignSubject() {

        if(selectedSubjectID < 0) {

            showError(
                    "Select a Subject first."
            );

            return;
        }

        var yearOption = (SubjectAcademicYearRepository.AcademicYearOption) academicYearCombo.getSelectedItem();

        if(yearOption == null) {
            showError("You should select an Academic Year");
            return;
        }

        try {
            String errorMessage = SubjectManagementService.validateRules(
                                                            Float.parseFloat(passMarkField.getText()),
                                                            Float.parseFloat(maxMarkField.getText()),
                                                            Integer.parseInt(examSeriesField.getText())
                                                        );
            if (errorMessage != null) {
                showError(errorMessage);
                return;
            }
        } catch(NumberFormatException exception) {
            showError(exception.getMessage());
        }

        try {
            subjectAcadYearservice.assignSubject(
                    (Manager) app.getCurrentUser(),
                    selectedSubjectID,
                    yearOption.academicYearID(),
                    coreCheckBox.isSelected(),
                    Float.parseFloat(passMarkField.getText()),
                    Float.parseFloat(maxMarkField.getText()),
                    Integer.parseInt(examSeriesField.getText())
            );

            JOptionPane.showMessageDialog(this, "Subject assigned successfully.");
        }
        catch(Exception exception) {
            showError(exception.getMessage());
        }
    }

    private void refreshSubjects() {

        tableModel.setRowCount(0);

        Manager manager = (Manager) app.getCurrentUser();

        if (manager == null || manager.getSchoolID() <= 0) {
            return;
        }

        try {
            List<Subject> subjectList = subjectManagementService.getSubjects(manager);

            for (Subject subject : subjectList) {
                tableModel.addRow(new Object[]{
                        subject.getSubjectID(),
                        subject.getSubjectCode(),
                        subject.getSubjectName()
                });
            }

        } catch (SQLException | IllegalStateException exception) {

            showError(databaseErrorMessage(exception));
        }
    }

    private void loadSelectedSubject() {
        int viewRow = subjectsTable.getSelectedRow();

        if (viewRow < 0) {
            return;
        }

        int row = subjectsTable.convertRowIndexToModel(viewRow);

        selectedSubjectID = (int) tableModel.getValueAt(row, 0);
    }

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

    // private float parseFloat(JTextField field, String fieldName) {
    //     try {
    //         return Float.parseFloat(field.getText().trim());

    //     } catch (NumberFormatException exception) {

    //         throw new NumberFormatException(
    //                 fieldName + " must be a decimal number (such as 60.0)."
    //         );
    //     }
    // }

    // private int parseInt(JTextField field, String fieldName) {
    //     try {
    //         return Integer.parseInt(field.getText().trim());

    //     } catch (NumberFormatException exception) {
    //         throw new NumberFormatException(
    //             fieldName + " must be a whole number (such as 2)."
    //         );
    //     }
    // }

    private void clearForm() {
        selectedSubjectID = -1;
        subjectsTable.clearSelection();


        // coreCheckBox ...set to unchecked

        passMarkField.setText("60.0");
        maxMarkField.setText("100.0");
        examSeriesField.setText("1");
    }
}