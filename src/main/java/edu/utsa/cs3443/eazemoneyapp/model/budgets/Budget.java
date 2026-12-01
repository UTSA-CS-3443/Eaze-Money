package edu.utsa.cs3443.eazemoneyapp.model.budgets;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/**
 * A spending limit for exactly one transaction category over a repeating period
 * (weekly, monthly or yearly), for example "Groceries Budget: $350.00 per month".
 * <p>
 * Categories and periods are always stored in upper case, so "food", "Food" and "FOOD"
 * are the same category. Budgets are loaded and saved by {@link BudgetList}.
 */
public class Budget {

    /** Periods a budget can cover. Stored in budgets.csv as these exact strings. */
    public static final String[] VALID_PERIODS = {"WEEKLY", "MONTHLY", "YEARLY"};

    /** Unique id within the user's budgets, e.g. "b1001". */
    private String budgetId;
    /** Name shown to the user, e.g. "Groceries Budget". */
    private String budgetName;
    /** Spending limit for one period. */
    private BigDecimal budgetAmount;
    /** "WEEKLY", "MONTHLY" or "YEARLY". */
    private String budgetPeriod;
    /** Transaction category this budget covers, in upper case. */
    private String category;

    /**
     * Creates a budget. The period and category are converted to upper case.
     *
     * @param budgetId     unique id such as "b1001", or null/blank to let {@link BudgetList} assign one
     * @param budgetName   name shown to the user, e.g. "Groceries Budget"
     * @param budgetAmount spending limit for one period
     * @param budgetPeriod "WEEKLY", "MONTHLY" or "YEARLY" (any letter case)
     * @param category     transaction category this budget covers, e.g. "GROCERIES"
     */
    public Budget(String budgetId, String budgetName, BigDecimal budgetAmount,
                  String budgetPeriod, String category) {
        this.budgetId = budgetId;
        this.budgetName = budgetName;
        this.budgetAmount = budgetAmount;
        this.budgetPeriod = normalize(budgetPeriod);
        this.category = normalize(category);
    }

    /**
     * Trims a category or period and converts it to upper case, so that "food", "Food"
     * and "FOOD" are treated as the same category everywhere.
     *
     * @param value the text to normalize, may be null
     * @return the trimmed upper-case text, or null if {@code value} was null
     */
    public static String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Checks whether a period is one of {@link #VALID_PERIODS} (any letter case).
     *
     * @param period the period to check, may be null
     * @return true if it is WEEKLY, MONTHLY or YEARLY
     */
    public static boolean isValidPeriod(String period) {
        String p = normalize(period);
        for (String valid : VALID_PERIODS) {
            if (valid.equals(p)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks the text a user typed for a budget name.
     *
     * @param name the name as typed, may be null
     * @return the trimmed name
     * @throws IllegalArgumentException if the name is empty or longer than 50 characters
     *         (the message can be shown to the user)
     */
    public static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Budget name is required.");
        }
        String trimmed = name.trim();
        if (trimmed.length() > 50) {
            throw new IllegalArgumentException("Budget name must be 50 characters or fewer.");
        }
        return trimmed;
    }

    /**
     * Checks the text a user typed for a category.
     *
     * @param category the category as typed, may be null
     * @return the category in upper case (see {@link #normalize(String)})
     * @throws IllegalArgumentException if it is empty or contains commas or quotes
     *         (the message can be shown to the user)
     */
    public static String validateCategory(String category) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Category is required.");
        }
        if (category.contains(",") || category.contains("\"")) {
            throw new IllegalArgumentException("Category cannot contain commas or quotes.");
        }
        return normalize(category);
    }

