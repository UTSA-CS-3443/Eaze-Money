package edu.utsa.cs3443.eazemoneyapp.model.login;

import edu.utsa.cs3443.eazemoneyapp.model.wallet.WalletList;
import java.time.LocalDate;

/**
 * One user account of Eaze Money, matching one row of {@code data/accounts.csv}.
 * <p>
 * The real password is never stored: only its salted hash ({@link PasswordHasher}).
 * When an account is created, its wallets are loaded from {@code data/<userID>/wallets.csv}.
 */
public class Account {
    private String userID;
    private String username;
    private String passwordHash;
    private String salt;
    private String displayName;
    private String currency;
    private LocalDate createdDate;
    private boolean onboardingComplete;
    private final WalletList walletList;

    /**
     * Creates an account and loads its wallets.
     *
     * @param userID             unique id of the account, e.g. {@code "u1001"}
     * @param username           name used to sign in (letters and numbers only)
     * @param passwordHash       salted SHA-256 hash of the password
     * @param salt               random salt used to hash the password
     * @param displayName        one-word name shown in the app, e.g. "John"
     * @param currency           currency code, always {@code "USD"} for now
     * @param createdDate        date the account was created
     * @param onboardingComplete true if the user already finished the First wallet screen
     */
    public Account(String userID, String username, String passwordHash, String salt, String displayName, String currency, LocalDate createdDate, boolean onboardingComplete) {
        this.userID = userID;
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.displayName = displayName;
        this.currency = currency;
        this.createdDate = createdDate;
        this.onboardingComplete = onboardingComplete;
        this.walletList = new WalletList();
        this.walletList.loadWallets(userID);
    }

    /**
     * Gets the unique id of this account.
     *
     * @return the user id, e.g. {@code "u1001"}
     */
    public String getUserID() {
        return userID;
    }

    /**
     * Gets the name used to sign in.
     *
     * @return the username
     */
    public String getUsername() {
        return username;
    }


    /**
     * Gets the stored password hash.
     *
     * @return the salted SHA-256 hash as a hex string
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Replaces the stored password hash (used when the password is reset).
     *
     * @param passwordHash the new salted SHA-256 hash
     */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Gets the salt used to hash this account's password.
     *
     * @return the salt as a hex string
     */
    public String getSalt() {
        return salt;
    }

    /**
     * Replaces the salt (a new salt is created every time the password is reset).
     *
     * @param salt the new salt as a hex string
     */
    public void setSalt(String salt) {
        this.salt = salt;
    }

    /**
     * Gets the name shown in the app, e.g. "Welcome, John".
     *
     * @return the display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Changes the name shown in the app.
     *
     * @param displayName the new display name
     */
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Gets the currency used for all money amounts of this account.
     *
     * @return the currency code, e.g. {@code "USD"}
     */
    public String getCurrency() {
        return currency;
    }

    /**
     * Gets the date this account was created.
     *
     * @return the creation date
     */
    public LocalDate getCreatedDate() {
        return createdDate;
    }


    /**
     * Checks whether the user already finished onboarding (the First wallet screen).
     *
     * @return true if onboarding is finished, false if the First wallet screen should be shown
     */
    public boolean isOnboardingComplete() {
        return onboardingComplete;
    }

    /**
     * Marks onboarding as finished or not finished.
     *
     * @param onBoardingComplete true once the user leaves the First wallet screen
     */
    public void setOnboardingComplete(boolean onBoardingComplete) {
        this.onboardingComplete = onBoardingComplete;
    }

    /**
     * Gets the wallets that belong to this account.
     *
     * @return the wallet list loaded from {@code data/<userID>/wallets.csv}
     */
    public WalletList getWalletList() {
        return walletList;
    }

}
