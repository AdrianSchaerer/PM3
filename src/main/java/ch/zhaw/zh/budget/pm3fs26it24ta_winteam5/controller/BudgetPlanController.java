package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.CategoryService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controller for UC-05: Budgetplan einreichen.
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class BudgetPlanController implements Cancellable, Initializable {

    @FXML private Label viewTitleLabel;
    @FXML private Button submitButton;
    @FXML private TextField titleField;
    @FXML private TextField eventField;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ComboBox<String> positionCategoryCombo;
    @FXML private TextField positionAmountField;
    @FXML private TableView<BudgetPosition> positionsTable;
    @FXML private TableColumn<BudgetPosition, String> posCategoryColumn;
    @FXML private TableColumn<BudgetPosition, BigDecimal> posAmountColumn;
    @FXML private TableColumn<BudgetPosition, Void> posRemoveColumn;
    @FXML private Label totalLabel;
    @FXML private Label statusLabel;

    private final BudgetPlanService budgetPlanService;
    private final CategoryService categoryService;
    private final ObservableList<BudgetPosition> positions = FXCollections.observableArrayList();
    private String currentUsername = "";
    private UserRole currentRole = UserRole.KASSIERER;
    private Runnable onCancel;

    public BudgetPlanController(BudgetPlanService budgetPlanService, CategoryService categoryService) {
        this.budgetPlanService = budgetPlanService;
        this.categoryService = categoryService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(LocalDate.now().plusMonths(1));
        initPositionsTable();
        positionsTable.setItems(positions);
        loadCategories();
        updateTotal();
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    public void setUserContext(String username, UserRole role) {
        this.currentUsername = username;
        this.currentRole = role;
    }

    @FXML
    private void onAddPosition() {
        String category = positionCategoryCombo.getValue();
        String amountText = positionAmountField.getText() == null ? "" : positionAmountField.getText().trim();

        if (category == null || category.isBlank()) {
            showError("Bitte eine Kategorie für die Position auswählen.");
            return;
        }
        if (amountText.isBlank()) {
            showError("Bitte einen Betrag für die Position eingeben.");
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText.replace(',', '.'));
        } catch (NumberFormatException e) {
            showError("Betrag ist ungültig. Bitte eine Zahl eingeben (z.B. 250.00).");
            return;
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            showError("Betrag muss grösser als 0 sein.");
            return;
        }

        positions.add(new BudgetPosition(category, amount));
        positionCategoryCombo.setValue(null);
        positionAmountField.clear();
        updateTotal();
        clearStatus();
    }

    @FXML
    private void onSubmitClicked() {
        String title = titleField.getText() == null ? "" : titleField.getText().trim();
        String event = eventField.getText() == null ? "" : eventField.getText().trim();
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();

        try {
            BudgetPlan plan = new BudgetPlan(title, event, start, end);
            plan.setPositions(List.copyOf(positions));
            budgetPlanService.submit(plan, currentUsername);
            showSuccess("Budgetplan wurde eingereicht. Präsident wurde benachrichtigt.");
            resetForm();
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void onCancelClicked() {
        if (onCancel != null) onCancel.run();
    }

    private void initPositionsTable() {
        posCategoryColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCategory()));

        posAmountColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getTargetAmount()));
        posAmountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatCurrency(item));
            }
        });

        posRemoveColumn.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Entfernen");
            { btn.setStyle("-fx-font-size: 11px; -fx-padding: 3 8; -fx-cursor: hand;");
              btn.setOnAction(e -> {
                  positions.remove(getTableView().getItems().get(getIndex()));
                  updateTotal();
              });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    private void loadCategories() {
        List<String> names = categoryService.loadActiveNames();
        positionCategoryCombo.setItems(FXCollections.observableArrayList(names));
    }

    private void updateTotal() {
        BigDecimal total = positions.stream()
            .map(BudgetPosition::getTargetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalLabel.setText("Gesamtbudget: CHF " + formatCurrency(total));
    }

    private void resetForm() {
        titleField.clear();
        eventField.clear();
        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(LocalDate.now().plusMonths(1));
        positions.clear();
        positionCategoryCombo.setValue(null);
        positionAmountField.clear();
        updateTotal();
        loadCategories();
    }

    private void showSuccess(String msg) {
        statusLabel.setText("✓ " + msg);
        statusLabel.setStyle("-fx-text-fill: #27ae60;");
    }

    private void showError(String msg) {
        statusLabel.setText("⚠ " + msg);
        statusLabel.setStyle("-fx-text-fill: #c0392b;");
    }

    private void clearStatus() {
        statusLabel.setText("");
    }

    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
