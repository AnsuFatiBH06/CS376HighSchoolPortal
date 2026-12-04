package com.highschoolportal.ui.adminpages;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import java.awt.BorderLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

// import java.sql.SQLException;

import com.highschoolportal.app.App;
import com.highschoolportal.services.SchoolAdministrationService;

/**
 * Displays rejected school registrations in a sortable, read-only table.
 */
public class RejectedSchoolsUI extends JPanel {
    private final App app;
    private final SchoolAdministrationService service = new SchoolAdministrationService();
    private JTable schoolsTable;
    private DefaultTableModel tableModel;

    /**
     * Creates the rejected-schools view and refreshes it when shown.
     *
     * @param app application controller used for page navigation
     */
    public RejectedSchoolsUI(App app) {
        this.app = app;
        initializeComponents();

        addComponentListener(new ComponentAdapter() {
            /**
             * Reloads rejected schools when this page becomes visible.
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
     * Configures the page layout, rejected-school table, and back navigation.
     */
    private void initializeComponents() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel up = new JPanel(new BorderLayout());
        JButton backButton = new JButton("Back to Homepage");
        up.add(backButton, BorderLayout.WEST);
        // JButton actionButton = new JButton("Promote to Approved");
        // up.add(actionButton, BorderLayout.EAST);

        JLabel heading = new JLabel("Rejected Schools");
        heading.setFont(heading.getFont().deriveFont(22f));
        up.add(heading, BorderLayout.SOUTH);

        add(up, BorderLayout.NORTH);

        backButton.addActionListener(event ->
            app.goBack()
        );

        // actionButton.addActionListener(event -> 
        //     handleApprove()
        // );

        tableModel = new DefaultTableModel(
                        new Object[]{
                                "ID",
                                "Name",
                                "Email",
                                "Email Domain",
                                "Address"
                        },
                        0
                ) {
        /**
         * Keeps rejected-school records read-only.
         *
         * @param row model row being queried
         * @param column model column being queried
         * @return {@code false} because this page does not edit school records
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
     * Reloads the table with schools whose registration was rejected.
     */
    private void refreshSchools() {
        try {
            tableModel.setRowCount(0);

            for(var school : service.getRejectedSchools()) {
                tableModel.addRow(new Object[]{
                                school.getSchoolID(),
                                school.getSchoolName(),
                                school.getSchoolEmail(),
                                school.getSchoolEmailDomain(),
                                school.getSchoolAddress()
                        }
                );
            }

        } catch(Exception exception) {
            JOptionPane.showMessageDialog(
                    this,
                    exception.getMessage()
            );
        }
    }

    // private void handleApprove() {
    //     if (showConfirmationPrompt("Are you sure want to now approve this school?", "Promote School to Approved") == JOptionPane.YES_OPTION) {
    //         int row = schoolsTable.getSelectedRow();

    //         if(row < 0) {
    //             JOptionPane.showMessageDialog(this, "Select a school first.");
    //             return;
    //         }
            
    //         int schoolID = (int) tableModel.getValueAt(row, 0);
            
    //         try {
    //             if (service.approveSchool(schoolID)) {
    //             JOptionPane.showMessageDialog(this, "School (ID: " + schoolID + ") has been promoted to 'Approved'.");
    //             refreshSchools();
    //             }
    //         } catch (SQLException exception) {
    //             JOptionPane.showMessageDialog(this, exception.getMessage());
    //         }
    //     }
    // }

    // private int showConfirmationPrompt(String message, String title) {
    //         return JOptionPane.showConfirmDialog(
    //             this,
    //             message,
    //             title,
    //             JOptionPane.YES_NO_OPTION
    //     );
    // }
}
