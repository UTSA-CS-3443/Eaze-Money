package edu.utsa.cs3443.eazemoneyapp.model.login;

import edu.utsa.cs3443.eazemoneyapp.util.InputValidator;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Scanner;

/**
 * Loads, searches and saves all accounts in {@code data/accounts.csv}.
 * <p>
 * Used by the Sign in, Create account, Forgot password and First wallet screens.
 * The whole file is read when the manager is created and written again after every change.
 * Usernames are compared without caring about upper/lower case.
 */
public class AccountsManager {

    /** Currency given to every new account. */
    private static final String DEFAULT_CURRENCY = "USD";
    /** First row of accounts.csv (column names). */
    private static final String HEADER = "userId,username,passwordHash,salt,displayName,currency,createdDate,onboardingComplete";
    /** Separator between columns in accounts.csv. */
    private static final String DELIMITER = ",";

    private ArrayList<Account> accounts;
    private final String accountsFileName = "data/accounts.csv";

    /**
     * Creates the manager and loads every account from accounts.csv.
     *
     * @throws IOException if accounts.csv cannot be read
     */
    public AccountsManager() throws IOException {
        this.accounts = new ArrayList<>();
        loadAccounts();
    }

    /**
     * Gets all loaded accounts.
     *
     * @return the list of accounts
     */
    public ArrayList<Account> getAccounts() {
        return accounts;
    }


    /**
     * Gets the path of the accounts file.
     *
     * @return {@code "data/accounts.csv"}
     */
    public String getAccountsFileName() {
        return accountsFileName;
    }

    /**
     * Reads accounts.csv (skipping the header row) and adds every valid row to the list.
     * Rows that do not have exactly 8 columns are ignored.
     *
     * @throws IOException if accounts.csv cannot be read
     */
    private void loadAccounts () throws IOException {
        try (Scanner scanner = new Scanner(new File(accountsFileName))) {
            String line;
            Account account;

            if (scanner.hasNextLine()) {
                scanner.nextLine(); // skip header row
            }
            while (scanner.hasNextLine()) {
                line = scanner.nextLine();
                account = convertCsvToAccount(line, DELIMITER);
                if(account != null) {
                    accounts.add(account);
                }
            }
        }
    }

    /**
     * Writes the header row and every account back to accounts.csv, replacing the old file.
     *
     * @throws IOException if accounts.csv cannot be written
     */
    private void saveAccounts() throws IOException {
        try(BufferedWriter bw = new BufferedWriter(new FileWriter(accountsFileName))){
            bw.write(HEADER);
            bw.newLine();
            for (Account account : accounts) {
                bw.write(convertAccountToCsv(account, DELIMITER));
                bw.newLine();
            }
        }
    }

    /**
     * Turns an account into one CSV row (8 columns, same order as {@link #HEADER}).
     *
     * @param account   the account to convert
     * @param delimiter the column separator
     * @return the CSV row, without a line break
     */
    private String convertAccountToCsv(Account account,  String delimiter) {
        return account.getUserID() + DELIMITER + account.getUsername()  + DELIMITER + account.getPasswordHash() + DELIMITER + account.getSalt() + DELIMITER + account.getDisplayName() + DELIMITER + account.getCurrency() + DELIMITER + account.getCreatedDate() + DELIMITER + account.isOnboardingComplete();
    }

    /**
     * Turns one CSV row into an account.
     *
     * @param line      one row of accounts.csv
     * @param delimiter the column separator
     * @return the account, or null if the row does not have exactly 8 columns
     */
    private Account convertCsvToAccount(String line, String delimiter) {
        String[] fields = line.trim().split(DELIMITER);
        if (fields.length != 8) {
            return null;
        }
        return new Account(fields[0], fields[1], fields[2], fields[3], fields[4], fields[5], LocalDate.parse(fields[6]), Boolean.parseBoolean(fields[7]));
    }

    /*
     * ACTION METHODS
     */


    /**
     * Finds the account with the given username (upper/lower case does not matter).
     *
     * @param username the username to look for
     * @return the matching account, or null if no account has this username
     */
    public Account findByUsername(String username){
        for (Account a : accounts) {
            if (a.getUsername().equalsIgnoreCase(username)) {
                return a;
            }
        }
        return null;
    }

