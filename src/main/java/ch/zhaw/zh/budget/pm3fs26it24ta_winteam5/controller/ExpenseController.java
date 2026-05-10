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
 */
public class ExpenseController implements Initializable, Cancellable {

    @FXML private TextField amountField;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private Label projectLabel;
    @FXML private TextField descriptionField;
    @FXML private Label statusLabel;

    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, BigDecimal> amountColumn;
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> projectColumn;
    @FXML private TableColumn<Transaction, String> descriptionColumn;

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String PLACEHOLDER_MEMBER_ID = "guest";
    private static final String NO_PROJECT = "– kein Projekt –";

    private final TransactionService transactionService;
    private final CategoryService categoryService;
    private final BudgetPlanService budgetPlanService;
    private MainController mainController;

    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();
    private final Map<String, String> planIdToDisplay = new LinkedHashMap<>();

    private Runnable onCancel;
    private String selectedBudgetPlanId = "";

    public ExpenseController(TransactionService transactionService,
                             CategoryService categoryService,
                             BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.categoryService = categoryService;
        this.budgetPlanService = budgetPlanService;
    }

    public void preselectPlan(String planId) {
        selectedBudgetPlanId = (planId == null) ? "" : planId.trim();
        updateProjectDisplay();
    }

    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeCategoryDropdown();
        initializeProjectDisplay();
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

    private void initializeCategoryDropdown() {
        List<String> activeCategories = categoryService.loadActiveNames();
        categoryCombo.setItems(FXCollections.observableArrayList(activeCategories));
        categoryCombo.setPromptText("Kategorie wählen …");
    }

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

    private void updateProjectDisplay() {
        String normalized = selectedBudgetPlanId == null ? "" : selectedBudgetPlanId.trim();
        selectedBudgetPlanId = normalized;
        String display = normalized.isBlank() ? NO_PROJECT : planIdToDisplay.getOrDefault(normalized, NO_PROJECT);
        if (projectLabel != null) {
            projectLabel.setText(display);
        }
    }

    private void initializeDatePicker() {
        datePicker.setValue(LocalDate.now());
    }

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

    private void loadTransactions() {
        List<Transaction> expenses = transactionService.loadAllExpenses();
        transactionTable.setItems(FXCollections.observableArrayList(expenses));
    }

    private void resetForm() {
        amountField.clear();
        datePicker.setValue(LocalDate.now());
        categoryCombo.setValue(null);
        updateProjectDisplay();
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

    private BigDecimal parseAmount(String text) {
        return new BigDecimal(text.replace(",", "."));
    }

    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }
}