    /**
     * Turns the amount a user typed (e.g. "250", "$1,200.5") into an amount with
     * two decimal places.
     *
     * @param amountText the amount as typed, may include "$" and thousands separators
     * @return the amount rounded to 2 decimals
     * @throws IllegalArgumentException if it is empty, not a number, or not greater than 0
     */
    public static BigDecimal parseAmount(String amountText) {
        if (amountText == null || amountText.isBlank()) {
            throw new IllegalArgumentException("Amount is required.");
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText.trim().replace("$", "").replace(",", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Amount must be a number, e.g. 250.00");
        }
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than 0.");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Checks a period chosen by the user.
     *
     * @param period the chosen period, may be null
     * @return the period in upper case
     * @throws IllegalArgumentException if it is not WEEKLY, MONTHLY or YEARLY
     */
    public static String validatePeriod(String period) {
        if (!isValidPeriod(period)) {
            throw new IllegalArgumentException("Please choose a period (Weekly, Monthly or Yearly).");
        }
        return normalize(period);
    }

    /**
     * Returns the first day of the budget period that contains the given date:
     * Monday of that week, the 1st of that month, or January 1st of that year.
     *
     * @param date any date inside the period
     * @return the first day of that period
     */
    public LocalDate getPeriodStart(LocalDate date) {
        switch (budgetPeriod) {
            case "WEEKLY":
                return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "YEARLY":
                return date.withDayOfYear(1);
            default: // MONTHLY
                return date.withDayOfMonth(1);
        }
    }

    /**
     * Returns the last day of the budget period that contains the given date:
     * Sunday of that week, the last day of that month, or December 31st of that year.
     *
     * @param date any date inside the period
     * @return the last day of that period
     */
    public LocalDate getPeriodEnd(LocalDate date) {
        switch (budgetPeriod) {
            case "WEEKLY":
                return date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
            case "YEARLY":
                return date.with(TemporalAdjusters.lastDayOfYear());
            default: // MONTHLY
                return date.with(TemporalAdjusters.lastDayOfMonth());
        }
    }

    /**
     * Returns how many days are left in the current period, counting {@code date} itself.
     * For a monthly budget on November 19th this is 12 (the 19th to the 30th);
     * on the last day of the period it is 1.
     *
     * @param date the day to count from, normally today
     * @return the number of days left, at least 1
     */
    public long getDaysLeft(LocalDate date) {
        return ChronoUnit.DAYS.between(date, getPeriodEnd(date)) + 1;
    }

    /**
     * Returns the total number of days in the period that contains {@code date}
     * (7 for a week, 28 to 31 for a month, 365 or 366 for a year).
     *
     * @param date any date inside the period
     * @return the length of that period in days
     */
    public long getDaysInPeriod(LocalDate date) {
        return ChronoUnit.DAYS.between(getPeriodStart(date), getPeriodEnd(date)) + 1;
    }

    /**
     * Returns the budget id.
     *
     * @return the budget id, e.g. "b1001"
     */
    public String getBudgetId() {
        return budgetId;
    }

    /**
     * Sets the budget id.
     *
     * @param budgetId the new budget id
     */
    public void setBudgetId(String budgetId) {
        this.budgetId = budgetId;
    }

    /**
     * Returns the name shown to the user.
     *
     * @return the budget name
     */
    public String getBudgetName() {
        return budgetName;
    }

    /**
     * Sets the name shown to the user.
     *
     * @param budgetName the new budget name
     */
    public void setBudgetName(String budgetName) {
        this.budgetName = budgetName;
    }

    /**
     * Returns the spending limit for one period.
     *
     * @return the budget amount
     */
    public BigDecimal getBudgetAmount() {
        return budgetAmount;
    }

    /**
     * Sets the spending limit for one period.
     *
     * @param budgetAmount the new budget amount
     */
    public void setBudgetAmount(BigDecimal budgetAmount) {
        this.budgetAmount = budgetAmount;
    }

    /**
     * Returns how often the budget resets.
     *
     * @return "WEEKLY", "MONTHLY" or "YEARLY"
     */
    public String getBudgetPeriod() {
        return budgetPeriod;
    }

    /**
     * Sets how often the budget resets.
     *
     * @param budgetPeriod the new period (converted to upper case)
     */
    public void setBudgetPeriod(String budgetPeriod) {
        this.budgetPeriod = normalize(budgetPeriod);
    }

    /**
     * Returns the transaction category this budget covers.
     *
     * @return the category in upper case
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the transaction category this budget covers.
     *
     * @param category the new category (converted to upper case)
     */
    public void setCategory(String category) {
        this.category = normalize(category);
    }

    /**
     * Returns a one-line summary, e.g. "b1001 | Rent Budget | RENT | MONTHLY | 650.00".
     *
     * @return the budget as text
     */
    @Override
    public String toString() {
        return budgetId + " | " + budgetName + " | " + category + " | "
                + budgetPeriod + " | " + budgetAmount.toPlainString();
    }
}
