package edu.utsa.cs3443.eazemoneyapp.model.wallet;

import edu.utsa.cs3443.eazemoneyapp.model.transactions.TransactionList;

/** One row of wallets.csv: walletId, walletName, startingBalance. */
public class Wallet {

    private final String walletId;
    private String walletName;
    private double startingBalance;
    private TransactionList transactionList;

    /** Used when loading an existing wallet from the CSV. */
    public Wallet(String walletId, String walletName, double startingBalance) {
        this.walletId = walletId;
        setWalletName(walletName);
        this.startingBalance = startingBalance;
    }

    // -----------Getters-----------
    /**
     * Gets the unique ID of this wallet.
     *
     * @return the wallet ID
     */
    public String getWalletId() {
        return this.walletId;
    }

    /**
     * Gets the display name of this wallet.
     *
     * @return the wallet name
     */
    public String getWalletName() {
        return this.walletName;
    }

    /**
     * Gets the balance assigned when this wallet was created.
     *
     * @return the starting balance
     */
    public double getStartingBalance() {
        return this.startingBalance;
    }

    /**
     * Gets the transaction list associated with this wallet.
     *
     * @return the associated transaction list, or {@code null} if none is set
     */
    public TransactionList getTransactionList() {
        return this.transactionList;
    }

    // -----------Setters-----------
    /**
     * Sets the wallet name, replacing commas and trimming surrounding whitespace.
     *
     * @param walletName the new wallet name
     */
    public void setWalletName(String walletName) {
        this.walletName = walletName.replace(",", " ").trim();
    }

    /**
     * Sets the wallet's starting balance.
     *
     * @param startingBalance the new starting balance
     */
    public void setStartingBalance(double startingBalance) {
        this.startingBalance = startingBalance;
    }

    /**
     * Sets the transaction list associated with this wallet.
     *
     * @param transactionList the transaction list to associate
     */
    public void setTransactionList(TransactionList transactionList) {
        this.transactionList = transactionList;
    }
}