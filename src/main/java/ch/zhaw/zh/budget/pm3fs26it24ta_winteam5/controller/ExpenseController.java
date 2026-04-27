package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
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
import javafx.util.StringConverter;

/**
 * JavaFX controller for UC-02 "Ausgabe erfassen".
 */
public class ExpenseController implements Initializable, Cancellable {

    @FXML private TextField amountField;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private ComboBox<BudgetPlan> projectCombo;
    @FXML private TextField descriptionField;
    @FXML private Label statusLabel;

    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, Double> amountColumn;
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> descriptionColumn;

    private static final List<String> CATEGORIES = List.of(
            "Events", "Material", "Marketing", "Verpflegung", "Sonstiges"
    );

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String PLACEHOLDER_MEMBER_ID = "guest";

    private final TransactionService transactionService;
    private final BudgetPlanService  budgetPlanService;
    private Runnable onCancel;

    public ExpenseController(TransactionService transactionService, BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService = budgetPlanService;
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeCategoryDropdown();
        initializeProjectDropdown();
        initializeDatePicker();
        initializeTableColumns();
        loadTransactions();
    }

    @FXML
    private void onSaveClicked() {
        statusLabel.setText("");

        if (!validateInputs()) {
            return;
        }

        double amount = parseAmount(amountField.getText().trim());
        LocalDate date = datePicker.getValue();
        String category = categoryCombo.getValue();
        BudgetPlan selectedPlan = projectCombo.getValue();
        String description = descriptionField.getText().trim();

        // Check if budget is reached or exceeded
        budgetPlanService.checkBudgetThreshold(selectedPlan.getId(), category, amount).ifPresent(message -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Budget-Warnung");
            alert.setHeaderText("Budgetlimit erreicht");
            alert.setContentText(message);
            alert.showAndWait();
        });

        Transaction transaction = new Transaction(
                amount, date, category, description,
                PLACEHOLDER_MEMBER_ID, TransactionType.EXPENSE, selectedPlan.getId()
        );

        transactionService.save(transaction);

        showSuccessMessage(String.format(
                "Ausgabe von CHF %.2f (%s) wurde erfolgreich gespeichert.", amount, category));
        resetForm();
        loadTransactions();
    }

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

    private boolean validateInputs() {
        String amountText = amountField.getText().trim().replace(",", ".");
        if (amountText.isEmpty()) {
            showErrorMessage("Bitte geben Sie einen Betrag ein.");
            return false;
        }
        try {
            if (Double.parseDouble(amountText) <= 0) {
                showErrorMessage("Der Betrag muss grösser als 0 sein.");
                return false;
            }
        } catch (NumberFormatException e) {
            showErrorMessage("Ungültiger Betrag.");
            return false;
        }

        if (datePicker.getValue() == null) {
            showErrorMessage("Bitte wählen Sie ein Datum aus.");
            return false;
        }

        if (categoryCombo.getValue() == null) {
            showErrorMessage("Bitte wählen Sie eine Kategorie aus.");
            return false;
        }

        if (projectCombo.getValue() == null) {
            showErrorMessage("Bitte wählen Sie ein Projekt (Budgetplan) aus.");
            return false;
        }

        return true;
    }

    private void initializeCategoryDropdown() {
        categoryCombo.setItems(FXCollections.observableArrayList(CATEGORIES));
    }

    private void initializeProjectDropdown() {
        List<BudgetPlan> approvedPlans = budgetPlanService.loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .toList();
        projectCombo.setItems(FXCollections.observableArrayList(approvedPlans));
        
        projectCombo.setConverter(new StringConverter<>() {
            @Override public String toString(BudgetPlan p) { return p == null ? "" : p.getTitle(); }
            @Override public BudgetPlan fromString(String string) { return null; }
        });
    }

    private void initializeDatePicker() {
        datePicker.setValue(LocalDate.now());
    }

    private void initializeTableColumns() {
        amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));

        amountColumn.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("CHF %.2f", item));
            }
        });

        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DISPLAY_FORMAT));
            }
        });
    }

    private void loadTransactions() {
        List<Transaction> expenses = transactionService.loadAllExpenses();
        transactionTable.setItems(FXCollections.observableArrayList(expenses));
    }

    private void resetForm() {
        amountField.clear();
        datePicker.setValue(LocalDate.now());
        categoryCombo.setValue(null);
        projectCombo.setValue(null);
        descriptionField.clear();
    }

    private void showErrorMessage(String message) {
        statusLabel.setText("⚠ " + message);
        statusLabel.setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold;");
    }

    private void showSuccessMessage(String message) {
        statusLabel.setText("✓ " + message);
        statusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
    }

    private double parseAmount(String text) {
        return Double.parseDouble(text.replace(",", "."));
    }
}
