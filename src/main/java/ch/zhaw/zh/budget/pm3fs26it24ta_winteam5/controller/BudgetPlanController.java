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

    /** Label shown at the top of the view (used to differentiate create vs. edit mode). */
    @FXML private Label viewTitleLabel;

    /** Button that submits the assembled budget plan for president approval. */
    @FXML private Button submitButton;

    /** Text field for the plan title. */
    @FXML private TextField titleField;

    /** Optional text field for the associated event name. */
    @FXML private TextField eventField;

    /** Date picker for the first day of the budget period. */
    @FXML private DatePicker startDatePicker;

    /** Date picker for the last day of the budget period. */
    @FXML private DatePicker endDatePicker;

    /** Dropdown for selecting a category when adding a new position. */
    @FXML private ComboBox<String> positionCategoryCombo;

    /** Text field for the target amount of the new position. */
    @FXML private TextField positionAmountField;

    /** Table showing the positions added to the plan so far. */
    @FXML private TableView<BudgetPosition> positionsTable;

    /** Column displaying the category name of each position. */
    @FXML private TableColumn<BudgetPosition, String> posCategoryColumn;

    /** Column displaying the target amount of each position. */
    @FXML private TableColumn<BudgetPosition, BigDecimal> posAmountColumn;

    /** Column containing the remove button for each position. */
    @FXML private TableColumn<BudgetPosition, Void> posRemoveColumn;

    /** Label showing the running total of all position amounts. */
    @FXML private Label totalLabel;

    /** Label showing success or error feedback below the form. */
    @FXML private Label statusLabel;

    /** Service used to submit and manage budget plans. */
    private final BudgetPlanService budgetPlanService;

    /** Service used to load available category names for the position combo. */
    private final CategoryService categoryService;

    /** Observable backing list for the positions table. */
    private final ObservableList<BudgetPosition> positions = FXCollections.observableArrayList();

    /** Username of the currently logged-in user, stored as creator on submit. */
    private String currentUsername = "";

    /** Role of the currently logged-in user, used for permission checks on submit. */
    private UserRole currentRole = UserRole.KASSIERER;

    /** Callback invoked when the user cancels and returns to the dashboard. */
    private Runnable onCancel;

    /**
     * Creates the controller with its required service dependencies.
     *
     * @param budgetPlanService service for submitting budget plans
     * @param categoryService   service for loading available categories
     */
    public BudgetPlanController(BudgetPlanService budgetPlanService, CategoryService categoryService) {
        this.budgetPlanService = budgetPlanService;
        this.categoryService = categoryService;
    }

    /**
     * Sets default dates, configures the positions table, and loads category names.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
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

    /**
     * Sets the current user context so that the plan is submitted with the correct creator
     * and role information.
     *
     * @param username display name of the logged-in user
     * @param role     role of the logged-in user
     */
    public void setUserContext(String username, UserRole role) {
        this.currentUsername = username;
        this.currentRole = role;
    }

    /** Validates and adds the currently entered category/amount pair as a new position. */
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

    /** Assembles the plan from form fields and positions, then submits it for approval. */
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

    /** Navigates back to the dashboard via the injected cancel callback. */
    @FXML
    private void onCancelClicked() {
        if (onCancel != null) onCancel.run();
    }

    /** Configures column value factories and cell factories for the positions table. */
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

    /** Loads all active category names into the position category combo box. */
    private void loadCategories() {
        List<String> names = categoryService.loadActiveNames();
        positionCategoryCombo.setItems(FXCollections.observableArrayList(names));
    }

    /** Recalculates and displays the sum of all position amounts in {@code totalLabel}. */
    private void updateTotal() {
        BigDecimal total = positions.stream()
            .map(BudgetPosition::getTargetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalLabel.setText("Gesamtbudget: CHF " + formatCurrency(total));
    }

    /** Clears all input fields and resets the form to its initial state. */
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

    /**
     * Displays a success message in the status label.
     *
     * @param msg message text to display
     */
    private void showSuccess(String msg) {
        statusLabel.setText("✓ " + msg);
        statusLabel.setStyle("-fx-text-fill: #27ae60;");
    }

    /**
     * Displays an error message in the status label.
     *
     * @param msg message text to display
     */
    private void showError(String msg) {
        statusLabel.setText("⚠ " + msg);
        statusLabel.setStyle("-fx-text-fill: #c0392b;");
    }

    /** Clears any existing feedback text from the status label. */
    private void clearStatus() {
        statusLabel.setText("");
    }

    /**
     * Formats a {@link BigDecimal} as a plain decimal string with two decimal places.
     *
     * @param amount value to format
     * @return formatted string, e.g. {@code "250.00"}
     */
    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
