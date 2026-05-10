package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.IntervalType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.StandingOrder;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.CategoryService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.StandingOrderService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

/**
 * Controller for the Daueraufträge view (UC-07).
 *
 * <p>Every standing order must be linked to an approved budget plan. On load the
 * service automatically generates any overdue booking entries for all active orders.</p>
 *
 * @author Team 5
 * @version 2.0
 * @since 04.05.2026
 */
public class StandingOrderController implements Initializable, Cancellable {

    /** Date formatter used in the next-execution column. */
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d.M.yyyy");

    /** Combo box for selecting the approved budget plan to link a new standing order to. */
    @FXML private ComboBox<String>          planCombo;
    /** Text field for the standing order description. */
    @FXML private TextField                 descriptionField;
    /** Text field for the standing order amount. */
    @FXML private TextField                 amountField;
    /** Combo box for selecting income or expense. */
    @FXML private ComboBox<TransactionType> typeCombo;
    /** Combo box for selecting the expense/income category. */
    @FXML private ComboBox<String>          categoryCombo;
    /** Combo box for selecting the execution interval (monthly, quarterly, etc.). */
    @FXML private ComboBox<IntervalType>    intervalCombo;
    /** Date picker for the first execution date of the standing order. */
    @FXML private DatePicker                startDatePicker;
    /** Label displaying success or error feedback for form actions. */
    @FXML private Label                     statusLabel;

    /** Table listing all existing standing orders. */
    @FXML private TableView<StandingOrder>              ordersTable;
    /** Column showing the budget plan the standing order is linked to. */
    @FXML private TableColumn<StandingOrder, String>       colPlan;
    /** Column showing the standing order description. */
    @FXML private TableColumn<StandingOrder, String>       colDescription;
    /** Column showing the standing order amount. */
    @FXML private TableColumn<StandingOrder, BigDecimal>   colAmount;
    /** Column showing whether the standing order is an income or expense. */
    @FXML private TableColumn<StandingOrder, String>       colType;
    /** Column showing the category of the standing order. */
    @FXML private TableColumn<StandingOrder, String>       colCategory;
    /** Column showing the execution interval (monthly, quarterly, etc.). */
    @FXML private TableColumn<StandingOrder, IntervalType> colInterval;
    /** Column showing the computed next execution date. */
    @FXML private TableColumn<StandingOrder, LocalDate>    colNextExecution;
    /** Column showing whether the standing order is currently active. */
    @FXML private TableColumn<StandingOrder, Boolean>      colActive;
    /** Column with activate/deactivate and delete action buttons. */
    @FXML private TableColumn<StandingOrder, Void>         colActions;

    /** Service used to create, update, delete, and process standing orders. */
    private final StandingOrderService standingOrderService;
    /** Service used to load active category names for the category combo. */
    private final CategoryService      categoryService;
    /** Service used to load approved budget plans for the plan combo. */
    private final BudgetPlanService    budgetPlanService;

    /** Maps each combo-box display label to its plan ID for lookup on save. */
    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();
    /** Maps each plan ID to its display label for reverse lookup in the table column. */
    private final Map<String, String> planIdToDisplay = new LinkedHashMap<>();

    /** Callback invoked when the user navigates back to the dashboard. */
    private Runnable onCancel;
    /** Display name of the logged-in user, stored in generated transaction records. */
    private String currentUsername = "";

    /**
     * Creates the controller with its required service dependencies.
     *
     * @param standingOrderService service for creating, updating, and processing standing orders
     * @param categoryService      service for loading active categories
     * @param budgetPlanService    service for loading approved budget plans
     */
    public StandingOrderController(StandingOrderService standingOrderService,
                                   CategoryService categoryService,
                                   BudgetPlanService budgetPlanService) {
        this.standingOrderService = standingOrderService;
        this.categoryService      = categoryService;
        this.budgetPlanService    = budgetPlanService;
    }