    /**
     * Checks whether a username is already taken (upper/lower case does not matter).
     *
     * @param username the username to check
     * @return true if an account already uses this username
     */
    public boolean isAccountExist(String username){
        for (Account a : accounts) {
            if (a.getUsername().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks a username and password for the Sign in screen.
     *
     * @param username the username the user typed
     * @param password the password the user typed
     * @return the signed-in account, or null if the username does not exist or the password is wrong
     */
    public Account authenticate(String username, String password){
        Account account = findByUsername(username);

        if(account == null || password == null)
            return null;

        if(PasswordHasher.verifyPassword(password, account.getSalt(), account.getPasswordHash()))
            return account;

        return null;
    }

    /**
     * Creates a new account, saves it to accounts.csv and creates the user's data folder.
     * The new account starts with {@code onboardingComplete = false}.
     *
     * @param username          the username to sign in with
     * @param password          the new password
     * @param confirmedPassword the password typed again
     * @param displayName       the one-word name shown in the app
     * @return the new account
     * @throws IllegalArgumentException if an input breaks a rule in {@link InputValidator}
     *                                  or the username is already taken
     * @throws IOException              if accounts.csv or the data folder cannot be written
     */
    public Account registerAccount(String username, String password, String confirmedPassword, String displayName) throws IOException, IllegalArgumentException {
        InputValidator.checkUsername(username);
        InputValidator.checkPassword(password, confirmedPassword);
        InputValidator.checkDisplayName(displayName);

        String uname = username.trim();
        String disName = displayName.trim();

        if(isAccountExist(uname))
            throw new IllegalArgumentException("This username is already taken.");

        String userId = generateNewUserId();

        String salt = PasswordHasher.generateSalt();
        String passwordHash = PasswordHasher.hashPassword(password, salt);

        Account account = new Account(userId, uname, passwordHash, salt, disName, DEFAULT_CURRENCY, LocalDate.now(), false);
        accounts.add(account);
        saveAccounts();

        createUserDataFolder(userId);

        return account;
    }

    /**
     * Creates the next free user id: the highest existing number plus one
     * (starts at {@code "u1001"} when there are no accounts).
     *
     * @return a new user id that no account uses yet
     */
    private String generateNewUserId() {
        int max = 1000;
        for (Account a : accounts) {
            int number = Integer.parseInt(a.getUserID().substring(1)); // "u1002" -> 1002
            max = Math.max(max, number);
        }
        return "u" + (max + 1);
    }

    /**
     * Creates {@code data/<userId>/} with empty wallets, transactions and budgets CSV files (header row only).
     *
     * @param userId the id of the new user
     * @throws IOException if the folder or files cannot be created
     */
    private void createUserDataFolder(String userId) throws IOException {
        Path folder = Path.of("data", userId);
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("wallets.csv"),
                "walletId,walletName,startingBalance" + System.lineSeparator());
        Files.writeString(folder.resolve("transactions.csv"),
                "transactionId,date,note,category,walletId,amount" + System.lineSeparator());
        Files.writeString(folder.resolve("budgets.csv"),
                "budgetId,budgetName,budgetAmount,category,budgetPeriod" + System.lineSeparator());
    }

    /**
     * Sets a new password for an existing account and saves it to accounts.csv.
     * A new salt is created, and the new password must be different from the current one.
     *
     * @param username          the username of the account to reset
     * @param newPassword       the new password
     * @param confirmedPassword the new password typed again
     * @return null if the password was changed, otherwise an error message to show the user
     */
    public String resetPassword(String username, String newPassword, String confirmedPassword){
        try {
            InputValidator.checkUsername(username);
            Account account =  findByUsername(username.trim());
            if(account == null){
                return "No account found with this username.";
            }

            InputValidator.checkPassword(newPassword, confirmedPassword);
            if(PasswordHasher.verifyPassword(newPassword, account.getSalt(), account.getPasswordHash())){
                return "New password must be different from the current password.";
            }
            String salt = PasswordHasher.generateSalt();
            account.setSalt(salt);

            account.setPasswordHash(PasswordHasher.hashPassword(newPassword, salt));
            saveAccounts();
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        } catch (IOException e) {
            return "Could not save the new password. Please try again.";
        }
    }

    /**
     * Marks an account as having finished onboarding and saves accounts.csv.
     * Does nothing if no account has this id.
     *
     * @param userId the id of the signed-in account
     * @throws IOException if accounts.csv cannot be written
     */
    public void completeOnboarding(String userId) throws IOException {
        for (Account a : accounts) {
            if(a.getUserID().equals(userId)){
                a.setOnboardingComplete(true);
                saveAccounts();
                return;
            }
        }
    }
}
