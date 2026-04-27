package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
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
 * <p>Connects the view ({@code expense-view.fxml}) with the service layer
 * ({@link TransactionService}). Responsible for:</p>
 * <ul>
 *   <li>Initializing UI elements (dropdown, DatePicker default, table)</li>
 *   <li>Input validation with constructive German error messages</li>
 *   <li>Calling the service to save and load expenses</li>
 *   <li>Success message and form reset after saving</li>
 * </ul>
 *
 * <p><strong>Note:</strong> The field {@code memberId} is set to the
 * placeholder {@code "guest"} until UC-01 (Login) is implemented.</p>
 * 
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 09.03.2026
 */
public class ExpenseController implements Initializable, Cancellable {

    // -------------------------------------------------------------------------
    // FXML fields (form)
    // -------------------------------------------------------------------------

    /** Input field for the amount in CHF. */
    @FXML private TextField amountField;

    /** Date picker (default: today). */
    @FXML private DatePicker datePicker;

    /** Dropdown for predefined categories. */
    @FXML private ComboBox<String> categoryCombo;

    /** Optional free-text description field. */
    @FXML private TextField descriptionField;

    /** Label for status and error messages. */
    @FXML private Label statusLabel;

    // -------------------------------------------------------------------------
    // FXML fields (table)
    // -------------------------------------------------------------------------

    /** Table showing previous expenses. */
    @FXML private TableView<Transaction> transactionTable;

    /** Column: Amount (formatted as CHF). */
    @FXML private TableColumn<Transaction, Double> amountColumn;

    /** Column: Date (formatted as DD.MM.YYYY). */
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;

    /** Column: Category. */
    @FXML private TableColumn<Transaction, String> categoryColumn;

    /** Column: Description. */
    @FXML private TableColumn<Transaction, String> descriptionColumn;

    // -------------------------------------------------------------------------
    // Constants
    // -------------------------------------------------------------------------

    /** Predefined expense categories. */
    private static final List<String> CATEGORIES = List.of(
            "Events", "Material", "Marketing", "Verpflegung", "Sonstiges"
    );

    /** Date format for the table display. */
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /** Placeholder for the member ID until UC-01 is implemented. */
    private static final String PLACEHOLDER_MEMBER_ID = "guest";

    // -------------------------------------------------------------------------
    // Service
    // -------------------------------------------------------------------------

    private final TransactionService transactionService;
    private final BudgetPlanService  budgetPlanService;

    private Runnable onCancel;

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    /**
     * Constructor for dependency injection.
     *
     * @param transactionService the service to handle transaction persistence
     * @param budgetPlanService  the service to handle budget monitoring
     */
    public ExpenseController(TransactionService transactionService, BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService = budgetPlanService;
    }

    // -------------------------------------------------------------------------
    // Initialization
    // -------------------------------------------------------------------------

    /**
     * Called by JavaFX after the FXML is loaded.
     * Sets default values and configures the table.
     *
     * @param location  URL of the FXML resource (not used)
     * @param resources ResourceBundle for localization (not used)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeCategoryDropdown();
        initializeDatePicker();
        initializeTableColumns();
        loadTransactions();
    }

    // -------------------------------------------------------------------------
    // Event handlers (FXML actions)
    // -------------------------------------------------------------------------

    /**
     * Called when the user clicks "Speichern".
     *
     * <p>Validates inputs, creates a new {@link Transaction},
     * saves it via the service, shows a success message, and resets the form.</p>
     */
    @FXML
    private void onSaveClicked() {
        statusLabel.setText("");

        if (!validateInputs()) {
            return;
        }

        double amount = parseAmount(amountField.getText().trim());
        LocalDate date = datePicker.getValue();
        String category = categoryCombo.getValue();
        String description = descriptionField.getText().trim();

        // Check if budget is reached or exceeded
        budgetPlanService.checkBudgetThreshold(category, amount).ifPresent(message -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Budget-Warnung");
            alert.setHeaderText("Budgetlimit erreicht");
            alert.setContentText(message);
            alert.showAndWait();
        });

