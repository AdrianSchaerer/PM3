package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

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
 * <p>Per UC-02 Schritt 4 wird die Ausgabe einem Event/Projekt (Budgetplan) zugeordnet.
 * Die Kategorien werden aus dem {@link CategoryService} geladen, die Projekte aus dem
 * {@link BudgetPlanService}. Die Verlinkung erfolgt über die {@code budgetPlanId}.</p>
 *
 * @author Team 5
 * @version 2.0
 * @since 25.04.2026
 */
public class ExpenseController implements Initializable, Cancellable {

    // -------------------------------------------------------------------------
    // FXML – Formular
    // -------------------------------------------------------------------------

    @FXML private TextField       amountField;
    @FXML private DatePicker      datePicker;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private ComboBox<String> projectCombo;
    @FXML private TextField       descriptionField;
    @FXML private Label           statusLabel;

    // -------------------------------------------------------------------------
    // FXML – Tabelle
    // -------------------------------------------------------------------------

    @FXML private TableView<Transaction>          transactionTable;
    @FXML private TableColumn<Transaction, Double> amountColumn;
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> projectColumn;
    @FXML private TableColumn<Transaction, String> descriptionColumn;

    // -------------------------------------------------------------------------
    // Konstanten
    // -------------------------------------------------------------------------

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String PLACEHOLDER_MEMBER_ID = "guest";
    private static final String NO_PROJECT = "– kein Projekt –";

    // -------------------------------------------------------------------------
    // Services & State
    // -------------------------------------------------------------------------

    private final TransactionService  transactionService;
    private final CategoryService     categoryService;
    private final BudgetPlanService   budgetPlanService;

    /** Planname → Plan-ID (für Verlinkung beim Speichern). */
    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();

    /** Plan-ID → Anzeigename (für Auflösung in der Tabelle). */
    private final Map<String, String> planIdToDisplay = new LinkedHashMap<>();

    private Runnable onCancel;

    // -------------------------------------------------------------------------
    // Konstruktor
    // -------------------------------------------------------------------------

    public ExpenseController(TransactionService transactionService,
                             CategoryService categoryService,
                             BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.categoryService    = categoryService;
        this.budgetPlanService  = budgetPlanService;
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    // -------------------------------------------------------------------------
    // Initialisierung
    // -------------------------------------------------------------------------

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeCategoryDropdown();
        initializeProjectDropdown();
        initializeDatePicker();
        initializeTableColumns();
        loadTransactions();
    }

    // -------------------------------------------------------------------------
    // FXML-Handler
    // -------------------------------------------------------------------------

    @FXML
    private void onSaveClicked() {
        statusLabel.setText("");
        if (!validateInputs()) return;

        double amount    = parseAmount(amountField.getText().trim());
        LocalDate date   = datePicker.getValue();
        String category  = categoryCombo.getValue();
        String desc      = descriptionField.getText().trim();

        String selectedProject = projectCombo.getValue();
        String budgetPlanId = "";
        if (selectedProject != null && !selectedProject.equals(NO_PROJECT)) {
            budgetPlanId = planDisplayToId.getOrDefault(selectedProject, "");
        }

        if (!validateBudget(budgetPlanId, category, amount)) return;

        Transaction transaction = new Transaction(
                amount, date, category, desc, PLACEHOLDER_MEMBER_ID, TransactionType.EXPENSE);
        transaction.setBudgetPlanId(budgetPlanId);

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

    // -------------------------------------------------------------------------
    // Validierung
    // -------------------------------------------------------------------------

    private boolean validateInputs() {
        String amountText = amountField.getText().trim().replace(",", ".");
        if (amountText.isEmpty()) {
            showErrorMessage("Bitte geben Sie einen Betrag ein (z.B. 25.50).");
            amountField.requestFocus();
            return false;
        }
        try {
            double amount = Double.parseDouble(amountText);
            if (amount <= 0) {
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
     * Prüft, ob die Ausgabe im gewählten Budgetplan gedeckt ist (UC-02 Schritt 5).
     *
     * <p>Zwei Fehlerquellen:</p>
     * <ol>
     *   <li>Die Kategorie existiert nicht als Position im Budgetplan.</li>
     *   <li>Das verbleibende Budget für diese Kategorie reicht nicht aus.</li>
     * </ol>
     *
     * @return {@code true} wenn gedeckt oder kein Plan gewählt; {@code false} bei Verletzung
     */
    private boolean validateBudget(String budgetPlanId, String category, double amount) {
        if (budgetPlanId == null || budgetPlanId.isBlank()) return true;

        BudgetPlan plan = budgetPlanService.loadById(budgetPlanId);
        if (plan == null) return true;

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

        double spent = transactionService.loadAllExpenses().stream()
                .filter(t -> budgetPlanId.equals(t.getBudgetPlanId())
                        && t.getCategory().equals(category))
                .mapToDouble(Transaction::getAmount)
                .sum();

        double remaining = position.getTargetAmount() - spent;

        if (amount > remaining) {
            showErrorMessage(String.format(
                    "Budget überschritten: Kategorie «%s» im Plan «%s» – "
                    + "verfügbar CHF %.2f, beantragt CHF %.2f.",
                    category, plan.getTitle(), remaining, amount));
            amountField.requestFocus();
            return false;
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // UI-Hilfsmethoden
    // -------------------------------------------------------------------------

    private void initializeCategoryDropdown() {
        List<String> activeCategories = categoryService.loadActiveNames();
        categoryCombo.setItems(FXCollections.observableArrayList(activeCategories));
        categoryCombo.setPromptText("Kategorie wählen …");
    }

    private void initializeProjectDropdown() {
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

        projectCombo.setItems(FXCollections.observableArrayList(planDisplayToId.keySet()));
        projectCombo.setValue(NO_PROJECT);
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
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("CHF %.2f", item));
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
        projectCombo.setValue(NO_PROJECT);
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
