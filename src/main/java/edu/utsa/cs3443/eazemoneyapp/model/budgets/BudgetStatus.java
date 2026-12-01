package edu.utsa.cs3443.eazemoneyapp.model.budgets;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * How much of a budget has been used in the current period.
 * <ul>
 *   <li>{@link #ON_TRACK} - less than 80% of the budget is spent (shown green)</li>
 *   <li>{@link #NEAR_LIMIT} - 80% or more is spent, but not over the limit (shown yellow)</li>
 *   <li>{@link #OVER_BUDGET} - more than the budget amount is spent (shown red)</li>
 * </ul>
 */
public enum BudgetStatus {

    /** Less than {@link #NEAR_LIMIT_THRESHOLD} of the budget is spent. */
    ON_TRACK("On track"),

    /** At least {@link #NEAR_LIMIT_THRESHOLD} of the budget is spent, but not more than all of it. */
    NEAR_LIMIT("Near limit"),

    /** More than the budget amount is spent. */
    OVER_BUDGET("Over budget");

    /** Share of the budget (0.80 = 80%) at which a budget counts as near its limit. */
    public static final BigDecimal NEAR_LIMIT_THRESHOLD = new BigDecimal("0.80");

    /** Text shown to the user, e.g. "Near limit". */
    private final String label;

    /**
     * Creates a status with the text shown to the user.
     *
     * @param label the text shown in the Status column
     */
    BudgetStatus(String label) {
        this.label = label;
    }

    /**
     * Returns the text shown to the user for this status.
     *
     * @return e.g. "Near limit"
     */
    public String getLabel() {
        return label;
    }

    /**
     * Works out the status from what has been spent and the budget amount.
     *
     * @param spent  amount spent in the current period (0 or more)
     * @param amount the budget amount
     * @return {@link #OVER_BUDGET} if spent is greater than the amount, {@link #NEAR_LIMIT}
     *         if spent is at least 80% of it, otherwise {@link #ON_TRACK}
     */
    public static BudgetStatus of(BigDecimal spent, BigDecimal amount) {
        if (spent.compareTo(amount) > 0) {
            return OVER_BUDGET;
        }
        if (spent.compareTo(amount.multiply(NEAR_LIMIT_THRESHOLD)) >= 0 && spent.signum() > 0) {
            return NEAR_LIMIT;
        }
        return ON_TRACK;
    }

    /**
     * Returns the share of the budget that has been spent, e.g. 0.75 for 75%.
     * The value can be greater than 1 when the budget is exceeded.
     *
     * @param spent  amount spent in the current period
     * @param amount the budget amount
     * @return spent divided by amount (0 if the amount is 0 and nothing is spent)
     */
    public static double fractionUsed(BigDecimal spent, BigDecimal amount) {
        if (amount.signum() <= 0) {
            return spent.signum() > 0 ? 1.0 : 0.0;
        }
        return spent.divide(amount, 4, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Returns the text shown to the user.
     *
     * @return the same as {@link #getLabel()}
     */
    @Override
    public String toString() {
        return label;
    }
}
