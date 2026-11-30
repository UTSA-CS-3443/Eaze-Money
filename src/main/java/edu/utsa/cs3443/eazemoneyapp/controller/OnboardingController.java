package edu.utsa.cs3443.eazemoneyapp.controller;

import edu.utsa.cs3443.eazemoneyapp.Session;
import edu.utsa.cs3443.eazemoneyapp.model.login.AccountsManager;
import edu.utsa.cs3443.eazemoneyapp.model.wallet.Wallet;
import edu.utsa.cs3443.eazemoneyapp.model.wallet.WalletList;
import edu.utsa.cs3443.eazemoneyapp.util.Navigator;
import edu.utsa.cs3443.eazemoneyapp.util.Page;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.IOException;

/**
 * Controller for the First wallet page ({@code onboarding-view.fxml}), shown once after a
 * new account is created. The user can add wallets with a starting balance, then continue
 * to the Dashboard. Adding a wallet is optional.
 */
public class OnboardingController extends BaseController {
    @FXML private Label welcomeLabel;
    @FXML private Label walletCountLabel;
    @FXML private VBox walletRows;
    @FXML private Label errorLabel;
    @FXML private TextField walletNameField;
    @FXML private TextField balanceField;

    /**
     * The signed-in user's wallets (the same list in the Wallet page uses)
     */
    private WalletList wallets(){
        return getAccount().getWalletList();
    }
    
    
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

    /**
     * Adds a wallet ("Add wallet" button).
     * The name must not be empty and the balance must be a number (commas are allowed, e.g. 2,000).
     * The wallet is saved right away, the list is refreshed and the form is cleared.
     */
    @FXML private void onAddWallet() {
        hideFormError();

        String walletName = walletNameField.getText().trim();
        if (walletName.isEmpty()) {
            showFormError("Please enter a wallet name.");
            return;
        }

        double balance;
        try {
            balance = Double.parseDouble(balanceField.getText().trim().replace(",",""));
        } catch (NumberFormatException e) {
            showFormError("Enter a number, e.g 2,000.");
            return;
        }

        try {
            wallets().addWallet(new Wallet(wallets().nextWalletId(), walletName, balance));
        } catch (IOException e) {
            showFormError("Could not save wallet: " + e.getMessage());
            return;
        }

        refreshList();
        walletNameField.clear();
        balanceField.clear();
        walletNameField.requestFocus();
    }

    /**
     * Finishes onboarding ("Continue to dashboard" button): marks the account as onboarded
     * in accounts.csv and opens the Dashboard. Works even if no wallet was added.
     */
    @FXML private void onContinue() {
        try {
            new AccountsManager().completeOnboarding(Session.getUserID());
            Navigator.showPage(Page.DASHBOARD);
        } catch (IOException e) {
            showError("Could not save. Please try again.");
        }
    }

    /**
     * Reloads the user's wallets and rebuilds the list on screen: one row per wallet
     * (name on the left, balance on the right), or a "No wallets added." label if there are none.
     */
    private void refreshList(){
        wallets().loadWallets(Session.getUserID());
        walletRows.getChildren().clear();
        walletCountLabel.setText("Wallets added (" + wallets().getWallets().size() + ")");

        if (wallets().getWallets().isEmpty()) {
            Label emptyLabel = new Label("No wallets added.");
            emptyLabel.getStyleClass().add("wallet-empty");
            emptyLabel.setMaxWidth(Double.MAX_VALUE);
            walletRows.getChildren().add(emptyLabel);
        }

        for (Wallet w : wallets().getWallets()) {
            Label name = new Label (w.getWalletName());
            name.getStyleClass().add("wallet-name");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label amount = new Label(String.format("$%,.2f", w.getStartingBalance()));
            amount.getStyleClass().add("wallet-amount");

            HBox row = new HBox(name, spacer, amount);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("wallet-row");
            walletRows.getChildren().add(row);
        }
    }

    /**
     * Called every time the First wallet page is shown.
     * Greets the user by display name and shows their current wallets().
     */
    @Override
    public void onShow() {
        welcomeLabel.setText("Welcome, " + getAccount().getDisplayName());
        refreshList();
    }


}
