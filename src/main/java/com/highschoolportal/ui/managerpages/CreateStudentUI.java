package com.highschoolportal.ui.managerpages;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import com.highschoolportal.app.App;
import com.highschoolportal.model.Manager;
import com.highschoolportal.model.StudentEnrollmentRequest;
import com.highschoolportal.model.StudentImportResult;
import com.highschoolportal.repository.SubjectAcademicYearRepository;
import com.highschoolportal.services.StudentManagementService;
import com.highschoolportal.services.SubjectAcademicYearService;

/**
 * Creates student accounts individually or imports multiple students from a CSV file.
 */
public class CreateStudentUI extends JPanel {

    private final App app;
    private final StudentManagementService service = new StudentManagementService();
    private final SubjectAcademicYearService subjectAcadYearService = new SubjectAcademicYearService();

    private final JTextField firstNameField = new JTextField(20);
    private final JTextField lastNameField = new JTextField(20);
    private final JTextField dateOfBirthField = new JTextField(12);
    // private final JTextField academicYearField = new JTextField(10);
    private final JComboBox<SubjectAcademicYearRepository.AcademicYearOption> academicYearCombo = new JComboBox<>();

    private final JButton backButton = new JButton("Back to Homepage");
    private final JButton createButton = new JButton("Create Student");
    private final JButton importButton = new JButton("Import Students from CSV");

    private final JLabel statusLabel = new JLabel(" ");
    private final JProgressBar progressBar = new JProgressBar();

