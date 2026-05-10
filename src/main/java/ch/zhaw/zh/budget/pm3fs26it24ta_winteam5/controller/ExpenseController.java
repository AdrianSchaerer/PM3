package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.CategoryService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

/**
 * JavaFX controller for UC-02 "Ausgabe erfassen".
 *
 * <p>Allows a member or cashier to record a new expense transaction, optionally
 * linked to an approved budget plan. A table below the form shows all existing
 * expense transactions.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class ExpenseController implements Initializable, Cancellable {

    /** Text field for the expense amount. */
    @FXML private TextField amountField;

    /** Date picker pre-populated with today's date. */
    @FXML private DatePicker datePicker;

    /** Dropdown listing all active expense categories. */
    @FXML private ComboBox<String> categoryCombo;

    /** Read-only label showing the currently selected budget plan. */
    @FXML private Label projectLabel;

    /** Optional description / purpose of the expense. */
    @FXML private TextField descriptionField;

    /** Label displaying success or error feedback below the form. */
    @FXML private Label statusLabel;

    /** Table showing all recorded expense transactions. */
    @FXML private TableView<Transaction> transactionTable;

    /** Column showing the expense amount. */
    @FXML private TableColumn<Transaction, BigDecimal> amountColumn;

    /** Column showing the booking date. */
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;

    /** Column showing the expense category. */
    @FXML private TableColumn<Transaction, String> categoryColumn;

    /** Column showing the linked budget plan name. */
    @FXML private TableColumn<Transaction, String> projectColumn;

    /** Column showing the description entered by the user. */
    @FXML private TableColumn<Transaction, String> descriptionColumn;

    /** Date formatter for the table's date column. */
    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /** Placeholder member ID used until user authentication is fully wired. */
    private static final String PLACEHOLDER_MEMBER_ID = "guest";

    /** Display text shown in the project label when no plan is selected. */
    private static final String NO_PROJECT = "– kein Projekt –";

    /** Service used to persist and load transactions. */
    private final TransactionService transactionService;

    /** Service used to load active category names. */
    private final CategoryService categoryService;

    /** Service used to load approved budget plans. */
    private final BudgetPlanService budgetPlanService;

    /** Reference to the shell controller for navigation callbacks. */
    private MainController mainController;

    /** Maps display label to plan ID for the plan selection lookup. */
    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();

    /** Maps plan ID to display label for reverse lookup in the project column. */
    private final Map<String, String> planIdToDisplay = new LinkedHashMap<>();

    /** Callback invoked when the user cancels and returns to the dashboard. */
    private Runnable onCancel;

    /** ID of the budget plan pre-selected by the main controller. */
    private String selectedBudgetPlanId = "";

    /**
     * Creates the controller with its required service dependencies.
     *
     * @param transactionService service for saving and loading transactions
     * @param categoryService    service for loading active category names
     * @param budgetPlanService  service for loading approved budget plans
     */
    public ExpenseController(TransactionService transactionService,
                             CategoryService categoryService,
                             BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.categoryService = categoryService;
        this.budgetPlanService = budgetPlanService;
    }

    /**
     * Pre-selects a specific budget plan and updates the project label accordingly.
     *
     * @param planId ID of the plan to pre-select; {@code null} clears the selection
     */
    public void preselectPlan(String planId) {
        selectedBudgetPlanId = (planId == null) ? "" : planId.trim();
        updateProjectDisplay();
    }

    /**
     * Registers the callback to invoke when the user cancels the expense form.
     *
     * @param onCancel runnable called by the cancel button; must not be {@code null}
     */
    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    /**
     * Injects the main controller so this controller can trigger navigation.
     *
     * @param mainController the application shell controller
     */
    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    /**
     * Initialises category dropdown, project display, date picker, table columns,
     * and loads existing expense transactions.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeCategoryDropdown();
        initializeProjectDisplay();
        initializeDatePicker();
        initializeTableColumns();
        loadTransactions();
    }

    /** Validates the form, creates and saves an expense transaction, then resets the form. */
    @FXML
    private void onSaveClicked() {
        statusLabel.setText("");
        if (!validateInputs()) {
            return;
        }

        BigDecimal amount = parseAmount(amountField.getText().trim());
        LocalDate date = datePicker.getValue();
        String category = categoryCombo.getValue();
        String desc = descriptionField.getText().trim();

        String budgetPlanId = selectedBudgetPlanId;

        /*
        if (!validateBudget(budgetPlanId, category, amount)) {
            return;
        }*/

        Transaction transaction = new Transaction(amount, date, category, desc, PLACEHOLDER_MEMBER_ID, TransactionType.EXPENSE);
        transaction.setBudgetPlanId(budgetPlanId);

        transactionService.save(transaction);
        showSuccessMessage(String.format("Ausgabe von CHF %s (%s) wurde erfolgreich gespeichert.", formatCurrency(amount), category));
        resetForm();
        loadTransactions();
    }

    /** Invokes the cancel callback or resets the form if no callback was injected. */
    @FXML
    private void onCancelClicked() {
        if (onCancel != null) {
            onCancel.run();
        } else {
            resetForm();
            statusLabel.setText("");
            statusLabel.setStyle("");
        }
    }

    /**
     * Validates all form inputs and shows an error message for the first failing field.
     *
     * @return {@code true} if all inputs are valid, {@code false} otherwise
     */
    private boolean validateInputs() {
        String amountText = amountField.getText().trim().replace(",", ".");
        if (amountText.isEmpty()) {
            showErrorMessage("Bitte geben Sie einen Betrag ein (z.B. 25.50).");
            amountField.requestFocus();
            return false;
        }
        try {
            BigDecimal amount = new BigDecimal(amountText);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                showErrorMessage("Der Betrag muss grösser als 0 sein.");
                amountField.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            showErrorMessage("Ungültiger Betrag \"" + amountText + "\". Bitte eine Zahl eingeben (z.B. 25.50).");
            amountField.requestFocus();
            return false;
        }
        if (datePicker.getValue() == null) {
            showErrorMessage("Bitte wählen Sie ein Datum aus.");
            datePicker.requestFocus();
            return false;
        }
        if (categoryCombo.getValue() == null || categoryCombo.getValue().isBlank()) {
            showErrorMessage("Bitte wählen Sie eine Kategorie aus der Liste.");
            categoryCombo.requestFocus();
            return false;
        }
        return true;
    }

    /**
     * Checks that the requested amount does not exceed the remaining budget for the
     * given category within the selected plan.
     *
     * @param budgetPlanId ID of the selected plan; empty or blank skips the check
     * @param category     expense category to validate against plan positions
     * @param amount       expense amount requested
     * @return {@code true} if the budget is not exceeded or no plan is selected
     */
    private boolean validateBudget(String budgetPlanId, String category, BigDecimal amount) {
        if (budgetPlanId == null || budgetPlanId.isBlank()) {
            return true;
        }

        BudgetPlan plan = budgetPlanService.loadById(budgetPlanId);
        if (plan == null) {
            return true;
        }

        BudgetPosition position = plan.getPositions().stream()
                .filter(p -> p.getCategory().equals(category))
                .findFirst()
                .orElse(null);

        if (position == null) {
            showErrorMessage("Die Kategorie «" + category + "» ist nicht im Budgetplan «"
                    + plan.getTitle() + "» vorgesehen. Bitte Kategorie oder Projekt anpassen.");
            categoryCombo.requestFocus();
            return false;
        }

        BigDecimal spent = transactionService.loadAllExpenses().stream()
                .filter(t -> budgetPlanId.equals(t.getBudgetPlanId()) && t.getCategory().equals(category))
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remaining = position.getTargetAmount().subtract(spent);
        if (amount.compareTo(remaining) > 0) {
            showErrorMessage(String.format(
                "Budget überschritten: Kategorie «%s» im Plan «%s» – verfügbar CHF %s, beantragt CHF %s.",
                category, plan.getTitle(), formatCurrency(remaining), formatCurrency(amount)));
            amountField.requestFocus();
            return false;
        }

        return true;
    }

    /** Populates the category combo with all active category names from the service. */
    private void initializeCategoryDropdown() {
        List<String> activeCategories = categoryService.loadActiveNames();
        categoryCombo.setItems(FXCollections.observableArrayList(activeCategories));
        categoryCombo.setPromptText("Kategorie wählen …");
    }

    /** Builds the plan lookup maps and updates the project label with the current selection. */
    private void initializeProjectDisplay() {
        planDisplayToId.clear();
        planIdToDisplay.clear();
        planDisplayToId.put(NO_PROJECT, "");
        planIdToDisplay.put("", NO_PROJECT);

        List<BudgetPlan> plans = budgetPlanService.loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .toList();
        for (BudgetPlan plan : plans) {
            String display = plan.getTitle();
            if (plan.getEvent() != null && !plan.getEvent().isBlank()) {
                display = plan.getTitle() + " – " + plan.getEvent();
            }
            planDisplayToId.put(display, plan.getId());
            planIdToDisplay.put(plan.getId(), display);
        }
        updateProjectDisplay();
    }

    /** Refreshes the project label to reflect the currently selected plan. */
    private void updateProjectDisplay() {
        String normalized = selectedBudgetPlanId == null ? "" : selectedBudgetPlanId.trim();
        selectedBudgetPlanId = normalized;
        String display = normalized.isBlank() ? NO_PROJECT : planIdToDisplay.getOrDefault(normalized, NO_PROJECT);
        if (projectLabel != null) {
            projectLabel.setText(display);
        }
    }

    /** Sets the date picker to today's date as a sensible default. */
    private void initializeDatePicker() {
        datePicker.setValue(LocalDate.now());
    }

    /** Configures value factories and cell factories for all transaction table columns. */
    private void initializeTableColumns() {
        amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));

        projectColumn.setCellValueFactory(data -> {
            String planId = data.getValue().getBudgetPlanId();
            String display = planId.isBlank() ? "-" : planIdToDisplay.getOrDefault(planId, "-");
            return new SimpleStringProperty(display);
        });

        amountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatCurrency(item));
            }
        });

        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DISPLAY_FORMAT));
            }
        });
    }

    /** Loads all expense transactions from the service and populates the table view. */
    private void loadTransactions() {
        List<Transaction> expenses = transactionService.loadAllExpenses();
        transactionTable.setItems(FXCollections.observableArrayList(expenses));
    }

    /** Clears all input fields and resets the form to its initial state. */
    private void resetForm() {
        amountField.clear();
        datePicker.setValue(LocalDate.now());
        categoryCombo.setValue(null);
        updateProjectDisplay();
        descriptionField.clear();
    }

    /**
     * Displays an error message in the status label.
     *
     * @param message error description to show
     */
    private void showErrorMessage(String message) {
        statusLabel.setText("⚠ " + message);
        statusLabel.setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold;");
    }

    /**
     * Displays a success message in the status label.
     *
     * @param message success description to show
     */
    private void showSuccessMessage(String message) {
        statusLabel.setText("✓ " + message);
        statusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
    }

    /**
     * Parses a raw text string (comma or dot decimal separator) into a {@link BigDecimal}.
     *
     * @param text raw amount string, already validated as non-empty and numeric
     * @return parsed amount
     */
    private BigDecimal parseAmount(String text) {
        return new BigDecimal(text.replace(",", "."));
    }

    /**
     * Formats a {@link BigDecimal} as a plain decimal string with two decimal places.
     *
     * @param amount value to format
     * @return formatted string, e.g. {@code "25.50"}
     */
    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }
}
