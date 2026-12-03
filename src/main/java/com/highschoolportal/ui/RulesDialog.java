package com.highschoolportal.ui;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class RulesDialog extends JDialog {
    private JTextArea rulesArea;
    private JButton closeButton;

    public RulesDialog(JFrame parent, String windowTitle, String ruleSet) {
        super(parent, windowTitle, true);

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        rulesArea = new JTextArea(ruleSet);
        rulesArea.setEditable(false);
        rulesArea.setLineWrap(true);
        rulesArea.setWrapStyleWord(true);
        rulesArea.setFont(rulesArea.getFont().deriveFont(14f));

        add(new JScrollPane(rulesArea), BorderLayout.CENTER);

        closeButton = new JButton("Close");
        add(closeButton, BorderLayout.SOUTH);

        closeButton.addActionListener(event -> {
            dispose();
        });

        setSize(600, 350);
        setLocationRelativeTo(parent);
        setVisible(true);
    }
}
