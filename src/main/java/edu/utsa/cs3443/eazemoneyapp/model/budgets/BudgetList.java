package edu.utsa.cs3443.eazemoneyapp.model.budgets;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds one user's budgets and reads/writes them from {@code data/<userId>/budgets.csv}.
 * It also works out how much has been spent against each budget by reading the user's
 * {@code transactions.csv}.
 * <p>
 * Rule: each budget covers exactly one category, and a user can have at most one
 * budget per category.
 */
public class BudgetList {

    /** First line of budgets.csv, giving the column order. */
    private static final String HEADER = "budgetId,budgetName,budgetAmount,category,budgetPeriod";

    /** The user's budgets, in the order they are stored. */
    private final ArrayList<Budget> budgets = new ArrayList<>();
    /** File the budgets are read from and saved to. */
    private final Path budgetsFile;
    /** File the transactions are read from to calculate spending. */
    private final Path transactionsFile;

    /**
     * Creates a list for one user, using {@code data/<userId>/budgets.csv} and
     * {@code data/<userId>/transactions.csv}. Call {@link #load()} to read the budgets.
     *
     * @param userId the logged-in user's id, e.g. "u1001"
     */
    public BudgetList(String userId) {
        this(Paths.get("data", userId, "budgets.csv"),
             Paths.get("data", userId, "transactions.csv"));
    }

    /**
     * Creates a list that uses explicit file locations (useful for tests).
     *
     * @param budgetsFile      the budgets CSV file to read and write
     * @param transactionsFile the transactions CSV file used to calculate spending
     */
    public BudgetList(Path budgetsFile, Path transactionsFile) {
        this.budgetsFile = budgetsFile;
        this.transactionsFile = transactionsFile;
    }

    // ------------------------------------------------------------------ load / save

    /**
     * Replaces the in-memory list with the contents of budgets.csv.
     * If the file does not exist the list becomes empty.
     *
     * @throws IOException if the file cannot be read or a row is invalid
     */
    public void load() throws IOException {
        ArrayList<Budget> loaded = new ArrayList<>();

        if (Files.exists(budgetsFile)) {
            List<String> lines = Files.readAllLines(budgetsFile, StandardCharsets.UTF_8);

            for (String line : lines) {
                if (line.isBlank() || line.startsWith("budgetId,")) {
                    continue;
                }

                String[] data = parseCsvLine(line);
                if (data.length != 5) {
                    throw new IOException("Invalid budget row: " + line);
                }

                // Column order matches HEADER: id, name, amount, category, period
                loaded.add(new Budget(
                        data[0].trim(),
                        data[1],
                        new BigDecimal(data[2].trim()),
                        data[4],
                        data[3]));
            }
        }

        budgets.clear();
        budgets.addAll(loaded);
    }

