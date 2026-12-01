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


    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getWalletId() {
        return walletId;
    }

    public void setWalletId(String walletId) {
        this.walletId = walletId;
    }


}
