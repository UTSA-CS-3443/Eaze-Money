package edu.utsa.cs3443.eazemoneyapp.controller;

import edu.utsa.cs3443.eazemoneyapp.Session;
import edu.utsa.cs3443.eazemoneyapp.model.login.Account;
import edu.utsa.cs3443.eazemoneyapp.util.Dialogs;

<<<<<<< HEAD
/**
 * Provides shared controller behavior for accessing the active account
 * and displaying standard dialog messages.
 */
public abstract class BaseController {

    /** Called every time this page is shown.
     * Reload data from the Account and refresh tables, labels and charts here.
     */
    public abstract void onShow();

    /**
     * Gets the account associated with the current session.
     *
     * @return the current account, or {@code null} if no account is active
     */
    protected Account getAccount() { return Session.getCurrentAccount(); }

    /**
     * Displays an error dialog with the specified message.
     *
     * @param message the error message to display
     */
    protected void showError(String message) { Dialogs.showError(message); }

    /**
     * Displays a confirmation dialog and waits for the user's response.
     *
     * @param message the confirmation message to display
     * @return {@code true} if the user confirms; {@code false} otherwise
     */
    protected boolean confirm(String message) { return Dialogs.confirm(message); }
=======

public abstract class BaseController {

    /**
     * Called every time this page is shown. Reload data from the Account
     * and refresh tables, labels and charts here.
     */
    public abstract void onShow();

    protected Account getAccount() {
        return Session.getCurrentAccount();
    }

    protected void showError(String message) {
        Dialogs.showError(message);
    }

    protected boolean confirm(String message) {
        return Dialogs.confirm(message);
    }
>>>>>>> 359850ea920cc55894da5105ef17fc446ae9521a
}