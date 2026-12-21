package com.ripple.view;

import com.ripple.controller.LoginController;
import com.ripple.controller.Result;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * The login window, shown before the main window.
 * It stays open until the login works or the user closes it.
 */
public class LoginDialog extends JDialog {

    private final LoginController controller;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final StatusBar statusBar = new StatusBar();
    /** Stays null until a login works. */
    private Result loginResult;

    /** Builds the window. */
    public LoginDialog(LoginController controller) {
        // no owner window yet; the cast to Dialog is what gives it a taskbar button on Windows
        super((Dialog) null, "Ripple — Log in", true);
        this.controller = controller;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel title = new JLabel("Ripple");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        fields.add(new JLabel("Username:"));
        fields.add(usernameField);
        fields.add(new JLabel("Password:"));
        fields.add(passwordField);

        JButton logInButton = FormHelper.button("Log in", "Log in to Ripple", this::logIn);
        getRootPane().setDefaultButton(logInButton); // Enter works in both fields
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.add(logInButton);

        JPanel form = new JPanel(new BorderLayout(0, 12));
        form.setBorder(BorderFactory.createEmptyBorder(20, 24, 8, 24));
        form.add(title, BorderLayout.NORTH);
        form.add(fields, BorderLayout.CENTER);
        form.add(buttons, BorderLayout.SOUTH);
        add(form, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);

        pack();
        setSize(Math.max(getWidth(), 420), getHeight()); // room for the longest message
        setResizable(false);
        setLocationRelativeTo(null); // center on screen
    }

    /** Waits for the user. Returns the successful result, or null if the window was closed. */
    public Result showAndWait() {
        setVisible(true); // the dialog is modal, so this line waits until it closes
        return loginResult;
    }

    private void logIn() {
        Result result = controller.logIn(usernameField.getText(), passwordField.getPassword());
        passwordField.setText("");
        if (result.success()) {
            loginResult = result;
            dispose();
        } else {
            statusBar.showResult(result);
            passwordField.requestFocusInWindow();
        }
    }
}
