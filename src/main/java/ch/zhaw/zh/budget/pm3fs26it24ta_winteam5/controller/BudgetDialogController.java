package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlanSubmission;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.CategoryService;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;

/**
 * Modal dialog controller for submitting a new budget plan (quick-submit flow).
 *
 * <p>Shown when the cashier clicks the budget button on the dashboard. Each
 * active category receives an amount field; only categories with an amount
 * greater than zero are included in the resulting {@link BudgetPlanSubmission}.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class BudgetDialogController implements Initializable {

    /** Text field for the budget plan title. */
    @FXML private TextField planNameField;

    /** Date picker for the first day of the budget period. */
    @FXML private DatePicker startDateField;

    /** Date picker for the last day of the budget period. */
    @FXML private DatePicker endDateField;

    /** Optional free-text note from the submitter. */
    @FXML private TextArea noteArea;

    /** Label displaying the running total of all entered category amounts. */
    @FXML private Label totalBudgetLabel;

    /** Grid pane that is populated dynamically with one row per active category. */
    @FXML private GridPane categoriesGridPane;

    /** Label for inline status feedback (currently unused; errors shown via Alert). */
    @FXML private Label statusLabel;

    /** Service used to persist the submitted budget plan. */
    private final BudgetPlanService budgetPlanService;

    /** Service used to load active categories for the grid pane rows. */
    private final CategoryService categoryService;

    /** Maps each category name to its corresponding amount text field. */
    private final Map<String, TextField> categoryAmountFields = new LinkedHashMap<>();

    /**
     * Creates the dialog controller with its required service dependencies.
     *
     * @param budgetPlanService service for submitting the assembled plan
     * @param categoryService   service for loading active category names
     */
    public BudgetDialogController(BudgetPlanService budgetPlanService, CategoryService categoryService) {
        this.budgetPlanService = budgetPlanService;
        this.categoryService = categoryService;
    }

    /**
     * Sets default date range and populates the category rows.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (startDateField != null) {
            startDateField.setValue(LocalDate.now().withDayOfMonth(1));
        }
        if (endDateField != null) {
            endDateField.setValue(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()));
        }
        buildCategoryRows();
        updateTotalLabel();
    }

    /**
     * Dynamically builds one grid row per active category, each with a
     * numeric text field capped at two decimal places.
     */
    private void buildCategoryRows() {
        if (categoriesGridPane == null) {
            return;
        }

        categoriesGridPane.getChildren().clear();
        categoryAmountFields.clear();

        List<String> categories = categoryService.loadActiveNames();
        int row = 0;
        for (String category : categories) {
            Label categoryLabel = new Label(category);
            categoryLabel.getStyleClass().add("form-label");

            TextField amountField = new TextField();
            amountField.setPromptText("0.00");
            amountField.setTextFormatter(new TextFormatter<>(change -> {
                String text = change.getControlNewText();
                return text.matches("[0-9]*([.,][0-9]{0,2})?") || text.isEmpty() ? change : null;
            }));
            amountField.textProperty().addListener((ChangeListener<String>) (obs, oldValue, newValue) -> updateTotalLabel());

            Label currencyLabel = new Label("CHF");
            currencyLabel.getStyleClass().add("form-label");

            categoriesGridPane.add(categoryLabel, 0, row);
            categoriesGridPane.add(amountField, 1, row);
            categoriesGridPane.add(currencyLabel, 2, row);
            GridPane.setHgrow(amountField, Priority.ALWAYS);

            categoryAmountFields.put(category, amountField);
            row++;
        }
    }

    /** Recomputes and displays the sum of all category amounts in {@code totalBudgetLabel}. */
    private void updateTotalLabel() {
        if (totalBudgetLabel == null) {
            return;
        }

        BigDecimal total = categoryAmountFields.values().stream()
                .map(TextInputControl::getText)
            .map(this::parseAmountOrZero)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalBudgetLabel.setText("Gesamtbudget: CHF " + formatCurrency(total));
    }

    /** Validates inputs, builds a {@link BudgetPlanSubmission}, and persists it. */
    @FXML
    private void onSaveClicked() {
        statusLabel.setText("");

        String planName = planNameField != null ? planNameField.getText().trim() : "";
        LocalDate startDate = startDateField != null ? startDateField.getValue() : null;
        LocalDate endDate = endDateField != null ? endDateField.getValue() : null;

        if (planName.isBlank()) {
            showError("Bitte einen Budgetnamen angeben.");
            return;
        }
        if (startDate == null || endDate == null) {
            showError("Bitte den Zeitraum vollständig angeben.");
            return;
        }
        if (endDate.isBefore(startDate)) {
            showError("Das Enddatum muss nach dem Startdatum liegen.");
            return;
        }

        Map<String, BigDecimal> allocations = new LinkedHashMap<>();
        for (Map.Entry<String, TextField> entry : categoryAmountFields.entrySet()) {
            BigDecimal amount = parseAmountOrZero(entry.getValue().getText());
            if (amount.compareTo(BigDecimal.ZERO) > 0) {
                allocations.put(entry.getKey(), amount);
            }
        }

        if (allocations.isEmpty()) {
            showError("Bitte mindestens eine Kategorie mit einem Betrag erfassen.");
            return;
        }

        BudgetPlanSubmission submission = new BudgetPlanSubmission(
                planName,
                startDate,
                endDate,
                noteArea != null ? noteArea.getText() : "",
                java.time.LocalDateTime.now(),
                allocations
        );

        budgetPlanService.submitBudgetPlan(submission);
        closeDialog();
    }

    /** Closes the dialog without saving any changes. */
    @FXML
    private void onCancelClicked() {
        closeDialog();
    }

    /**
     * Parses a text field value as a {@link BigDecimal}.
     *
     * @param value text to parse; {@code null} or blank returns zero
     * @return parsed amount, or {@link BigDecimal#ZERO} on parse failure
     */
    private BigDecimal parseAmountOrZero(String value) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.replace(',', '.'));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /**
     * Formats a {@link BigDecimal} as a plain decimal string with two decimal places.
     *
     * @param amount value to format
     * @return formatted string, e.g. {@code "1250.00"}
     */
    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Shows an error alert dialog with the given message.
     *
     * @param message error description to display
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Budget einreichen");
        alert.setHeaderText("Eingabe fehlerhaft");
        alert.setContentText(message);
        alert.showAndWait();
    }

    /** Clears the status label and closes the dialog stage. */
    private void closeDialog() {
        if (statusLabel != null) {
            statusLabel.setText("");
        }
        if (planNameField != null && planNameField.getScene() != null) {
            Scene scene = planNameField.getScene();
            if (scene.getWindow() instanceof Stage stage) {
                stage.close();
            }
        }
    }
}