    /**
     * Writes every budget back to budgets.csv, creating the user's folder if needed.
     *
     * @throws IOException if the file cannot be written
     */
    public void save() throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);

        for (Budget b : budgets) {
            lines.add(String.join(",",
                    b.getBudgetId(),
                    escapeCsv(b.getBudgetName()),
                    b.getBudgetAmount().toPlainString(),
                    escapeCsv(b.getCategory()),
                    b.getBudgetPeriod()));
        }

        if (budgetsFile.getParent() != null) {
            Files.createDirectories(budgetsFile.getParent());
        }
        Files.write(budgetsFile, lines, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ CRUD

    /**
     * Checks whether this user already has a budget for a category.
     *
     * @param category the category to check (any letter case)
     * @return true if a budget for that category exists
     */
    public boolean categoryAlreadyBudgeted(String category) {
        return findByCategory(category) != null;
    }

    /**
     * Adds a budget to the list without saving. Rejected if a budget for the same category
     * or with the same id already exists. If the budget has no id, the next free one
     * (b1001, b1002, ...) is assigned. Call {@link #save()} afterwards to persist.
     *
     * @param b the budget to add
     * @return true if it was added, false if it was rejected
     */
    public boolean create(Budget b) {
        if (categoryAlreadyBudgeted(b.getCategory())) {
            return false;
        }

        if (b.getBudgetId() == null || b.getBudgetId().isBlank()) {
            b.setBudgetId(nextBudgetId());
        } else if (findById(b.getBudgetId()) != null) {
            return false;
        }

        budgets.add(b);
        return true;
    }

    /**
     * Validates what the user typed, adds the budget with the next free id and saves
     * budgets.csv. If saving fails the budget is removed again, so the list and the file
     * stay the same.
     *
     * @param name       budget name as typed
     * @param category   category as typed
     * @param amountText amount as typed, e.g. "250" or "$1,200.50"
     * @param period     "WEEKLY", "MONTHLY" or "YEARLY"
     * @return the budget that was added
     * @throws IllegalArgumentException if any input is invalid or the category already
     *         has a budget (the message can be shown to the user)
     * @throws IOException if budgets.csv could not be written
     */
    public Budget addBudget(String name, String category, String amountText, String period)
            throws IOException {
        String validName = Budget.validateName(name);
        String validCategory = Budget.validateCategory(category);
        BigDecimal amount = Budget.parseAmount(amountText);
        String validPeriod = Budget.validatePeriod(period);

        if (categoryAlreadyBudgeted(validCategory)) {
            throw new IllegalArgumentException("You already have a budget for " + validCategory + ".");
        }

        Budget budget = new Budget(null, validName, amount, validPeriod, validCategory);
        if (!create(budget)) {
            throw new IllegalArgumentException("This budget could not be added.");
        }

        try {
            save();
        } catch (IOException e) {
            delete(budget.getBudgetId());
            throw e;
        }
        return budget;
    }

    /**
     * Validates what the user typed and replaces the budget with this id, then saves
     * budgets.csv. The id stays the same. If saving fails the old budget is put back.
     *
     * @param budgetId   id of the budget to change
     * @param name       new name as typed
     * @param category   new category as typed
     * @param amountText new amount as typed
     * @param period     new period: "WEEKLY", "MONTHLY" or "YEARLY"
     * @return the updated budget
     * @throws IllegalArgumentException if any input is invalid, the budget doesn't exist,
     *         or the new category already belongs to another budget
     * @throws IOException if budgets.csv could not be written
     */
    public Budget updateBudget(String budgetId, String name, String category, String amountText,
                               String period) throws IOException {
        Budget existing = findById(budgetId);
        if (existing == null) {
            throw new IllegalArgumentException("That budget no longer exists.");
        }

        String validName = Budget.validateName(name);
        String validCategory = Budget.validateCategory(category);
        BigDecimal amount = Budget.parseAmount(amountText);
        String validPeriod = Budget.validatePeriod(period);

        Budget sameCategory = findByCategory(validCategory);
        if (sameCategory != null && sameCategory != existing) {
            throw new IllegalArgumentException("You already have a budget for " + validCategory + ".");
        }

        Budget updated = new Budget(existing.getBudgetId(), validName, amount, validPeriod, validCategory);
        if (!update(existing.getBudgetId(), updated)) {
            throw new IllegalArgumentException("This budget could not be updated.");
        }

        try {
            save();
        } catch (IOException e) {
            update(existing.getBudgetId(), existing);
            throw e;
        }
        return updated;
    }

    /**
     * Removes the budget with this id and saves budgets.csv. If saving fails the budget
     * is put back in its original position.
     *
     * @param budgetId id of the budget to remove
     * @throws IllegalArgumentException if the budget doesn't exist
     * @throws IOException if budgets.csv could not be written
     */
    public void deleteBudget(String budgetId) throws IOException {
        Budget existing = findById(budgetId);
        if (existing == null) {
            throw new IllegalArgumentException("That budget no longer exists.");
        }

        int index = budgets.indexOf(existing);
        budgets.remove(index);

        try {
            save();
        } catch (IOException e) {
            budgets.add(index, existing);
            throw e;
        }
    }

    /**
     * Returns all budgets in the order they are stored.
     *
     * @return a copy of the list, so changing it does not change this BudgetList
     */
    public ArrayList<Budget> getBudgets() {
        return new ArrayList<>(budgets);
    }

    /**
     * Finds a budget by its id (case-insensitive).
     *
     * @param budgetId the id to look for, e.g. "b1001"
     * @return the budget, or null if there is none
     */
    public Budget findById(String budgetId) {
        if (budgetId == null) {
            return null;
        }
        for (Budget b : budgets) {
            if (b.getBudgetId().equalsIgnoreCase(budgetId.trim())) {
                return b;
            }
        }
        return null;
    }

    /**
     * Finds the (only) budget for a category.
     *
     * @param category the category to look for (any letter case)
     * @return the budget, or null if there is none
     */
    public Budget findByCategory(String category) {
        String wanted = Budget.normalize(category);
        if (wanted == null) {
            return null;
        }
        for (Budget b : budgets) {
            if (b.getCategory().equals(wanted)) {
                return b;
            }
        }
        return null;
    }

    /**
     * Replaces the budget with this id without saving. The id cannot change, and the new
     * category must not belong to a different budget. Call {@link #save()} afterwards.
     *
     * @param budgetId id of the budget to replace
     * @param updated  the new version of the budget (same id)
     * @return true if it was replaced, false if it was rejected
     */
    public boolean update(String budgetId, Budget updated) {
        Budget existing = findById(budgetId);
        if (existing == null || !existing.getBudgetId().equalsIgnoreCase(updated.getBudgetId())) {
            return false;
        }

        Budget sameCategory = findByCategory(updated.getCategory());
        if (sameCategory != null && sameCategory != existing) {
            return false;
        }

        budgets.set(budgets.indexOf(existing), updated);
        return true;
    }

    /**
     * Removes the budget with this id without saving. Call {@link #save()} afterwards.
     *
     * @param budgetId id of the budget to remove
     * @return true if a budget was removed
     */
    public boolean delete(String budgetId) {
        Budget existing = findById(budgetId);
        return existing != null && budgets.remove(existing);
    }

    // ------------------------------------------------------------------ spending

    /**
     * Returns how much was spent in the budget's category during the current period
     * (this week, month or year).
     *
     * @param b the budget
     * @return the amount spent, 0 or more
     * @throws IOException if transactions.csv cannot be read
     */
    public BigDecimal getSpent(Budget b) throws IOException {
        return getSpent(b, LocalDate.now());
    }

    /**
     * Returns the total spent in the budget's category during the period that contains
     * {@code date} (e.g. for a MONTHLY budget and 2026-11-15: from 2026-11-01 to 2026-11-30).
     * Reads transactions.csv directly and adds up the expenses (negative amounts) whose
     * category matches. Income and refunds (positive amounts) are not counted.
     *
     * @param b    the budget
     * @param date any day inside the period to check
     * @return the amount spent, 0 if the user has no transactions file
     * @throws IOException if transactions.csv cannot be read or has an invalid row
     */
    public BigDecimal getSpent(Budget b, LocalDate date) throws IOException {
        BigDecimal spent = BigDecimal.ZERO;
        LocalDate start = b.getPeriodStart(date);
        LocalDate end = b.getPeriodEnd(date);

        if (!Files.exists(transactionsFile)) {
            return spent;
        }

        try (BufferedReader reader = Files.newBufferedReader(transactionsFile, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null) {
                return spent;
            }

            // Locate columns by name so a reordered file still works.
            String[] columns = parseCsvLine(header);
            int dateCol = indexOf(columns, "date");
            int categoryCol = indexOf(columns, "category");
            int amountCol = indexOf(columns, "amount");
            if (dateCol < 0 || categoryCol < 0 || amountCol < 0) {
                throw new IOException("transactions.csv is missing a date, category or amount column");
            }

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }

                String[] data = parseCsvLine(line);
                if (data.length <= Math.max(dateCol, Math.max(categoryCol, amountCol))) {
                    throw new IOException("Invalid transaction row: " + line);
                }

                if (!Budget.normalize(data[categoryCol]).equals(b.getCategory())) {
                    continue;
                }

                LocalDate when;
                try {
                    when = LocalDate.parse(data[dateCol].trim());
                } catch (DateTimeParseException e) {
                    throw new IOException("Invalid date in transaction row: " + line);
                }
                if (when.isBefore(start) || when.isAfter(end)) {
                    continue;
                }

                BigDecimal amount = new BigDecimal(data[amountCol].trim());
                if (amount.signum() < 0) {
                    spent = spent.add(amount.negate());
                }
            }
        }

        return spent;
    }

    /**
     * Returns the budget amount minus what has been spent this period.
     *
     * @param b the budget
     * @return the amount left (negative when the budget is exceeded)
     * @throws IOException if transactions.csv cannot be read
     */
    public BigDecimal getRemaining(Budget b) throws IOException {
        return b.getBudgetAmount().subtract(getSpent(b));
    }

    /**
     * Returns whether the budget is on track, near its limit (80% or more spent) or over
     * budget in the current period.
     *
     * @param b the budget
     * @return the budget's status
     * @throws IOException if transactions.csv cannot be read
     */
    public BudgetStatus getStatus(Budget b) throws IOException {
        return BudgetStatus.of(getSpent(b), b.getBudgetAmount());
    }

    /**
     * Checks whether more than the budget amount has been spent this period.
     *
     * @param b the budget
     * @return true if the budget is exceeded
     * @throws IOException if transactions.csv cannot be read
     */
    public boolean isExceeded(Budget b) throws IOException {
        return getSpent(b).compareTo(b.getBudgetAmount()) > 0;
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Returns the next id after the highest numeric "bNNNN" id in this user's list.
     *
     * @return e.g. "b1011" if the highest id is "b1010", or "b1001" for an empty list
     */
    private String nextBudgetId() {
        int max = 1000;
        for (Budget b : budgets) {
            String id = b.getBudgetId();
            if (id != null && id.length() > 1 && (id.charAt(0) == 'b' || id.charAt(0) == 'B')) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(1)));
                } catch (NumberFormatException ignored) {
                    // non-numeric id, skip it
                }
            }
        }
        return "b" + (max + 1);
    }

    /**
     * Finds a column in the CSV header by name (case-insensitive).
     *
     * @param columns the header columns
     * @param name    the column to find, e.g. "amount"
     * @return its index, or -1 if it is missing
     */
    private static int indexOf(String[] columns, String name) {
        for (int i = 0; i < columns.length; i++) {
            if (columns[i].trim().equalsIgnoreCase(name)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Wraps a text field in quotes if it contains commas, quotes or line breaks.
     *
     * @param value the text to write
     * @return the text, safe to write as one CSV field
     */
    private static String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /**
     * Splits one CSV row into fields, honouring quoted fields and "" escapes.
     *
     * @param line one row of the CSV file
     * @return the fields in order
     */
    private static String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                if (insideQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    insideQuotes = !insideQuotes;
                }
            } else if (c == ',' && !insideQuotes) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        values.add(current.toString());
        return values.toArray(new String[0]);
    }
}