    /**
     * Creates the student form and loads available academic years when shown.
     *
     * @param app application controller used for navigation and manager session access
     */
    public CreateStudentUI(App app) {
        this.app = app;

        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel top = new JPanel(new BorderLayout());

        JLabel heading = new JLabel("Create Student Account");
        heading.setFont(heading.getFont().deriveFont(22f));

        top.add(backButton, BorderLayout.WEST);
        top.add(heading, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        backButton.addActionListener(event -> app.goBack());

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.anchor = GridBagConstraints.WEST;

        addField(form, c, 0, "First name:", firstNameField);
        addField(form, c, 1, "Last name:", lastNameField);
        addField(form, c, 2, "Date of birth (YYYY-MM-DD):", dateOfBirthField);
        // addField(form, c, 3, "Academic year ID:", academicYearField);
        addField(form, c, 3, "Academic year:", academicYearCombo);

        // Hint for the optional bulk import
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        form.add(new JLabel("Optional bulk import: choose a CSV (FirstName,LastName,DOB). "
                + "All students join the academic year ID above."), c);
        c.gridwidth = 1;

        // Status area shown above the buttons
        progressBar.setVisible(false);
        progressBar.setStringPainted(true);

        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusPanel.add(statusLabel);
        statusPanel.add(progressBar);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(importButton);
        actions.add(createButton);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(statusPanel, BorderLayout.NORTH);
        bottom.add(actions, BorderLayout.SOUTH);

        add(form, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        createButton.addActionListener(event -> createStudent());
        importButton.addActionListener(event -> importStudents());

        addComponentListener(new ComponentAdapter() {
            /**
             * Loads academic-year choices when the student form becomes visible.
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
     * Adds a labeled component to the student form at the specified row.
     *
     * @param form form panel receiving the controls
     * @param c grid constraints used to position the controls
     * @param row form row index
     * @param label text displayed beside the input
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

    // Locks or unlocks the form while an import is running
    /**
     * Enables or disables form controls and shows progress during an import.
     *
     * @param busy {@code true} while an import is running
     */
    private void setBusy(boolean busy) {
        backButton.setEnabled(!busy);
        createButton.setEnabled(!busy);
        importButton.setEnabled(!busy);
        firstNameField.setEnabled(!busy);
        lastNameField.setEnabled(!busy);
        dateOfBirthField.setEnabled(!busy);
        // academicYearField.setEnabled(!busy);
        academicYearCombo.setEnabled(!busy);
        progressBar.setVisible(busy);
    }

    /**
     * Creates and enrolls one student using the entered details and selected academic year.
     */
    private void createStudent() {
        var yearOption = (SubjectAcademicYearRepository.AcademicYearOption) academicYearCombo.getSelectedItem();

        if(yearOption == null) {
            showError("You should select an Academic Year");
            return;
        }

        int academicYearID = yearOption.academicYearID();

        try {
            int managerID = app.getCurrentUser().getUserID();

            StudentEnrollmentRequest request = new StudentEnrollmentRequest(
                    firstNameField.getText().trim(),
                    lastNameField.getText().trim(),
                    dateOfBirthField.getText().trim(),
                    academicYearID
            );

            int studentID = service.createStudentAndEnroll(managerID, request);

            statusLabel.setText("Student created successfully (ID " + studentID + ").");

            JOptionPane.showMessageDialog(this,
                    "Student account created successfully.\n"
                            + "Student ID: " + studentID);

            firstNameField.setText("");
            lastNameField.setText("");
            dateOfBirthField.setText("");
            // academicYearField.setText("");

        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(this,
                    "Enter a valid academic year ID.",
                    "Create Student",
                    JOptionPane.WARNING_MESSAGE);

        } catch (Exception exception) {
            JOptionPane.showMessageDialog(this,
                    exception.getMessage(),
                    "Create Student",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // Optional bulk option: imports students from a CSV file into the academic year above
    /**
     * Selects a CSV file and imports its student records asynchronously.
     */
    private void importStudents() {

        var yearOption = (SubjectAcademicYearRepository.AcademicYearOption) academicYearCombo.getSelectedItem();

        if(yearOption == null) {
            showError("You should select an Academic Year");
            return;
        }

        int academicYearID;

        try {
            academicYearID = yearOption.academicYearID();
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(this,
                    "Enter a valid academic year ID before importing.",
                    "Import Students",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV files", "csv"));

        if (fileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File csvFile = fileChooser.getSelectedFile();
        int managerID = app.getCurrentUser().getUserID();
        final int selectedAcademicYearID = academicYearID;

        // Show feedback straight away: the check phase has no known length
        setBusy(true);
        progressBar.setIndeterminate(true);
        progressBar.setString("");
        statusLabel.setText("Checking " + csvFile.getName() + "...");

        new SwingWorker<StudentImportResult, int[]>() {

            /**
             * Imports the chosen CSV and publishes progress from the worker thread.
             *
             * @return import result including created count and row errors
             * @throws Exception if the import operation fails
             */
            @Override
            protected StudentImportResult doInBackground() throws Exception {
                return service.importStudentsFromCsv(
                        managerID, selectedAcademicYearID, csvFile,
                        (done, total) -> publish(new int[]{done, total}));
            }

            // Runs on the Swing thread whenever progress is reported
            /**
             * Updates the progress bar and status label with the latest import counts.
             *
             * @param chunks progress updates published by the background import
             */
            @Override
            protected void process(List<int[]> chunks) {
                int[] latest = chunks.get(chunks.size() - 1);

                progressBar.setIndeterminate(false);
                progressBar.setMaximum(latest[1]);
                progressBar.setValue(latest[0]);
                progressBar.setString(latest[0] + " / " + latest[1]);
                statusLabel.setText("Creating students: " + latest[0]
                        + " of " + latest[1]);
            }

            /**
             * Displays the completed import summary or reports the worker failure.
             */
            @Override
            protected void done() {
                setBusy(false);
                progressBar.setIndeterminate(false);

                try {
                    StudentImportResult result = get();

                    StringBuilder message = new StringBuilder();
                    message.append("Students created: ")
                            .append(result.getCreatedCount());

                    if (!result.getErrors().isEmpty()) {
                        message.append("\n\nProblems found:\n");

                        int shown = Math.min(result.getErrors().size(), 15);

                        for (int i = 0; i < shown; i++) {
                            message.append("- ").append(result.getErrors().get(i)).append("\n");
                        }

                        if (result.getErrors().size() > shown) {
                            message.append("...and ")
                                    .append(result.getErrors().size() - shown)
                                    .append(" more");
                        }
                    }

                    if (result.getErrors().isEmpty()) {
                        statusLabel.setText("Import finished: "
                                + result.getCreatedCount() + " students created.");
                    } else if (result.getCreatedCount() == 0) {
                        statusLabel.setText("Import stopped: "
                                + result.getErrors().size()
                                + " problem(s) found. No students were created.");
                    } else {
                        statusLabel.setText("Import finished with problems: "
                                + result.getCreatedCount() + " created, "
                                + result.getErrors().size() + " failed.");
                    }

                    JOptionPane.showMessageDialog(CreateStudentUI.this, message.toString(),
                            "Import Students",
                            result.getErrors().isEmpty()
                                    ? JOptionPane.INFORMATION_MESSAGE
                                    : JOptionPane.WARNING_MESSAGE);

                    if (result.getCreatedCount() > 0) {
                        // academicYearField.setText("");
                    }

                } catch (Exception exception) {
                    Throwable cause = exception.getCause() != null
                            ? exception.getCause() : exception;

                    statusLabel.setText("Import failed: " + cause.getMessage());

                    JOptionPane.showMessageDialog(CreateStudentUI.this,
                            cause.getMessage(),
                            "Import Students",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /**
     * Reloads academic-year choices for the currently logged-in manager.
     */
    private void refreshAcademicYears() {

        academicYearCombo.removeAllItems();

        if(!(app.getCurrentUser() instanceof Manager manager)) {
            return;
        }

        try {
            for(var option : subjectAcadYearService.getAcademicYears(manager)) {
                academicYearCombo.addItem(option);
            }
        }
        catch(Exception exception) {
            showError(exception.getMessage());
        }
    }

    /**
     * Shows an error while loading academic years or working with student creation.
     *
     * @param message error details to display
     */
    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Load Academic Years",
                JOptionPane.ERROR_MESSAGE
        );
    }
}