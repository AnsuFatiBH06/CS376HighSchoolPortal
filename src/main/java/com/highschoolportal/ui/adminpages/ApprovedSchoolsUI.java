package com.highschoolportal.ui.adminpages;

import javax.swing.*;
import java.awt.*;
import javax.swing.table.DefaultTableModel;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import com.highschoolportal.app.App;
import com.highschoolportal.services.SchoolAdministrationService;

/**
 * Displays approved schools in a sortable, read-only table for system administrators.
 */
public class ApprovedSchoolsUI extends JPanel {
    private final App app;
    private final SchoolAdministrationService service = new SchoolAdministrationService();
    private JTable schoolsTable;
    private DefaultTableModel tableModel;

    /**
     * Creates the approved-schools view and loads its data whenever the page is shown.
     *
     * @param app application controller used for page navigation
     */
    public ApprovedSchoolsUI(App app) {
        this.app = app;
        initializeComponents();

        addComponentListener(new ComponentAdapter() {
            /**
             * Refreshes the approved-school list when this page becomes visible.
             *
             * @param event component visibility event
             */
            @Override
            public void componentShown(ComponentEvent event) {
                refreshSchools();
            }
        });
    }

    /**
     * Builds the page layout, table model, and return-to-home navigation control.
     */
    private void initializeComponents() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel up = new JPanel(new BorderLayout());
        JButton backButton = new JButton("Back to Homepage");
        up.add(backButton, BorderLayout.WEST);

        JLabel heading = new JLabel("Existing Schools");
        heading.setFont(heading.getFont().deriveFont(22f));
        up.add(heading, BorderLayout.SOUTH);

        add(up, BorderLayout.NORTH);

        backButton.addActionListener(event ->
            app.goBack()
        );

        tableModel = new DefaultTableModel(
                        new Object[]{
                                "ID",
                                "Name",
                                "Email",
                                "EmailDomain",
                                "Address",
                                "Status"
                        },
                        0) {
        /**
         * Keeps the approved-school table read-only.
         *
         * @param row model row being queried
         * @param column model column being queried
         * @return {@code false} because school records cannot be edited here
         */
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

        schoolsTable = new JTable(tableModel);

        schoolsTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        schoolsTable.setAutoCreateRowSorter(true);

        JScrollPane scrollPane = new JScrollPane(schoolsTable);

        add(scrollPane, BorderLayout.CENTER);
    }

    /**
     * Replaces the table contents with the schools currently approved by the service.
     */
    private void refreshSchools() {
        try {
            tableModel.setRowCount(0);

            for(var school : service.getApprovedSchools()) {
                tableModel.addRow(
                        new Object[]{
                                school.getSchoolID(),
                                school.getSchoolName(),
                                school.getSchoolEmail(),
                                school.getSchoolEmailDomain(),
                                school.getSchoolAddress(),
                                school.getSchoolStatus()
                        }
                );
            }
        } catch(Exception exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage());
        }
    }
}
