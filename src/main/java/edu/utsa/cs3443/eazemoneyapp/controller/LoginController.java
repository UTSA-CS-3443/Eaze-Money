package edu.utsa.cs3443.eazemoneyapp.controller;

import edu.utsa.cs3443.eazemoneyapp.Session;
import edu.utsa.cs3443.eazemoneyapp.model.login.Account;
import edu.utsa.cs3443.eazemoneyapp.model.login.AccountsManager;
import edu.utsa.cs3443.eazemoneyapp.util.Navigator;
import edu.utsa.cs3443.eazemoneyapp.util.Page;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

/**
 * Controller for the Sign in page ({@code login-view.fxml}).
 * Checks the username and password, then opens First wallet (new users) or the Dashboard.
 */
public class LoginController extends BaseController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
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

    /** Goes back to the Landing page ("Back" link). */
    @FXML private void onBack() { Navigator.showPage(Page.STARTING);}

    /**
     * Signs the user in ("Sign in" button).
     * On success, saves the account in {@link Session} and opens the Dashboard, or First wallet
     * if onboarding is not finished. On failure, shows an error and clears the password.
     */
    @FXML private void onSignIn() {
        hideFormError();

        String username = usernameField.getText();
        String password = passwordField.getText();

        try {
            AccountsManager manager = new AccountsManager();
            Account account = manager.authenticate(username, password);

            if (account == null) {
                showFormError("Incorrect username or password");
                passwordField.clear();
                return;
            }

                Session.login(account);
                if (account.isOnboardingComplete()) {
                    Navigator.showPage(Page.DASHBOARD);
                } else {
                    Navigator.showPage(Page.ONBOARDING);
                }

        } catch (IOException e) {
            showError("Could not read information about username or password. Please try again.");
        }
    }

    /** Opens the Forgot password page ("Forgot password?" link). */
    @FXML private void onForgotPassword() { Navigator.showPage(Page.FORGOT_PASSWORD);}

    /** Opens the Create account page ("Create account" link). */
    @FXML private void onCreateAccount() { Navigator.showPage(Page.REGISTER);}

    /**
     * Called every time the Sign in page is shown.
     * Signs out the current user and clears the form.
     */
    @Override
    public void onShow() {
        Session.logout();
        usernameField.clear();
        passwordField.clear();
        hideFormError();

    }
}
