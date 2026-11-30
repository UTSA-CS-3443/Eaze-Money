package edu.utsa.cs3443.eazemoneyapp.controller;

import edu.utsa.cs3443.eazemoneyapp.Session;
import edu.utsa.cs3443.eazemoneyapp.model.login.Account;
import edu.utsa.cs3443.eazemoneyapp.model.login.AccountsManager;
import edu.utsa.cs3443.eazemoneyapp.util.Dialogs;
import edu.utsa.cs3443.eazemoneyapp.util.Navigator;
import edu.utsa.cs3443.eazemoneyapp.util.Page;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

/**
 * Controller for the Create account page ({@code register-view.fxml}).
 * Creates a new account, signs the user in and opens the First wallet page.
 */
public class RegisterController extends BaseController {
    @FXML private TextField displayNameField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private CheckBox agreeBox;
    @FXML private Label errorLabel;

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

    /** Opens the Sign in page ("Sign in" link). */
    @FXML private void onSignIn() {
        Navigator.showPage(Page.LOGIN);
    }

    /**
     * Creates the account ("Create Account" button).
     * The user must tick the agree box first. On success, the new account is saved in
     * {@link Session} and the First wallet page opens. If an input is invalid, the reason
     * is shown and both password fields are cleared.
     */
    @FXML private void onRegister() {
        hideFormError();

        if(!agreeBox.isSelected()) {
            showFormError("Please agree to the Terms of Service and Privacy Policy");
            return;
        }

        try {
            AccountsManager manager = new AccountsManager();
            Account account = manager.registerAccount(usernameField.getText(),  passwordField.getText(), confirmPasswordField.getText(), displayNameField.getText());
            Session.login(account);

            Navigator.showPage(Page.ONBOARDING);
        } catch (IllegalArgumentException e) {
            showFormError(e.getMessage());
            passwordField.clear();
            confirmPasswordField.clear();
        } catch (IOException e) {
            showError("Could not save your account. Please try again.");
        }
    }

    /** Shows the Terms of Service in a popup. */
    @FXML
    private void onTerms() {
        Dialogs.showInfo("Terms of Service", "Eaze Money is a class project for CS3443. Use it to track your own spending, it gives no financial advice.");
    }

    /** Shows the Privacy Policy in a popup. */
    @FXML
    private void onPrivacy() {
        Dialogs.showInfo("Privacy Policy", "All your data is saved as files on this computer. Nothing is sent to the internet.");
    }

    /**
     * Called every time the Create account page is shown. Clears the form.
     */
    @Override
    public void onShow() {
        displayNameField.clear();
        usernameField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
        agreeBox.setSelected(false);
        hideFormError();
    }
}
