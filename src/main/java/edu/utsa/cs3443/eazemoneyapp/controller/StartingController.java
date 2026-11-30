package edu.utsa.cs3443.eazemoneyapp.controller;

import edu.utsa.cs3443.eazemoneyapp.Session;
import edu.utsa.cs3443.eazemoneyapp.util.Navigator;
import edu.utsa.cs3443.eazemoneyapp.util.Page;
import javafx.fxml.FXML;
import edu.utsa.cs3443.eazemoneyapp.util.Dialogs;

/**
 * Controller for the Landing page ({@code starting-view.fxml}), the first page of the app.
 * Lets the user go to Sign in or Create account and read the Terms and Privacy notes.
 */
public class StartingController extends BaseController {


    /** Opens the Sign in page ("Sign in" button). */
    @FXML
    private void onLogin() { Navigator.showPage(Page.LOGIN); }

    /** Opens the Create account page ("Get started" button). */
    @FXML
    private void onRegister() { Navigator.showPage(Page.REGISTER); }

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
     * Called every time the Landing page is shown. Signs out the current user, if any.
     */
    @Override
    public void onShow() {
        Session.logout();
    }
}
