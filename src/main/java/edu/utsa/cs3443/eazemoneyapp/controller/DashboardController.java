package edu.utsa.cs3443.eazemoneyapp.controller;

import edu.utsa.cs3443.eazemoneyapp.model.dashboard.Dashboard;
import edu.utsa.cs3443.eazemoneyapp.model.login.Account;
import edu.utsa.cs3443.eazemoneyapp.model.transactions.Transaction;
import edu.utsa.cs3443.eazemoneyapp.model.transactions.TransactionList;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Controls the dashboard view and populates its account balance,
 * income, expense, and monthly chart data.
 */
public class DashboardController extends BaseController {
    private static final double CASH_FLOW_TICK_UNIT = 500; // set tick unit for the bar chart
    private static final DateTimeFormatter MONTH_FORMATTER =
            DateTimeFormatter.ofPattern("MMM yy", Locale.US); // month formatting in charts

    // Top row summary labels
    @FXML private Label totalIncomeLabel;
    @FXML private Label totalExpenseLabel;

    // Middle row bar chart
    @FXML private BarChart<String, Number> incomeExpenseChart;
    @FXML private CategoryAxis monthAxis;
    @FXML private NumberAxis amountAxis;

    // Bottom row line chart
    @FXML private LineChart<String, Number> balanceTrendChart;
    @FXML private CategoryAxis balanceMonthAxis;
    @FXML private NumberAxis balanceAxis;

    /**
     * Loads the signed-in account's dashboard data and updates the dashboard labels and charts.
     * Displays an error if no account is signed in or if the data cannot be loaded.
     */
    @Override
    public void onShow() {
        // Check account sign in
        Account account = getAccount();
        if (account == null) {
            showError("Please sign in to view your dashboard.");
            return;
        }

        // Set default top row summary label texts
        totalIncomeLabel.setText("Unavailable");
        totalExpenseLabel.setText("Unavailable");

        // Construct the dashboard
        Dashboard dashboard = new Dashboard(account.getUserID());
        try {
            // Set top row labels
            BigDecimal totalIncome = dashboard.getTotalIncome();
            BigDecimal totalExpense = dashboard.getTotalExpense();
            totalIncomeLabel.setText(formatAmount(totalIncome));
            totalExpenseLabel.setText(formatAmount(totalExpense));

            // Create middle row bar chart
            YearMonth lastMonth = YearMonth.now();
            YearMonth firstMonth = lastMonth.minusMonths(11);
            Map<YearMonth, Dashboard.MonthlyIncomeExpense> monthlyTotals =
                    dashboard.getMonthlyIncomeExpense(firstMonth, lastMonth);
            populateIncomeExpenseChart(monthlyTotals);

            // Create bottom row line chart
            BigDecimal currentBalance = dashboard.getCurrentBalance();
            TransactionList transactionList = new TransactionList(account.getUserID());
            transactionList.loadTransactions();
            populateBalanceTrend(currentBalance, transactionList.getTransactions(), firstMonth, lastMonth);
        } catch (IOException e) {
            showError("Could not load dashboard data: " + e.getMessage());
        }

    }