    /**
     * Populates combos, initialises the table, and processes any overdue orders on load.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        typeCombo.setItems(FXCollections.observableArrayList(TransactionType.values()));
        typeCombo.setValue(TransactionType.EXPENSE);

        intervalCombo.setItems(FXCollections.observableArrayList(IntervalType.values()));
        intervalCombo.setValue(IntervalType.MONTHLY);

        startDatePicker.setValue(LocalDate.now());

        loadApprovedPlans();
        loadCategories();
        initTable();
        processAndRefresh();
    }

    /**
     * Sets the display name of the currently logged-in user for use in generated transactions.
     *
     * @param username display name of the logged-in user; {@code null} is treated as empty
     */
    public void setUserContext(String username) {
        this.currentUsername = username != null ? username : "";
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    /** Validates the form, saves a new standing order, and generates any immediately due bookings. */
    @FXML
    private void onSaveClicked() {
        String planDisplay   = planCombo.getValue();
        String budgetPlanId  = planDisplay != null ? planDisplayToId.getOrDefault(planDisplay, "") : "";
        String description   = descriptionField.getText();
        String amountText    = amountField.getText();
        String category      = categoryCombo.getValue();
        IntervalType interval = intervalCombo.getValue();
        LocalDate startDate  = startDatePicker.getValue();
        TransactionType type = typeCombo.getValue();

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText != null ? amountText.trim().replace(',', '.') : "");
        } catch (NumberFormatException e) {
            showStatus("Betrag ist ungültig. Bitte eine positive Zahl eingeben.", true);
            return;
        }

        try {
            standingOrderService.validateOrder(description, amount, category, interval,
                    startDate, type, budgetPlanId);
        } catch (IllegalArgumentException e) {
            showStatus(e.getMessage(), true);
            return;
        }

        StandingOrder order = new StandingOrder(
                description.trim(), amount, category, interval,
                startDate, currentUsername, type, budgetPlanId);
        standingOrderService.save(order);
        standingOrderService.generateDueTransactions(order, LocalDate.now(), currentUsername);

