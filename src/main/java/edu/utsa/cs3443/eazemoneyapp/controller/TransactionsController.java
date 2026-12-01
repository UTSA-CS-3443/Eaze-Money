
package edu.utsa.cs3443.eazemoneyapp.controller;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import edu.utsa.cs3443.eazemoneyapp.Session;
import edu.utsa.cs3443.eazemoneyapp.model.transactions.Transaction;
import edu.utsa.cs3443.eazemoneyapp.model.transactions.TransactionList;
import edu.utsa.cs3443.eazemoneyapp.util.Dialogs;
import java.io.IOException;
import javafx.beans.property.SimpleStringProperty;
import java.util.ArrayList;
import javafx.scene.control.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.TableCell;
import edu.utsa.cs3443.eazemoneyapp.model.wallet.Wallet;
import edu.utsa.cs3443.eazemoneyapp.model.wallet.WalletList;


/**
 * Controls the Transactions page of the application.
 * Handles displaying, adding, editing, and deleting transactions,
 * as well as updating the transaction table.
 */
public class TransactionsController extends BaseController {

    @FXML
    private Button addTransactionButton;

    @FXML
    private Button editTransactionButton;

    @FXML
    private Button deleteTransactionButton;

    @FXML
    private TableView<Object> transactionsTable;

    @FXML
    private TableColumn<Object, String> dateColumn;

    @FXML
    private TableColumn<Object, String> transactionColumn;

    @FXML
    private TableColumn<Object, String> categoryColumn;

    @FXML
    private TableColumn<Object, String> walletColumn;


    @FXML
    private TableColumn<Object, BigDecimal> amountColumn;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> categoryFilter;

    @FXML
    private ComboBox<String> walletFilter;

    @FXML
    private ComboBox<String> typeFilter;

    private TransactionList transactionList;
    private final WalletList walletList = new WalletList();

    /**
     * Initializes the Transactions page by configuring the table
     * columns and setting up the button actions.
     */
    @FXML
    private void initialize() {
        transactionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        dateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        ((Transaction) data.getValue()).getDate().toString()
                )
        );

        transactionColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        ((Transaction) data.getValue()).getNote()
                )
        );

        categoryColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        ((Transaction) data.getValue()).getCategory()
                )
        );

        walletColumn.setCellValueFactory(data -> {
            String walletId = ((Transaction) data.getValue()).getWalletId();
            Wallet wallet = walletList.findWalletById(walletId);

            return new SimpleStringProperty(
                    wallet != null ? wallet.getWalletName() : walletId
            );
        });

        amountColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(
                        ((Transaction) data.getValue()).getAmount()
                )
        );

        amountColumn.setCellFactory(column -> new TableCell<Object, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);

                if (empty || amount == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(amount.toPlainString());

                    if (amount.signum() > 0) {
                        setStyle("-fx-text-fill: #16803C; -fx-font-weight: bold;");
                    } else if (amount.signum() < 0) {
                        setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                    } else {
                        setStyle("");
                    }
                }
            }
        });


        addTransactionButton.setOnAction(event -> showTransactionDialog(null));
        editTransactionButton.setOnAction(event -> editSelectedTransaction());
        deleteTransactionButton.setOnAction(event -> deleteSelectedTransaction());

        typeFilter.getItems().addAll(
                "All Types", "Income", "Expense"
        );

        typeFilter.setValue("All Types");

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters());

        categoryFilter.setOnAction(event -> applyFilters());
        walletFilter.setOnAction(event -> applyFilters());
        typeFilter.setOnAction(event -> applyFilters());
    }
    /**
     * Filters transactions based on the user's search
     * and selected category, wallet, and transaction type.
     */
    private void applyFilters() {
        if (transactionList == null) {
            return;
        }

        String search = searchField.getText().toLowerCase().trim();
        String category = categoryFilter.getValue();
        String wallet = walletFilter.getValue();
        String type = typeFilter.getValue();

        transactionsTable.getItems().clear();

        for (Transaction transaction : transactionList.getTransactions()) {

            Wallet transactionWallet =
                    walletList.findWalletById(transaction.getWalletId());

            String walletName = transactionWallet != null
                    ? transactionWallet.getWalletName()
                    : transaction.getWalletId();

            boolean matchesSearch = transaction.getNote()
                    .toLowerCase().contains(search);

            boolean matchesCategory = category == null
                    || category.equals("All Categories")
                    || transaction.getCategory().equals(category);

            boolean matchesWallet = wallet == null
                    || wallet.equals("All Wallets")
                    || walletName.equals(wallet);

            boolean matchesType = type == null
                    || type.equals("All Types")
                    || (type.equals("Income")
                    && transaction.getAmount().signum() > 0)
                    || (type.equals("Expense")
                    && transaction.getAmount().signum() < 0);

            if (matchesSearch && matchesCategory
                    && matchesWallet && matchesType) {
                transactionsTable.getItems().add(transaction);
            }
        }
    }

    /**
     * Opens the transaction dialog to edit the currently
     * selected transaction in the table.
     */
    private void editSelectedTransaction() {
        Transaction selected = (Transaction) transactionsTable
                .getSelectionModel().getSelectedItem();

        if (selected == null) {
            Dialogs.showError("Please select a transaction to edit.");
            return;
        }

        showTransactionDialog(selected);
    }
    /**
     * Deletes the selected transaction and updates
     * the transaction table to reflect the change.
     */
    private void deleteSelectedTransaction() {
        Transaction selected = (Transaction) transactionsTable
                .getSelectionModel().getSelectedItem();

        if (selected == null) {
            Dialogs.showError("Please select a transaction to delete.");
            return;
        }

        if (transactionList.deleteTransaction(selected.getTransactionId())) {
            try {
                transactionList.saveTransactions();
                refreshCategoryFilter();
                applyFilters();
                Dialogs.showInfo("Transaction deleted successfully!");
            } catch (IOException e) {
                Dialogs.showError("Failed to save changes: " + e.getMessage());
            }
        }
    }

    /**
     * Updates the Transactions page when it is displayed
     * and loads the transactions associated with the current user.
     */
