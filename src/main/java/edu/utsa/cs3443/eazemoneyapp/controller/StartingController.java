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
        Dialogs.showTerms();
    }

    /** Shows the Privacy Policy in a popup. */
    @FXML
    private void onPrivacy() {
        Dialogs.showPrivacy();
    }

    /**
     * Called every time the Landing page is shown. Signs out the current user, if any.
     */
    @Override
    public void onShow() {
        Session.logout();
    }
}
