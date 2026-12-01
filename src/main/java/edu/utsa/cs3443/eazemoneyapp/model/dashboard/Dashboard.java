package edu.utsa.cs3443.eazemoneyapp.model.dashboard;

import edu.utsa.cs3443.eazemoneyapp.model.transactions.Transaction;
import edu.utsa.cs3443.eazemoneyapp.model.transactions.TransactionList;
import edu.utsa.cs3443.eazemoneyapp.model.wallet.Wallet;
import edu.utsa.cs3443.eazemoneyapp.model.wallet.WalletList;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Provides account-level balance and transaction summary data for the dashboard.
 */
public class Dashboard {
    private final String userId;
    private final TransactionList transactionList;
    private final WalletList walletList;

    /**
     * Creates a dashboard model for the specified user.
     *
     * @param userId the ID of the user whose dashboard data will be loaded
     * @throws IllegalArgumentException if {@code userId} is {@code null} or blank
     */
    public Dashboard(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("userId must not be blank.");
        }
        this.userId = userId;
        this.transactionList = new TransactionList(userId);
        this.walletList = new WalletList();
    }

    /**
     * Gets the user ID associated with this dashboard.
     *
     * @return the user ID
     */
    public String getUserId() {
        return userId;
    }

    /**
     * Calculates the user's current balance by adding wallet starting balances
     * and all loaded transaction amounts.
     *
     * @return the user's current balance
     * @throws IOException if wallet or transaction data cannot be loaded
     */
    public BigDecimal getCurrentBalance() throws IOException {
        BigDecimal balance = BigDecimal.ZERO;
        walletList.loadWallets(userId);
        for (Wallet wallet : walletList.getWallets()) {
            balance = balance.add(BigDecimal.valueOf(wallet.getStartingBalance()));
        }
        transactionList.loadTransactions();
        for (Transaction transaction : transactionList.getTransactions()) {
            balance = balance.add(transaction.getAmount());
        }
        return balance;
    }

    /**
     * Calculates the user's total income.
     *
     * @return the sum of all transactions with a positive amount
     * @throws IOException if transaction data cannot be loaded
     */
    public BigDecimal getTotalIncome() throws IOException {
        BigDecimal income = BigDecimal.ZERO;
        transactionList.loadTransactions();
        for (Transaction transaction : transactionList.getTransactions()) {
            if (transaction.getAmount().signum() > 0) {
                income = income.add(transaction.getAmount());
            }
        }
        return income;
    }

    /**
     * Calculates the user's total expenses as a positive amount.
     *
     * @return the absolute sum of all transactions with a negative amount
     * @throws IOException if transaction data cannot be loaded
     */
    public BigDecimal getTotalExpense() throws IOException {
        BigDecimal expense = BigDecimal.ZERO;
        transactionList.loadTransactions();
        for (Transaction transaction : transactionList.getTransactions()) {
            if (transaction.getAmount().signum() < 0) {
                expense = expense.add(transaction.getAmount().abs());
            }
        }
        return expense;
    }

    /**
     * Calculates income and expense totals for each month in an inclusive range.
     * Monthly expense values retain the negative transaction amount convention.
     *
     * @param firstMonth the first month to include
     * @param lastMonth the last month to include
     * @return an ordered map of months to their income and expense totals
     * @throws IOException if transaction data cannot be loaded
     * @throws IllegalArgumentException if a month is {@code null} or the range is invalid
     */
    public Map<YearMonth, MonthlyIncomeExpense> getMonthlyIncomeExpense(
            YearMonth firstMonth, YearMonth lastMonth) throws IOException {
        if (firstMonth == null || lastMonth == null || firstMonth.isAfter(lastMonth)) {
            throw new IllegalArgumentException("A valid inclusive month range is required.");
        }

        transactionList.loadTransactions();

        Map<YearMonth, MonthlyIncomeExpense> monthlyTotals = new LinkedHashMap<>();
        for (YearMonth month = firstMonth; !month.isAfter(lastMonth); month = month.plusMonths(1)) {
            BigDecimal income = BigDecimal.ZERO;
            BigDecimal expense = BigDecimal.ZERO;

            for (Transaction transaction : transactionList.findByDateRange(
                    month.atDay(1), month.atEndOfMonth())) {
                if (transaction.getAmount().signum() > 0) {
                    income = income.add(transaction.getAmount());
                } else if (transaction.getAmount().signum() < 0) {
                    expense = expense.add(transaction.getAmount());
                }
            }
            monthlyTotals.put(month, new MonthlyIncomeExpense(income, expense));
        }

        return monthlyTotals;
    }

    /**
     * Holds income and expense totals for one month.
     *
     * @param income the month's positive transaction total
     * @param expense the month's negative transaction total
     */
    public record MonthlyIncomeExpense(BigDecimal income, BigDecimal expense) {
    }

}
