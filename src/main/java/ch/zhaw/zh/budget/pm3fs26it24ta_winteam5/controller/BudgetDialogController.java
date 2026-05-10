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
 * Modal dialog for submitting a new budget plan.
 */
public class BudgetDialogController implements Initializable {

    @FXML private TextField planNameField;
    @FXML private DatePicker startDateField;
    @FXML private DatePicker endDateField;
    @FXML private TextArea noteArea;
    @FXML private Label totalBudgetLabel;
    @FXML private GridPane categoriesGridPane;
    @FXML private Label statusLabel;

    private final BudgetPlanService budgetPlanService;
    private final CategoryService categoryService;
    private final Map<String, TextField> categoryAmountFields = new LinkedHashMap<>();

    public BudgetDialogController(BudgetPlanService budgetPlanService, CategoryService categoryService) {
        this.budgetPlanService = budgetPlanService;
        this.categoryService = categoryService;
    }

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

    @FXML
    private void onCancelClicked() {
        closeDialog();
    }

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

    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Budget einreichen");
        alert.setHeaderText("Eingabe fehlerhaft");
        alert.setContentText(message);
        alert.showAndWait();
    }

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

