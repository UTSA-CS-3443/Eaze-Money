package edu.utsa.cs3443.eazemoneyapp.controller;

import edu.utsa.cs3443.eazemoneyapp.model.login.AccountsManager;
import edu.utsa.cs3443.eazemoneyapp.util.Dialogs;
import edu.utsa.cs3443.eazemoneyapp.util.Navigator;
import edu.utsa.cs3443.eazemoneyapp.util.Page;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

/**
 * Controller for the Forgot password page ({@code forgot-password-view.fxml}).
 * Lets a user set a new password by entering their username, then sends them back to Sign in.
 */
public class ForgotPasswordController extends BaseController {

    @FXML private Label errorLabel;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    /**
     * Shows an error message under the form.
     *
     * @param message the text to show
     */
    @FXML private void showFormError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    /** Hides the error message so it takes no space. */
    @FXML private void hideFormError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    /** Goes back to the Login page ("Back" link). */
    @FXML private void onBack() { Navigator.showPage(Page.LOGIN);}


    /**
     * Saves the new password ("Save new password" button).
     * On success, shows a confirmation popup and opens the Sign in page.
     * On failure, shows the reason and clears both password fields.
     */
    @FXML private void onSave() {
        hideFormError();

        try {
            AccountsManager manager = new AccountsManager();
            String error = manager.resetPassword(usernameField.getText(), passwordField.getText(), confirmPasswordField.getText());

            if (error != null) {
                showFormError(error);
                passwordField.clear();
                confirmPasswordField.clear();
                return;
            }
            Dialogs.showInfo("Your password has been updated. Please sign in with your new password.");
            Navigator.showPage(Page.LOGIN);

        } catch (IOException e) {
            showError("Could not save password. Please try again.");
        }
    }

    /**
     * Called every time the Forgot password page is shown. Clears the form.
     */
    @Override
    public void onShow() {
        usernameField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
        hideFormError();
    }
}