        clearForm();
        showStatus("Dauerauftrag erfolgreich gespeichert.", false);
        refreshTable();
    }

    /** Triggers immediate processing of all overdue standing orders and refreshes the table. */
    @FXML
    private void onProcessDueClicked() {
        List<Transaction> generated = standingOrderService.processAllDueOrders(
                LocalDate.now(), currentUsername);
        refreshTable();
        if (generated.isEmpty()) {
            showStatus("Keine fälligen Buchungen vorhanden.", false);
        } else {
            showStatus(generated.size() + " Buchung(en) automatisch generiert.", false);
        }
    }

    /** Navigates back to the dashboard via the injected cancel callback. */
    @FXML
    private void onCancelClicked() {
        if (onCancel != null) {
            onCancel.run();
        }
    }

    // -------------------------------------------------------------------------

    /** Loads all approved budget plans and populates the plan combo box and lookup maps. */
    private void loadApprovedPlans() {
        planDisplayToId.clear();
        planIdToDisplay.clear();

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

        planCombo.setItems(FXCollections.observableArrayList(planDisplayToId.keySet()));
        planCombo.setPromptText("Projekt auswählen…");
        if (!plans.isEmpty()) {
            planCombo.setValue(planCombo.getItems().get(0));
        }
    }

    /** Loads all active category names and populates the category combo box. */
    private void loadCategories() {
        List<String> names = categoryService.loadActiveNames();
        categoryCombo.setItems(FXCollections.observableArrayList(names));
        if (!names.isEmpty()) {
            categoryCombo.setValue(names.get(0));
        }
    }

    /** Configures all value factories and cell factories for the standing orders table. */
    private void initTable() {
        colPlan.setCellValueFactory(cellData -> {
            String id = cellData.getValue().getBudgetPlanId();
            return new SimpleStringProperty(
                    id.isBlank() ? "–" : planIdToDisplay.getOrDefault(id, "–"));
        });

        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));

        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colAmount.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null
                        : String.format(Locale.GERMAN, "CHF %s", formatCurrency(v)));
                setStyle("-fx-alignment: center-right;");
            }
        });

        colType.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getType().getDisplayName()));

        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));

        colInterval.setCellValueFactory(new PropertyValueFactory<>("intervalType"));
        colInterval.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(IntervalType v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : v.getDisplayName());
            }
        });

        colNextExecution.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().computeNextExecution()));
        colNextExecution.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate d, boolean empty) {
                super.updateItem(d, empty);
                setText(empty || d == null ? null : d.format(DATE_FORMAT));
            }
        });

        colActive.setCellValueFactory(new PropertyValueFactory<>("active"));
        colActive.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : (v ? "Aktiv" : "Inaktiv"));
                setStyle(Boolean.TRUE.equals(v) ? "-fx-text-fill: #27ae60;" : "-fx-text-fill: #c0392b;");
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button toggleBtn = new Button();
            private final Button deleteBtn = new Button("Löschen");

            {
                toggleBtn.getStyleClass().addAll("button", "secondary-button");
                deleteBtn.getStyleClass().addAll("button", "danger-button");

                toggleBtn.setOnAction(e -> {
                    StandingOrder order = getTableView().getItems().get(getIndex());
                    order.setActive(!order.isActive());
                    standingOrderService.update(order);
                    refreshTable();
                });

                deleteBtn.setOnAction(e -> {
                    StandingOrder order = getTableView().getItems().get(getIndex());
                    if (confirmDelete(order)) {
                        standingOrderService.delete(order);
                        refreshTable();
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                StandingOrder order = getTableView().getItems().get(getIndex());
                toggleBtn.setText(order.isActive() ? "Deaktivieren" : "Aktivieren");
                setGraphic(new HBox(6, toggleBtn, deleteBtn));
            }
        });
    }

    /** Processes all overdue orders using today's date, then refreshes the table. */
    private void processAndRefresh() {
        standingOrderService.processAllDueOrders(LocalDate.now(), currentUsername);
        refreshTable();
    }

    /** Reloads all standing orders from the service and updates the table. */
    private void refreshTable() {
        ordersTable.setItems(FXCollections.observableArrayList(standingOrderService.loadAll()));
    }

    /** Resets all form inputs to their default values after a successful save. */
    private void clearForm() {
        descriptionField.clear();
        amountField.clear();
        startDatePicker.setValue(LocalDate.now());
        typeCombo.setValue(TransactionType.EXPENSE);
        intervalCombo.setValue(IntervalType.MONTHLY);
        if (!planCombo.getItems().isEmpty()) {
            planCombo.setValue(planCombo.getItems().get(0));
        }
        if (!categoryCombo.getItems().isEmpty()) {
            categoryCombo.setValue(categoryCombo.getItems().get(0));
        }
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

    /**
     * Displays a feedback message in the status label.
     *
     * @param message message text to display
     * @param isError {@code true} to render the message in red, {@code false} for green
     */
    private void showStatus(String message, boolean isError) {
        statusLabel.setText(message);
        statusLabel.setStyle(isError ? "-fx-text-fill: #c0392b;" : "-fx-text-fill: #27ae60;");
    }

    /**
     * Shows a confirmation dialog before deleting a standing order.
     *
     * @param order the standing order the user wants to delete
     * @return {@code true} if the user confirmed deletion, {@code false} otherwise
     */
    private boolean confirmDelete(StandingOrder order) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Dauerauftrag löschen");
        alert.setHeaderText("Dauerauftrag «" + order.getDescription() + "» löschen?");
        alert.setContentText("Diese Aktion kann nicht rückgängig gemacht werden.");
        alert.getButtonTypes().setAll(
                new ButtonType("Löschen", ButtonBar.ButtonData.OK_DONE),
                ButtonType.CANCEL);
        return alert.showAndWait()
                .map(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                .orElse(false);
    }
}