    /**
     * Populates the income and expense bar chart for the supplied monthly totals.
     *
     * @param monthlyTotals the income and expense totals grouped by month
     */
    private void populateIncomeExpenseChart(Map<YearMonth, Dashboard.MonthlyIncomeExpense> monthlyTotals) {
        XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
        incomeSeries.setName("Income");

        XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
        expenseSeries.setName("Expense");

        double highestMonthlyTotal = 0;
        for (Map.Entry<YearMonth, Dashboard.MonthlyIncomeExpense> entry : monthlyTotals.entrySet()) {
            String monthLabel = entry.getKey().format(MONTH_FORMATTER);
            BigDecimal income = entry.getValue().income();
            BigDecimal expense = entry.getValue().expense().abs();

            incomeSeries.getData().add(new XYChart.Data<>(monthLabel, income.doubleValue()));
            expenseSeries.getData().add(new XYChart.Data<>(monthLabel, expense.doubleValue()));
            highestMonthlyTotal = Math.max(
                    highestMonthlyTotal, income.add(expense).doubleValue());
        }

        monthAxis.setCategories(FXCollections.observableArrayList(
                monthlyTotals.keySet().stream()
                        .map(month -> month.format(MONTH_FORMATTER)).toList()));

        double paddedMaximum = highestMonthlyTotal * 1.1;
        double upperBound = Math.max(CASH_FLOW_TICK_UNIT,
                Math.ceil(paddedMaximum / CASH_FLOW_TICK_UNIT) * CASH_FLOW_TICK_UNIT);
        amountAxis.setAutoRanging(false);
        amountAxis.setLowerBound(0);
        amountAxis.setUpperBound(upperBound);
        amountAxis.setTickUnit(CASH_FLOW_TICK_UNIT);
        amountAxis.setTickLabelFormatter(currencyConverter(0));

        incomeExpenseChart.setBarGap(4);
        incomeExpenseChart.setCategoryGap(16);
        incomeExpenseChart.getData().setAll(List.of(incomeSeries, expenseSeries));
    }

    /**
     * Populates the monthly balance trend chart using the current balance and transactions.
     *
     * @param currentBalance the account's current balance
     * @param transactions the account transactions used to calculate monthly balances
     * @param firstMonth the first month to include in the trend
     * @param lastMonth the last month to include in the trend
     */
    private void populateBalanceTrend(BigDecimal currentBalance, List<Transaction> transactions,
                                      YearMonth firstMonth, YearMonth lastMonth) {
        BigDecimal startingBalance = currentBalance;
        for (Transaction transaction : transactions) {
            startingBalance = startingBalance.subtract(transaction.getAmount());
        }

        for (Transaction transaction : transactions) {
            if (YearMonth.from(transaction.getDate()).isBefore(firstMonth)) {
                startingBalance = startingBalance.add(transaction.getAmount());
            }
        }

        XYChart.Series<String, Number> balanceSeries = new XYChart.Series<>();
        balanceSeries.setName("Balance");
        BigDecimal runningBalance = startingBalance;
        List<String> monthLabels = new ArrayList<>();

        for (YearMonth month = firstMonth; !month.isAfter(lastMonth); month = month.plusMonths(1)) {
            for (Transaction transaction : transactions) {
                if (YearMonth.from(transaction.getDate()).equals(month)) {
                    runningBalance = runningBalance.add(transaction.getAmount());
                }
            }
            String monthLabel = month.format(MONTH_FORMATTER);
            monthLabels.add(monthLabel);
            balanceSeries.getData().add(new XYChart.Data<>(monthLabel, runningBalance.doubleValue()));
        }

        balanceMonthAxis.setCategories(FXCollections.observableArrayList(monthLabels));
        balanceAxis.setAutoRanging(true);
        balanceAxis.setTickLabelFormatter(currencyConverter());
        balanceTrendChart.getData().setAll(List.of(balanceSeries));
    }

    /**
     * Creates a currency number converter that displays two fraction digits.
     *
     * @return a converter for formatting currency values
     */
    private StringConverter<Number> currencyConverter() {
        return currencyConverter(2);
    }

    /**
     * Creates a currency number converter with the specified number of fraction digits.
     *
     * @param fractionDigits the number of digits to display after the decimal point
     * @return a converter for formatting currency values
     */
    private StringConverter<Number> currencyConverter(int fractionDigits) {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        currencyFormat.setMinimumFractionDigits(fractionDigits);
        currencyFormat.setMaximumFractionDigits(fractionDigits);
        return new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return currencyFormat.format(value);
            }

            @Override
            public Number fromString(String value) {
                return currencyFormat.parse(value, new java.text.ParsePosition(0)).doubleValue();
            }
        };
    }

    /**
     * Formats a monetary amount as US currency with two decimal places.
     *
     * @param amount the amount to format
     * @return the amount formatted as US currency
     */
    private String formatAmount(BigDecimal amount) {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);
        currencyFormat.setRoundingMode(RoundingMode.HALF_UP);
        return currencyFormat.format(amount);
    }
}
