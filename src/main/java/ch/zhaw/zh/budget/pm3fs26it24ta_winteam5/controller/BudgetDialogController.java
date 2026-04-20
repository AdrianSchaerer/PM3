package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlanSubmission;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.CategoryService;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

/**
 * Controller for the modal budget submission dialog.
 * Creates dynamic rows for each active category.
 */
public class BudgetDialogController {

    @FXML private TextField planNameField;
    @FXML private DatePicker startDateField;
    @FXML private DatePicker endDateField;
    @FXML private TextArea noteArea;
    @FXML private GridPane categoriesGridPane;
    @FXML private Label statusLabel;
    @FXML private Label totalBudgetLabel;

    private final BudgetPlanService budgetPlanService;
    private final CategoryService categoryService;
    private final Map<String, TextField> categoryFields = new LinkedHashMap<>();

    public BudgetDialogController(BudgetPlanService budgetPlanService, CategoryService categoryService) {
        this.budgetPlanService = budgetPlanService;
        this.categoryService = categoryService;
    }

    @FXML
    public void initialize() {
        // Load active categories and create text fields
        List<String> categoryNames = categoryService.loadActiveNames();
        int rowIndex = 0;
        for (String categoryName : categoryNames) {
            Label label = new Label(categoryName);
            label.getStyleClass().add("form-label");
            TextField field = new TextField();
            field.setPromptText("0.00");
            Label currencyLabel = new Label("CHF");
            currencyLabel.getStyleClass().add("currency-suffix-label");

            // Add listener for live total update
            field.textProperty().addListener((obs, oldVal, newVal) -> updateTotalLabel());

            categoriesGridPane.add(label, 0, rowIndex);
            categoriesGridPane.add(field, 1, rowIndex);
            categoriesGridPane.add(currencyLabel, 2, rowIndex);

            categoryFields.put(categoryName, field);
            rowIndex++;
        }

        // Load active plan data
        BudgetPlanSubmission plan = budgetPlanService.getActivePlan();
        planNameField.setText(plan.planName());
        startDateField.setValue(plan.startDate() != null ? plan.startDate() : LocalDate.now());
        endDateField.setValue(plan.endDate() != null ? plan.endDate() : LocalDate.now().plusMonths(1));
        noteArea.setText(plan.note());

        // Fill in existing allocations
        if (plan.allocations() != null) {
            for (Map.Entry<String, Double> entry : plan.allocations().entrySet()) {
                TextField field = categoryFields.get(entry.getKey());
                if (field != null) {
                    field.setText(formatAmount(entry.getValue()));
                }
            }
        }

        updateTotalLabel();
    }

    @FXML
    private void onSaveClicked() {
        try {
            LocalDate startDate = startDateField.getValue();
            LocalDate endDate = endDateField.getValue();

            if (startDate == null) {
                throw new IllegalArgumentException("Bitte ein Startdatum eingeben.");
            }
            if (endDate == null) {
                throw new IllegalArgumentException("Bitte ein Enddatum eingeben.");
            }
            if (startDate.isAfter(endDate)) {
                throw new IllegalArgumentException("Das Startdatum muss vor oder gleich dem Enddatum sein.");
            }

            String planName = planNameField.getText().trim();
            if (planName.isBlank()) {
                throw new IllegalArgumentException("Bitte einen Budgetnamen eingeben.");
            }

            Map<String, Double> allocations = readAllocations();

            BudgetPlanSubmission submission = new BudgetPlanSubmission(
                    planName,
                    startDate,
                    endDate,
                    noteArea.getText(),
                    LocalDateTime.now(),
                    allocations);

            budgetPlanService.submitBudgetPlan(submission);
            showSuccess("Budgetplan wurde eingereicht und ist nun als offener Antrag markiert.");
            closeWindow();
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    @FXML
    private void onCancelClicked() {
        closeWindow();
    }

    private Map<String, Double> readAllocations() {
        Map<String, Double> allocations = new LinkedHashMap<>();
        for (Map.Entry<String, TextField> entry : categoryFields.entrySet()) {
            double amount = parseAmount(entry.getValue().getText(), entry.getKey());
            allocations.put(entry.getKey(), amount);
        }
        return allocations;
    }

    private double parseAmount(String value, String categoryName) {
        String normalized = value == null ? "" : value.trim().replace(',', '.');
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("Bitte einen Betrag für " + categoryName + " eingeben.");
        }
        try {
            double amount = Double.parseDouble(normalized);
            if (amount < 0.0) {
                throw new IllegalArgumentException("Beträge für " + categoryName + " dürfen nicht negativ sein.");
            }
            return amount;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Ungültiger Betrag bei " + categoryName + ": " + value);
        }
    }

    private String formatAmount(double amount) {
        return String.format("%.2f", amount);
    }

    private void updateTotalLabel() {
        double total = 0.0;
        for (TextField field : categoryFields.values()) {
            String text = field.getText();
            String normalized = text == null ? "" : text.trim().replace(',', '.');
            if (normalized.isBlank()) {
                continue;
            }
            try {
                total += Double.parseDouble(normalized);
            } catch (NumberFormatException ignored) {
                // keep total stable while user is typing invalid input
            }
        }
        totalBudgetLabel.setText(String.format("Gesamtbudget: CHF %.2f", total));
    }

    private void showError(String message) {
        statusLabel.setText(message);
        statusLabel.getStyleClass().removeAll("status-success");
        if (!statusLabel.getStyleClass().contains("status-error")) {
            statusLabel.getStyleClass().add("status-error");
        }
    }

    private void showSuccess(String message) {
        statusLabel.setText(message);
        statusLabel.getStyleClass().removeAll("status-error");
        if (!statusLabel.getStyleClass().contains("status-success")) {
            statusLabel.getStyleClass().add("status-success");
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) planNameField.getScene().getWindow();
        stage.close();
    }
}

