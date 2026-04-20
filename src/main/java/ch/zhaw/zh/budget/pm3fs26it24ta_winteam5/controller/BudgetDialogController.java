package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlanSubmission;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.beans.value.ChangeListener;

/**
 * Controller for the modal budget submission dialog.
 */
public class BudgetDialogController {

    private static final DateTimeFormatter PERIOD_FORMAT = DateTimeFormatter.ofPattern("MM/yyyy");

    @FXML private TextField planNameField;
    @FXML private TextField periodField;
    @FXML private TextArea noteArea;
    @FXML private TextField eventsField;
    @FXML private TextField materialField;
    @FXML private TextField marketingField;
    @FXML private TextField verpflegungField;
    @FXML private TextField sonstigesField;
    @FXML private Label statusLabel;
    @FXML private Label totalBudgetLabel;

    private final BudgetPlanService budgetPlanService;

    public BudgetDialogController(BudgetPlanService budgetPlanService) {
        this.budgetPlanService = budgetPlanService;
    }

    @FXML
    public void initialize() {
        BudgetPlanSubmission plan = budgetPlanService.getActivePlan();
        planNameField.setText(plan.planName());
        periodField.setText(plan.period().isBlank() ? LocalDateTime.now().format(PERIOD_FORMAT) : plan.period());
        noteArea.setText(plan.note());

        Map<String, TextField> fields = getCategoryFields();
        for (Map.Entry<String, TextField> entry : fields.entrySet()) {
            double amount = plan.allocations().getOrDefault(entry.getKey(), 0.0);
            entry.getValue().setText(formatAmount(amount));
        }

        ChangeListener<String> listener = (obs, oldValue, newValue) -> updateTotalLabel();
        for (TextField field : fields.values()) {
            field.textProperty().addListener(listener);
        }

        updateTotalLabel();
    }

    @FXML
    private void onSaveClicked() {
        try {
            Map<String, Double> allocations = readAllocations();
            BudgetPlanSubmission submission = new BudgetPlanSubmission(
                    planNameField.getText(),
                    periodField.getText(),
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
        allocations.put("Events", parseAmount(eventsField.getText(), "Events"));
        allocations.put("Material", parseAmount(materialField.getText(), "Material"));
        allocations.put("Marketing", parseAmount(marketingField.getText(), "Marketing"));
        allocations.put("Verpflegung", parseAmount(verpflegungField.getText(), "Verpflegung"));
        allocations.put("Sonstiges", parseAmount(sonstigesField.getText(), "Sonstiges"));
        return allocations;
    }

    private Map<String, TextField> getCategoryFields() {
        Map<String, TextField> fields = new LinkedHashMap<>();
        fields.put("Events", eventsField);
        fields.put("Material", materialField);
        fields.put("Marketing", marketingField);
        fields.put("Verpflegung", verpflegungField);
        fields.put("Sonstiges", sonstigesField);
        return fields;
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
        double total = readCurrentFieldValues();
        totalBudgetLabel.setText(String.format("Gesamtbudget: CHF %.2f", total));
    }

    private double readCurrentFieldValues() {
        double total = 0.0;
        for (TextField field : List.of(eventsField, materialField, marketingField, verpflegungField, sonstigesField)) {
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
        return total;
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