@Override
public void onShow() {
    String userId = Session.getUserID();

    if (userId == null) {
        Dialogs.showError("Please log in to manage transactions.");
        return;
    }

    transactionList = new TransactionList(userId);
    walletList.loadWallets(userId);

    try {
        transactionList.loadTransactions();
    } catch (IOException e) {
        Dialogs.showError("Failed to load transactions: " + e.getMessage());
    }
    transactionsTable.getItems().setAll(transactionList.getTransactions());

    refreshCategoryFilter();

    walletFilter.getItems().clear();
    walletFilter.getItems().add("All Wallets");

    for (Wallet wallet : walletList.getWallets()) {
        walletFilter.getItems().add(wallet.getWalletName());
    }

    walletFilter.setValue("All Wallets");
}

    /**
     * Displays a dialog that allows the user to add a new
     * transaction or edit an existing transaction.
     *
     * @param existing the transaction to edit, or null
     *                 when adding a new transaction
     */
    private void showTransactionDialog(Transaction existing) {
        Dialog<Transaction> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Transaction" : "Edit Transaction");
        dialog.setHeaderText(existing == null ? "Enter transaction details" : "Edit transaction details");

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        DatePicker datePicker = new DatePicker(LocalDate.now());
        TextField noteField = new TextField();
        TextField categoryField = new TextField();
        ComboBox<Wallet> walletField = new ComboBox<>();
        walletField.getItems().addAll(walletList.getWallets());
        walletField.setPromptText("Select a wallet");
        walletField.setEditable(false);
        TextField amountField = new TextField();
        ComboBox<String> typeField = new ComboBox<>();
        typeField.getItems().addAll("Income", "Expense");
        typeField.setValue("Expense");

        walletField.setConverter(new javafx.util.StringConverter<Wallet>() {
            @Override
            public String toString(Wallet wallet) {
                return wallet == null ? "" : wallet.getWalletName();
            }

            @Override
            public Wallet fromString(String name) {
                return null;
            }
        });

        if (existing != null) {
            datePicker.setValue(existing.getDate());
            noteField.setText(existing.getNote());
            categoryField.setText(existing.getCategory());
            walletField.setValue(
                    walletList.findWalletById(existing.getWalletId())
            );
            amountField.setText(existing.getAmount().abs().toString());

            typeField.setValue(
                    existing.getAmount().signum() < 0 ? "Expense" : "Income"
            );
        }

        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.addRow(0, new Label("Date:"), datePicker);
        grid.addRow(1, new Label("Description:"), noteField);
        grid.addRow(2, new Label("Category:"), categoryField);
        grid.addRow(3, new Label("Wallet:"), walletField);
        grid.addRow(4, new Label("Type:"), typeField);
        grid.addRow(5, new Label("Amount:"), amountField);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().lookupButton(saveButton)
                .disableProperty()
                .bind(walletField.valueProperty().isNull());

        dialog.setResultConverter(button -> {
            if (button == saveButton) {
                try {
                    BigDecimal amount = new BigDecimal(amountField.getText().trim()).abs();

                    if ("Expense".equals(typeField.getValue())) {
                        amount = amount.negate();
                    }
                    return new Transaction(
                            existing == null ? transactionList.nextTransactionId() : existing.getTransactionId(),
                            datePicker.getValue(),
                            noteField.getText(),
                            categoryField.getText(),
                            walletField.getValue().getWalletId(),
                            amount
                    );
                } catch (Exception e) {
                    Dialogs.showError("Invalid transaction details: " + e.getMessage());
                }
            }
            return null;
        });

        dialog.showAndWait().ifPresent(transaction -> {
            if (transactionList != null &&
                    (existing == null
                            ? transactionList.addTransaction(transaction)
                            : transactionList.updateTransaction(existing.getTransactionId(), transaction))) {
                try {
                    transactionList.saveTransactions();
                    refreshCategoryFilter();
                    applyFilters();
                    Dialogs.showInfo(existing == null
                            ? "Transaction added successfully!"
                            : "Transaction updated successfully!");
                } catch (IOException e) {
                    Dialogs.showError("Failed to save transaction: " + e.getMessage());
                }
            }
        });
    }
    /**
     * Refreshes the category filter using the current transactions.
     */
    private void refreshCategoryFilter() {
        String selectedCategory = categoryFilter.getValue();

        categoryFilter.getItems().clear();
        categoryFilter.getItems().add("All Categories");

        for (Transaction transaction : transactionList.getTransactions()) {
            String category = transaction.getCategory();

            if (!categoryFilter.getItems().contains(category)) {
                categoryFilter.getItems().add(category);
            }
        }

        if (categoryFilter.getItems().contains(selectedCategory)) {
            categoryFilter.setValue(selectedCategory);
        } else {
            categoryFilter.setValue("All Categories");
        }
    }
}
