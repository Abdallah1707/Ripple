package com.ripple.view;

import com.ripple.controller.Result;
import com.ripple.controller.UserController;
import com.ripple.model.User;
import com.ripple.model.UserRole;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Function;

/**
 * The Users screen, for Admins only: list and add users, change a role, activate or deactivate,
 * and reset a password. It only talks to {@link UserController}.
 */
public class UsersPanel extends JPanel implements Refreshable {

    private final UserController controller;
    private final StatusBar statusBar;

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Username", "Role", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false; // change users with the buttons, not in the table
        }
    };
    private final JTable table = new JTable(tableModel);
    /** Users in the same order as the table. */
    private List<User> users = List.of();

    private final JTextField usernameField = new JTextField(12);
    private final JPasswordField passwordField = new JPasswordField(12);
    private final JComboBox<UserRole> newRoleBox = new JComboBox<>(UserRole.values());

    private final JComboBox<UserRole> roleBox = new JComboBox<>(UserRole.values());
    private final JPasswordField newPasswordField = new JPasswordField(12);

    /** Builds the screen. */
    public UsersPanel(UserController controller, StatusBar statusBar) {
        super(new BorderLayout(0, 8));
        this.controller = controller;
        this.statusBar = statusBar;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getSelectionModel().addListSelectionListener(e -> {
            User selected = selectedUser();
            if (!e.getValueIsAdjusting() && selected != null) {
                roleBox.setSelectedItem(selected.role());
            }
        });
        add(FormHelper.tableWithSearch(table), BorderLayout.CENTER);

        JPanel forms = new JPanel(new BorderLayout(0, 8));
        forms.add(buildAddForm(), BorderLayout.NORTH);
        forms.add(buildSelectedForm(), BorderLayout.SOUTH);
        add(forms, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        User selected = selectedUser();
        users = controller.listUsers();
        tableModel.setRowCount(0);
        for (User user : users) {
            tableModel.addRow(new Object[]{user.username(), user.role().getLabel(),
                    user.active() ? "Active" : "Deactivated"});
        }
        if (selected != null) {
            select(selected.id()); // so several changes to one user don't need a new click each time
        }
    }

    private JPanel buildAddForm() {
        newRoleBox.setSelectedItem(UserRole.STAFF); // the safer default
        FormHelper.placeholder(passwordField, "8+ characters");
        FormHelper.onEnter(this::onAdd, usernameField, passwordField);

        JPanel form = row(new JLabel("Username:"), usernameField, new JLabel("Password:"), passwordField,
                new JLabel("Role:"), newRoleBox,
                FormHelper.button("Add user", "Save a new user who can log in", this::onAdd));
        form.setBorder(BorderFactory.createTitledBorder("Add a user"));
        return form;
    }

    private JPanel buildSelectedForm() {
        FormHelper.placeholder(newPasswordField, "8+ characters");
        FormHelper.onEnter(this::onResetPassword, newPasswordField);

        JPanel form = new JPanel(new GridLayout(0, 1));
        form.setBorder(BorderFactory.createTitledBorder("Selected user"));
        form.add(row(new JLabel("Role:"), roleBox,
                FormHelper.button("Change role", "Give the selected user this role",
                        () -> changeSelected(user -> controller.changeRole(user.id(), chosen(roleBox)))),
                FormHelper.button("Activate", "Let the selected user log in again",
                        () -> changeSelected(user -> controller.setActive(user.id(), true))),
                FormHelper.button("Deactivate", "Stop the selected user from logging in",
                        () -> changeSelected(user -> controller.setActive(user.id(), false)))));
        form.add(row(new JLabel("New password:"), newPasswordField,
                FormHelper.button("Reset password", "Give the selected user this password",
                        this::onResetPassword)));
        return form;
    }

    private static JPanel row(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        for (Component component : components) {
            row.add(component);
        }
        return row;
    }

    private void onAdd() {
        Result result = controller.addUser(usernameField.getText(), passwordField.getPassword(), chosen(newRoleBox));
        passwordField.setText("");
        if (result.success()) {
            usernameField.setText("");
            newRoleBox.setSelectedItem(UserRole.STAFF);
        }
        showAndRefresh(result);
    }

    private void onResetPassword() {
        changeSelected(user -> controller.resetPassword(user.id(), newPasswordField.getPassword()));
        newPasswordField.setText("");
    }

    /** Runs a change on the selected user, or asks for a selection first. */
    private void changeSelected(Function<User, Result> change) {
        User selected = selectedUser();
        showAndRefresh(selected == null ? Result.fail("Select a user first.") : change.apply(selected));
    }

    /** Shows the result and reloads the table if it worked. */
    private void showAndRefresh(Result result) {
        statusBar.showResult(result);
        if (result.success()) {
            refresh();
        }
    }

    private static UserRole chosen(JComboBox<UserRole> box) {
        return (UserRole) box.getSelectedItem();
    }

    private User selectedUser() {
        int row = FormHelper.selectedModelRow(table); // works with sorting and filtering
        return row < 0 ? null : users.get(row);
    }

    private void select(int userId) {
        for (int i = 0; i < users.size(); i++) {
            int viewRow = users.get(i).id() == userId ? table.convertRowIndexToView(i) : -1;
            if (viewRow >= 0) { // -1 when the search box hides the row
                table.setRowSelectionInterval(viewRow, viewRow);
            }
        }
    }
}
