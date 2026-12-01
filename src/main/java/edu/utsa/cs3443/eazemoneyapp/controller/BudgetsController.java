package edu.utsa.cs3443.eazemoneyapp.controller;

import edu.utsa.cs3443.eazemoneyapp.model.budgets.Budget;
import edu.utsa.cs3443.eazemoneyapp.model.budgets.BudgetList;
import edu.utsa.cs3443.eazemoneyapp.model.budgets.BudgetStatus;
import edu.utsa.cs3443.eazemoneyapp.util.Navigator;
import edu.utsa.cs3443.eazemoneyapp.util.Page;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller for the Budgets page (shown next to the sidebar). It demonstrates all four
 * CRUD operations on the logged-in user's budgets:
 * <ul>
 *   <li>Create - "+ Add Budget" opens a pop-up form</li>
 *   <li>Read - the table lists every budget with a progress bar, a coloured status
 *       (green On track, yellow Near limit, red Over budget) and the days left in the period</li>
 *   <li>Update - "Edit" (or double-clicking a row) opens the same form filled in</li>
 *   <li>Delete - "Delete" asks for confirmation, then removes the budget</li>
 * </ul>
 * Validation and saving to {@code data/<userId>/budgets.csv} happen in {@link BudgetList};
 * this controller only shows the data and the pop-ups.
 */
public class BudgetsController extends BaseController {

    /** Style classes for the three statuses, defined in css/budgets.css. */
    private static final String[] STATUS_CLASSES = {"status-ok", "status-near", "status-over"};

    /** Table listing the user's budgets. */
    @FXML private TableView<Budget> budgetsTable;
    /** Column with the budget name, and its category and period underneath. */
    @FXML private TableColumn<Budget, Budget> nameColumn;
    /** Column with the budget amount. */
    @FXML private TableColumn<Budget, String> amountColumn;
    /** Column with the amount spent this period. */
    @FXML private TableColumn<Budget, String> spentColumn;
    /** Column with the amount left this period. */
    @FXML private TableColumn<Budget, String> remainingColumn;
    /** Column with a progress bar of how much is spent. */
    @FXML private TableColumn<Budget, Budget> progressColumn;
    /** Column with the coloured status label. */
    @FXML private TableColumn<Budget, Budget> statusColumn;
    /** Column with the days left in the current period. */
    @FXML private TableColumn<Budget, String> daysLeftColumn;

    /** Opens the Edit pop-up for the selected budget. */
    @FXML private Button editButton;
    /** Deletes the selected budget after confirmation. */
    @FXML private Button deleteButton;

    /** The logged-in user's budgets. */
    private BudgetList budgetList;
    /** Spent per budget id, calculated once each time the table is refreshed. */
    private final Map<String, BigDecimal> spentById = new HashMap<>();

    /** Creates the controller. JavaFX calls this when budgets-view.fxml is loaded. */
    public BudgetsController() {
    }

    /**
     * Called by JavaFX after the FXML is loaded. Sets up the table columns, the progress
     * bar and status cells, and enables Edit/Delete only while a row is selected.
     */
    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        nameColumn.setCellFactory(col -> new NameCell());
        amountColumn.setCellValueFactory(c -> text(money(c.getValue().getBudgetAmount())));
        spentColumn.setCellValueFactory(c -> text(money(spent(c.getValue()))));
        remainingColumn.setCellValueFactory(c ->
                text(money(c.getValue().getBudgetAmount().subtract(spent(c.getValue())))));
        daysLeftColumn.setCellValueFactory(c -> text(daysLeftText(c.getValue())));

        progressColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        progressColumn.setCellFactory(col -> new ProgressCell());
        statusColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        statusColumn.setCellFactory(col -> new StatusCell());

