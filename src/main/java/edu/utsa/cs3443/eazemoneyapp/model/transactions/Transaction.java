package edu.utsa.cs3443.eazemoneyapp.model.transactions;

import java.time.LocalDate;
import java.math.BigDecimal;

/**
 * Represents an individual financial transaction containing
 * a transaction ID, date, note, category, wallet ID, and amount.
 */
public class Transaction {

    private String transactionId;
    private LocalDate date;
    private String note;
    private String category;
    private String walletId;
    private BigDecimal amount;

    /**
     * Creates a new transaction with the specified information.
     *
     * @param transactionId the unique ID of the transaction
     * @param date the date of the transaction
     * @param note the description of the transaction
     * @param category the category of the transaction
     * @param walletId the ID of the associated wallet
     * @param amount the monetary amount of the transaction
     */
    public Transaction(String transactionId, LocalDate date, String note, String category, String walletId, BigDecimal amount){

        this.transactionId=transactionId;
        this.date=date;
        this.note=note;
        this.category=category;
        this.walletId=walletId;
        this.amount=amount;
    }

    /**
     * Gets the monetary amount of this transaction.
     *
     * @return the transaction amount
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * Sets the monetary amount of this transaction.
     *
     * @param amount the new transaction amount
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    /**
     * Gets the unique transaction ID.
     *
     * @return the transaction ID
     */
    public String getTransactionId() {
        return transactionId;
    }

    /**
     * Sets the unique transaction ID.
     *
     * @param transactionId the new transaction ID
     */
    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    /**
     * Gets the date of this transaction.
     *
     * @return the transaction date
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Sets the date of this transaction.
     *
     * @param date the new transaction date
     */
    public void setDate(LocalDate date) {
        this.date = date;
    }

    /**
     * Gets the description associated with this transaction.
     *
     * @return the transaction note
     */
    public String getNote() {
        return note;
    }

    /**
     * Sets the description associated with this transaction.
     *
     * @param note the new transaction note
     */
    public void setNote(String note) {
        this.note = note;
    }

    /**
     * Gets the category assigned to this transaction.
     *
     * @return the transaction category
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the category assigned to this transaction.
     *
     * @param category the new transaction category
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * Gets the ID of the wallet associated with this transaction.
     *
     * @return the wallet ID
     */
    public String getWalletId() {
        return walletId;
    }

    /**
     * Sets the ID of the wallet associated with this transaction.
     *
     * @param walletId the new wallet ID
     */
    public void setWalletId(String walletId) {
        this.walletId = walletId;
    }


}
