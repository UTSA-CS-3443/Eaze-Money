package edu.utsa.cs3443.eazemoneyapp.model.transactions;

import java.util.ArrayList;
import java.time.LocalDate;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.nio.charset.StandardCharsets;
/**
 * Manages a collection of transactions and provides methods
 * for adding, retrieving, updating, deleting, and filtering
 * transactions. Handles loading and saving transaction data
 * using a CSV file.
 */
public class TransactionList {
    private ArrayList<Transaction> transactions;
    private Path filePath;

    /**
     * Creates a transaction list that reads from the specified user's data directory.
     *
     * @param userId the ID of the user whose transactions should be loaded
     */
    public TransactionList(String userId) {
        transactions = new ArrayList<>();

        filePath = Paths.get("data", userId, "transactions.csv");
    }

    /**
     * Creates a transaction list that reads from and writes to the specified file path.
     *
     * @param filePath the path of the transactions CSV file
     */
    public TransactionList(Path filePath) {
        transactions = new ArrayList<>();
        this.filePath = filePath;
    }


    // -----------CRUD Operations-----------

    /** Add a new transaction
     *
     * @param transaction the transaction to add
     * @return {@code true} if the transaction was added successfully;
     *         {@code false} if its ID is already in use
     */
    public boolean addTransaction(Transaction transaction) {
        // Check whether the transaction ID already exists
        for (Transaction existing : transactions) {
            if (existing.getTransactionId().equals(transaction.getTransactionId())) {
                return false;
            }
        }

        // Only add the transaction if its ID is unique
        transactions.add(transaction);
        return true;
    }

    /** Generates the next available unique transaction ID.
     *
     * @return the next available transaction ID
     */
    public String nextTransactionId() {
        int nextNumber = 1;
        for (Transaction transaction : transactions) {
            String id = transaction.getTransactionId();
            if (id.startsWith("t1")) {
                try {
                    nextNumber = Math.max(nextNumber, Integer.parseInt(id.substring(2)) + 1);
                } catch (NumberFormatException ignored) {
                    // Ignore IDs that do not end in a numeric sequence.
                }
            }
        }

        String nextId = String.format("t1%03d", nextNumber);
        while (findTransactionById(nextId) != null) {
            nextId = String.format("t1%03d", ++nextNumber);
        }
        return nextId;
    }

    /**
     * Gets all currently loaded transactions.
     *
     * @return a copy of the transaction list
     */
    public ArrayList<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }

    /** Searches for a transaction using its unique ID.
     *
     * @param id the transaction ID to find
     * @return the matching transaction, or {@code null} if not found
     */
    public Transaction findTransactionById(String id) {
        for (Transaction transaction : transactions) {
            if (transaction.getTransactionId().equals(id)) {
                return transaction;
            }
        }

        return null;
    }

    /**
     * Replaces an existing transaction with an updated transaction.
     *
     * @param transactionId the ID of the transaction to update
     * @param updatedTransaction the replacement transaction
     * @return {@code true} if the transaction was updated; {@code false} otherwise
     */
    public boolean updateTransaction(String transactionId, Transaction updatedTransaction) {
        Transaction current = findTransactionById(transactionId);
        if (current == null || !updatedTransaction.getTransactionId().equals(transactionId)) {
            return false;
        }

        transactions.set(transactions.indexOf(current), updatedTransaction);
        return true;
    }

    /**
     * Deletes the transaction with the specified ID.
     *
     * @param transactionId the ID of the transaction to delete
     * @return {@code true} if the transaction was deleted; {@code false} if it was not found
     */
    public boolean deleteTransaction(String transactionId) {
        Transaction transaction = findTransactionById(transactionId);
        return transaction != null && transactions.remove(transaction);
    }


    // -----------Filter methods-----------

    // Find transactions by category
    /**
     * Finds transactions assigned to the specified category.
     *
     * @param category the category to match, ignoring case
     * @return matching transactions
     */
    public ArrayList<Transaction> findByCategory(String category) {
        ArrayList<Transaction> results = new ArrayList<>();

        for (Transaction transaction : transactions) {
            if (transaction.getCategory().equalsIgnoreCase(category)) {
                results.add(transaction);
            }
        }

        return results;
    }

    /**
     * Finds transactions associated with the specified wallet.
     *
     * @param walletId the wallet ID to match
     * @return matching transactions
     */
    public ArrayList<Transaction> findByWallet(String walletId) {
        ArrayList<Transaction> results = new ArrayList<>();

        for (Transaction transaction : transactions) {
            if (transaction.getWalletId().equals(walletId)) {
                results.add(transaction);
            }
        }

        return results;
    }

    /**
     * Finds transactions whose dates fall within an inclusive range.
     *
     * @param start the first date to include
     * @param end the last date to include
     * @return transactions within the date range
     */
    public ArrayList<Transaction> findByDateRange(LocalDate start, LocalDate end) {
        ArrayList<Transaction> results = new ArrayList<>();

        for (Transaction transaction : transactions) {
            LocalDate date = transaction.getDate();

            if (!date.isBefore(start) && !date.isAfter(end)) {
                results.add(transaction);
            }
        }

        return results;
    }

    // -----------CSV IO Handling-----------
    /**
     * Loads transactions from the configured CSV file.
     *
     * @throws IOException if the file cannot be read or contains an invalid transaction row
     */
    public void loadTransactions() throws IOException {
        ArrayList<Transaction> loaded = new ArrayList<>();

        if (!Files.exists(filePath)) {
            return;
        }

        // Read all lines from the CSV file
        for (String line : Files.readAllLines(filePath)) {

            // Skip the header and empty lines
            if (line.startsWith("transactionId,") || line.trim().isEmpty()){
                continue;
            }

            // Split each row into individual values
            String[] data = parseCsvLine(line);

            if (data.length != 6) {
                throw new IOException("Invalid transaction row: " + line);
            }

            // Convert CSV values into the correct Java types
            Transaction transaction = new Transaction(
                    data[0],
                    LocalDate.parse(data[1]),
                    data[2],
                    data[3],
                    data[4],
                    new BigDecimal(data[5])
            );

            loaded.add(transaction);
        }

        transactions.clear();
        transactions.addAll(loaded);
    }

    /**
     * Saves the current transaction list to the CSV file.
     *
     * @throws IOException if an error occurs while writing to the file
     */
    public void saveTransactions() throws IOException {

        List<String> lines = new ArrayList<>();

        // CSV header
        lines.add("transactionId,date,note,category,walletId,amount");

        // Convert each transaction into a CSV row
        for (Transaction transaction : transactions) {

            String line = String.join(",",
                    transaction.getTransactionId(),
                    transaction.getDate().toString(),
                    escapeCsv(transaction.getNote()),
                    escapeCsv(transaction.getCategory()),
                    transaction.getWalletId(),
                    transaction.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString()
            );

            lines.add(line);
        }

        //Create the users folder if it doesn't exist
        Files.createDirectories(filePath.getParent());

        // Write all rows/transactions to the CSV file
        Files.write(filePath, lines, StandardCharsets.UTF_8);
    }

    /**
     * Escapes commas, quotation marks, and newline characters
     * in a text value for CSV formatting.
     *
     * @param value the text value to format
     * @return the CSV-formatted text value
     */
    private String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"")
                || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }


    /**
     * Parses a CSV line into individual values while handling
     * quoted fields and escaped quotation marks.
     *
     * @param line the CSV line to parse
     * @return an array containing the parsed values
     */
    private String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                // Two quotation marks represent one literal quote
                if (insideQuotes && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {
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
