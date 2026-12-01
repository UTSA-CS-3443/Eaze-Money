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

public class DashboardController extends BaseController {
    private static final double CASH_FLOW_TICK_UNIT = 500;
    private static final DateTimeFormatter MONTH_FORMATTER =
            DateTimeFormatter.ofPattern("MMM yy", Locale.US);

    @FXML private Label totalIncomeLabel;
    @FXML private Label totalExpenseLabel;
    @FXML private BarChart<String, Number> incomeExpenseChart;
    @FXML private CategoryAxis monthAxis;
    @FXML private NumberAxis amountAxis;
    @FXML private LineChart<String, Number> balanceTrendChart;
    @FXML private CategoryAxis balanceMonthAxis;
    @FXML private NumberAxis balanceAxis;

    @Override
    public void onShow() {
        Account account = getAccount();
        if (account == null) {
            showError("Please sign in to view your dashboard.");
            return;
        }

        totalIncomeLabel.setText("Unavailable");
        totalExpenseLabel.setText("Unavailable");
        Dashboard dashboard = new Dashboard(account.getUserID());
        try {
            BigDecimal currentBalance = dashboard.getCurrentBalance();
            BigDecimal totalIncome = dashboard.getTotalIncome();
            BigDecimal totalExpense = dashboard.getTotalExpense();
            totalIncomeLabel.setText(formatAmount(totalIncome));
            totalExpenseLabel.setText(formatAmount(totalExpense));

            YearMonth lastMonth = YearMonth.now();
            YearMonth firstMonth = lastMonth.minusMonths(11);
            Map<YearMonth, Dashboard.MonthlyIncomeExpense> monthlyTotals =
                    dashboard.getMonthlyIncomeExpense(firstMonth, lastMonth);
            populateIncomeExpenseChart(monthlyTotals);

            TransactionList transactionList = new TransactionList(account.getUserID());
            transactionList.loadTransactions();
            populateBalanceTrend(currentBalance, transactionList.getTransactions(),
                    firstMonth, lastMonth);
        } catch (IOException e) {
            showError("Could not load dashboard data: " + e.getMessage());
        }

    }

    private void populateIncomeExpenseChart(
            Map<YearMonth, Dashboard.MonthlyIncomeExpense> monthlyTotals) {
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

    private StringConverter<Number> currencyConverter() {
        return currencyConverter(2);
    }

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

    private String formatAmount(BigDecimal amount) {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);
        currencyFormat.setRoundingMode(RoundingMode.HALF_UP);
        return currencyFormat.format(amount);
    }
}