        // Edit and Delete only make sense once a budget is selected in the table.
        editButton.disableProperty().bind(budgetsTable.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(budgetsTable.getSelectionModel().selectedItemProperty().isNull());

        // Double-clicking a row is a shortcut for Edit.
        budgetsTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && budgetsTable.getSelectionModel().getSelectedItem() != null) {
                onEdit();
            }
        });
    }

    /**
     * Called every time the Budgets page is shown. Loads the logged-in user's budgets
     * and fills the table; goes back to the start page if nobody is logged in.
     */
    @Override
    public void onShow() {
        if (getAccount() == null) {
            Navigator.showPage(Page.STARTING);
            return;
        }
        budgetList = new BudgetList(getAccount().getUserID());
        try {
            budgetList.load();
        } catch (IOException | NumberFormatException e) {
            showError("Could not load your budgets: " + e.getMessage());
        }
        refreshTable(null);
    }

    // ------------------------------------------------------------------ CRUD buttons

    /** Create: opens an empty budget form and adds the budget when it is saved. */
    @FXML
    private void onAdd() {
        Budget added = showBudgetDialog(null);
        if (added != null) {
            refreshTable(added.getBudgetId());
        }
    }

    /** Update: opens the form filled in with the selected budget and saves the changes. */
    @FXML
    private void onEdit() {
        Budget selected = budgetsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a budget in the table first.");
            return;
        }
        Budget updated = showBudgetDialog(selected);
        if (updated != null) {
            refreshTable(updated.getBudgetId());
        }
    }

    /** Delete: asks for confirmation, then removes the selected budget. */
    @FXML
    private void onDelete() {
        Budget selected = budgetsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a budget in the table first.");
            return;
        }
        boolean yes = confirm("Delete this budget?\n\n"
                + selected.getBudgetName() + "\n"
                + selected.getCategory() + " - " + money(selected.getBudgetAmount())
                + " " + selected.getBudgetPeriod().toLowerCase() + "\n\n"
                + "This cannot be undone.");
        if (!yes) {
            return;
        }
        try {
            budgetList.deleteBudget(selected.getBudgetId());
            refreshTable(null);
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            refreshTable(null);
        } catch (IOException e) {
            showError("Could not delete the budget: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ pop-up form

    /**
     * Shows the budget form as a pop-up. With {@code existing == null} it adds a new budget,
     * otherwise it edits that budget. The pop-up stays open until the input is valid and
     * saved, or the user presses Cancel.
     *
     * @param existing the budget to edit, or null to add a new one
     * @return the saved budget, or null if the user cancelled
     */
    private Budget showBudgetDialog(Budget existing) {
        boolean editing = existing != null;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(Navigator.getStage());
        dialog.setTitle(editing ? "Edit Budget" : "Add Budget");
        dialog.setHeaderText(editing ? "Change the details of " + existing.getBudgetName()
                                     : "Enter the details of your new budget");
        // Use the app's stylesheets so the pop-up matches the rest of the app.
        dialog.getDialogPane().getStylesheets().addAll(Navigator.getStage().getScene().getStylesheets());

        TextField nameField = new TextField(editing ? existing.getBudgetName() : "");
        nameField.setPromptText("e.g. Groceries Budget");
        TextField categoryField = new TextField(editing ? existing.getCategory() : "");
        categoryField.setPromptText("e.g. GROCERIES");
        TextField amountField = new TextField(editing ? existing.getBudgetAmount().toPlainString() : "");
        amountField.setPromptText("e.g. 250.00");
        ComboBox<String> periodBox = new ComboBox<>();
        periodBox.getItems().setAll(Budget.VALID_PERIODS);
        periodBox.getSelectionModel().select(editing ? existing.getBudgetPeriod() : "MONTHLY");
        periodBox.setMaxWidth(Double.MAX_VALUE);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Budget name:"), nameField);
        grid.addRow(1, new Label("Category:"), categoryField);
        grid.addRow(2, new Label("Amount:"), amountField);
        grid.addRow(3, new Label("Period:"), periodBox);
        dialog.getDialogPane().setContent(grid);

        ButtonType saveType = new ButtonType(editing ? "Save Changes" : "Add Budget",
                ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        // Save when the button is pressed; if something is wrong, show the error and keep
        // the pop-up open so the user can fix it without retyping everything.
        Budget[] saved = new Budget[1];
        Node saveButton = dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (editing) {
                    saved[0] = budgetList.updateBudget(existing.getBudgetId(), nameField.getText(),
                            categoryField.getText(), amountField.getText(), periodBox.getValue());
                } else {
                    saved[0] = budgetList.addBudget(nameField.getText(), categoryField.getText(),
                            amountField.getText(), periodBox.getValue());
                }
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
                event.consume();
            } catch (IOException e) {
                showError("Could not save the budget: " + e.getMessage());
                event.consume();
            }
        });

        nameField.requestFocus();
        dialog.showAndWait();
        return saved[0];
    }

    // ------------------------------------------------------------------ table cells

    /**
     * Table cell showing the budget name in bold, with its category and period
     * underneath in smaller text, e.g. "Rent Budget" / "RENT · Monthly".
     */
    private static class NameCell extends TableCell<Budget, Budget> {

        /** The budget name. */
        private final Label name = new Label();
        /** The category and period, e.g. "RENT · Monthly". */
        private final Label details = new Label();
        /** Holds the two labels one above the other. */
        private final VBox box = new VBox(2, name, details);

        /** Creates the cell. */
        NameCell() {
            name.getStyleClass().add("budget-name");
            details.getStyleClass().add("budget-details");
            box.setAlignment(Pos.CENTER_LEFT);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        }

        /**
         * Shows the name, category and period of the budget in this row.
         *
         * @param budget the budget in this row
         * @param empty  true if the row has no budget
         */
        @Override
        protected void updateItem(Budget budget, boolean empty) {
            super.updateItem(budget, empty);
            if (empty || budget == null) {
                setGraphic(null);
                return;
            }
            name.setText(budget.getBudgetName());
            details.setText(budget.getCategory() + " \u00B7 " + capitalize(budget.getBudgetPeriod()));
            setGraphic(box);
        }
    }

    /**
     * Table cell showing a progress bar of how much of the budget is spent, plus the
     * percentage. The bar is green, yellow or red depending on the budget's status.
     */
    private class ProgressCell extends TableCell<Budget, Budget> {

        /** The progress bar. */
        private final ProgressBar bar = new ProgressBar();
        /** The percentage next to the bar, e.g. "75%". */
        private final Label percent = new Label();
        /** Holds the bar and the percentage side by side. */
        private final HBox box = new HBox(8, bar, percent);

        /** Creates the cell and lays out the bar and the percentage. */
        ProgressCell() {
            bar.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(bar, Priority.ALWAYS);
            percent.setMinWidth(48);
            percent.getStyleClass().add("progress-percent");
            box.setAlignment(Pos.CENTER_LEFT);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        }

        /**
         * Shows the progress of the budget in this row, or nothing for an empty row.
         *
         * @param budget the budget in this row
         * @param empty  true if the row has no budget
         */
        @Override
        protected void updateItem(Budget budget, boolean empty) {
            super.updateItem(budget, empty);
            if (empty || budget == null) {
                setGraphic(null);
                return;
            }
            BigDecimal spent = spent(budget);
            double used = BudgetStatus.fractionUsed(spent, budget.getBudgetAmount());
            bar.setProgress(Math.min(used, 1.0));
            percent.setText(Math.round(used * 100) + "%");
            setStatusClass(bar, BudgetStatus.of(spent, budget.getBudgetAmount()));
            setGraphic(box);
        }
    }

    /**
     * Table cell showing the budget's status as a coloured label:
     * green "On track", yellow "Near limit" or red "Over budget".
     */
    private class StatusCell extends TableCell<Budget, Budget> {

        /** The coloured status label. */
        private final Label badge = new Label();

        /** Creates the cell. */
        StatusCell() {
            badge.getStyleClass().add("status-badge");
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        }

        /**
         * Shows the status of the budget in this row, or nothing for an empty row.
         *
         * @param budget the budget in this row
         * @param empty  true if the row has no budget
         */
        @Override
        protected void updateItem(Budget budget, boolean empty) {
            super.updateItem(budget, empty);
            if (empty || budget == null) {
                setGraphic(null);
                return;
            }
            BudgetStatus status = BudgetStatus.of(spent(budget), budget.getBudgetAmount());
            badge.setText(status.getLabel());
            setStatusClass(badge, status);
            setGraphic(badge);
        }
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Recalculates spending, reloads the table and selects a budget.
     *
     * @param selectId id of the budget to select afterwards, or null to select nothing
     */
    private void refreshTable(String selectId) {
        spentById.clear();
        try {
            for (Budget b : budgetList.getBudgets()) {
                spentById.put(b.getBudgetId(), budgetList.getSpent(b));
            }
        } catch (IOException | NumberFormatException e) {
            showError("Could not read your transactions: " + e.getMessage());
        }
        budgetsTable.getItems().setAll(budgetList.getBudgets());
        budgetsTable.refresh();

        budgetsTable.getSelectionModel().clearSelection();
        if (selectId != null) {
            for (Budget b : budgetsTable.getItems()) {
                if (b.getBudgetId().equals(selectId)) {
                    budgetsTable.getSelectionModel().select(b);
                    budgetsTable.scrollTo(b);
                    break;
                }
            }
        }
    }

    /**
     * Returns what was spent on a budget this period (calculated in {@link #refreshTable}).
     *
     * @param b the budget
     * @return the amount spent, 0 if unknown
     */
    private BigDecimal spent(Budget b) {
        return spentById.getOrDefault(b.getBudgetId(), BigDecimal.ZERO);
    }

    /**
     * Builds the "Days left" text for a budget, e.g. "12 days left" or "Ends today".
     *
     * @param b the budget
     * @return the days left in its current period
     */
    private static String daysLeftText(Budget b) {
        long days = b.getDaysLeft(LocalDate.now());
        return days <= 1 ? "Ends today" : days + " days left";
    }

    /**
     * Gives a node the style class for a status (and removes the other two).
     *
     * @param node   the progress bar or status label
     * @param status the status to show
     */
    private static void setStatusClass(Node node, BudgetStatus status) {
        node.getStyleClass().removeAll(STATUS_CLASSES);
        node.getStyleClass().add(STATUS_CLASSES[status.ordinal()]);
    }

    /**
     * Wraps text in a property for a table column.
     *
     * @param value the text to show
     * @return a property holding the text
     */
    private static SimpleStringProperty text(String value) {
        return new SimpleStringProperty(value);
    }

    /**
     * Formats an amount as money, e.g. "$1,200.00" or "-$10.25".
     *
     * @param amount the amount to format
     * @return the formatted amount
     */
    private static String money(BigDecimal amount) {
        return (amount.signum() < 0 ? "-$" : "$") + String.format("%,.2f", amount.abs());
    }

    /**
     * Turns "MONTHLY" into "Monthly" for display.
     *
     * @param value an upper-case word
     * @return the word with only its first letter in upper case
     */
    private static String capitalize(String value) {
        return value.isEmpty() ? value : value.charAt(0) + value.substring(1).toLowerCase();
    }
}