        Transaction transaction = new Transaction(
                amount, date, category, description,
                PLACEHOLDER_MEMBER_ID, TransactionType.EXPENSE
        );

        transactionService.save(transaction);

        showSuccessMessage(String.format(
                "Ausgabe von CHF %.2f (%s) wurde erfolgreich gespeichert.", amount, category));
        resetForm();
        loadTransactions();
    }

    /**
     * Called when the user clicks "Abbrechen".
     * Resets the form and status message without saving.
     */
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

    // -------------------------------------------------------------------------
    // Validation
    // -------------------------------------------------------------------------

    /**
     * Checks all required fields and shows a constructive message on error.
     *
     * @return {@code true} if all inputs are valid; {@code false} otherwise
     */
    private boolean validateInputs() {
        // --- Amount ---
        String amountText = amountField.getText().trim().replace(",", ".");
        if (amountText.isEmpty()) {
            showErrorMessage("Bitte geben Sie einen Betrag ein (z.B. 25.50).");
            amountField.requestFocus();
            return false;
        }
        try {
            double amount = Double.parseDouble(amountText);
            if (amount <= 0) {
                showErrorMessage("Der Betrag muss grösser als 0 sein. Bitte korrigieren Sie den Wert.");
                amountField.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            showErrorMessage(
                    "Ungültiger Betrag \"" + amountText + "\". "
                    + "Bitte geben Sie eine Zahl ein (z.B. 25.50 oder 100).");
            amountField.requestFocus();
            return false;
        }

        // --- Date ---
        if (datePicker.getValue() == null) {
            showErrorMessage("Bitte wählen Sie ein Datum aus.");
            datePicker.requestFocus();
            return false;
        }

        // --- Category ---
        if (categoryCombo.getValue() == null || categoryCombo.getValue().isBlank()) {
            showErrorMessage("Bitte wählen Sie eine Kategorie aus der Liste.");
            categoryCombo.requestFocus();
            return false;
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Helper methods – UI
    // -------------------------------------------------------------------------

    /** Populates the category dropdown with the predefined values. */
    private void initializeCategoryDropdown() {
        categoryCombo.setItems(FXCollections.observableArrayList(CATEGORIES));
        categoryCombo.setPromptText("Kategorie wählen …");
    }

    /** Sets the DatePicker to today's date as the default value. */
    private void initializeDatePicker() {
        datePicker.setValue(LocalDate.now());
    }

    /** Configures the columns of the expense table (PropertyValueFactory + CellFactory). */
    private void initializeTableColumns() {
        amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));

        // Amount formatted as CHF
        amountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("CHF %.2f", item));
            }
        });

        // Date in Swiss format DD.MM.YYYY
        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DISPLAY_FORMAT));
            }
        });
    }

    /** Loads all expenses from the service and displays them in the table. */
    private void loadTransactions() {
        List<Transaction> expenses = transactionService.loadAllExpenses();
        transactionTable.setItems(FXCollections.observableArrayList(expenses));
    }

    /** Resets all form fields to their default values. */
    private void resetForm() {
        amountField.clear();
        datePicker.setValue(LocalDate.now());
        categoryCombo.setValue(null);
        descriptionField.clear();
    }

    /**
     * Shows a red error message in the status label.
     *
     * @param message the error message to display
     */
    private void showErrorMessage(String message) {
        statusLabel.setText("⚠ " + message);
        statusLabel.setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold;");
    }

    /**
     * Shows a green success message in the status label.
     *
     * @param message the success message to display
     */
    private void showSuccessMessage(String message) {
        statusLabel.setText("✓ " + message);
        statusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
    }

    /**
     * Parses the amount text, replacing comma with period (Swiss input format).
     *
     * @param text raw text from the input field
     * @return parsed amount as {@code double}
     */
    private double parseAmount(String text) {
        return Double.parseDouble(text.replace(",", "."));
    }
}
