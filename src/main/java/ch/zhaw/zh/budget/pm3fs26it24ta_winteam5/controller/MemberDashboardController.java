package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetCategoryProgress;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetDashboardSnapshot;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controller for the member dashboard view.
 *
 * <p>Displays the budget overview and recent transaction table for the project
 * selected by the member. The plan selection combo is kept in sync with the
 * plan stored in {@link MainController} so that switching views preserves context.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class MemberDashboardController implements Initializable {

    @FXML private Label welcomeTitleLabel;
    @FXML private Label welcomeSubtitleLabel;

    @FXML private ComboBox<String> planSelectionCombo;
    @FXML private FlowPane kpiCardsPane;
    @FXML private VBox budgetRowsContainer;
    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;
    @FXML private TableColumn<Transaction, String> descriptionColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, BigDecimal> amountColumn;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d.M.yyyy");

    /** Service used to load and filter transactions. */
    private final TransactionService transactionService;

    /** Service used to load and manage budget plans. */
    private final BudgetPlanService budgetPlanService;

    /** Reference to the shell controller for navigation and shared plan state. */
    private MainController mainController;

    /** Display name of the currently logged-in user. */
    private String username = "";

    /** Role of the currently logged-in user. */
    private UserRole userRole = UserRole.MITGLIED;

    /** Maps the plan display label to its internal ID. */
    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();

    /** Maps the plan ID to its display label for reverse lookup. */
    private final Map<String, String> planIdToDisplay = new LinkedHashMap<>();

    /** ID of the budget plan currently selected in the combo box. */
    private String selectedPlanId = "";

    /**
     * Flag to prevent cascading onChange events when setting the combo value
     * programmatically.
     */
    private boolean suppressPlanSelectionEvents;

    /**
     * Creates the controller with its required service dependencies.
     *
     * @param transactionService service for loading transactions
     * @param budgetPlanService  service for loading budget plans
     */
    public MemberDashboardController(TransactionService transactionService, BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService = budgetPlanService;
    }

    /**
     * Populates the plan combo and configures the transaction table columns.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializePlanSelectionCombo();
        initializeTableColumns();
    }

    /**
     * Sets the current user context and refreshes the dashboard display.
     *
     * @param username display name of the logged-in user
     * @param userRole role of the logged-in user
     */
    public void setUserContext(String username, UserRole userRole) {
        this.username = username;
        this.userRole = userRole;
        applyRoleView();
        refreshDashboardData();
    }

    /**
     * Injects the main controller, synchronises the plan selection, and refreshes the
     * dashboard.
     *
     * @param mainController the application shell controller
     */
    public void setMainController(MainController mainController) {
        this.mainController = mainController;
        syncPlanSelectionFromMainController();
        applyRoleView();
        refreshDashboardData();
    }

    /** Navigates to the expense entry view. */
    @FXML
    private void onLoadExpenseView() {
        if (mainController != null) mainController.loadExpenseView();
    }

    /** Navigates to the income entry view. */
    @FXML
    private void onLoadIncomeView() {
        if (mainController != null) mainController.loadIncomeView();
    }

    /** Shows a not-available message; CSV import is not supported in this version. */
    @FXML
    private void onCsvImport() {
        showImportError("CSV-Import ist in dieser Version nicht verfügbar.");
    }

    /** Navigates to the budget plan submission view. */
    @FXML
    private void onLoadBudgetPlanView() {
        if (mainController != null) mainController.loadBudgetPlanView();
    }

    /** Navigates to the category management view. */
    @FXML
    private void onLoadCategoryView() {
        if (mainController != null) mainController.loadCategoryView();
    }

    /** Navigates to the budget plan overview / approval view. */
    @FXML
    private void onLoadBudgetOverviewView() {
        if (mainController != null) mainController.loadBudgetPlanOverviewView();
    }

    /** Configures column value factories and cell factories for the transaction table. */
    private void initializeTableColumns() {
        if (dateColumn != null) {
            dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
            dateColumn.setCellFactory(col -> new TableCell<>() {
                @Override protected void updateItem(LocalDate item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.format(DATE_FORMAT));
                }
            });
        }
        if (descriptionColumn != null) {
            descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        }
        if (categoryColumn != null) {
            categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
            categoryColumn.setCellFactory(col -> new TableCell<>() {
                @Override protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null || item.isBlank()) {
                        setText(null); setGraphic(null);
                    } else {
                        Label badge = new Label(item);
                        badge.getStyleClass().add("category-badge");
                        setGraphic(badge);
                    }
                }
            });
        }
        if (amountColumn != null) {
            amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
            amountColumn.setCellFactory(col -> new TableCell<>() {
                @Override protected void updateItem(BigDecimal item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null); setStyle(""); return;
                    }
                    Transaction t = getTableView().getItems().get(getIndex());
                    if (t.getType() == TransactionType.EXPENSE) {
                        setText("-CHF " + formatCurrency(item));
                        setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-alignment: center-right;");
                    } else {
                        setText("+CHF " + formatCurrency(item));
                        setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-alignment: center-right;");
                    }
                }
            });
        }
    }

    /** Populates the plan combo with all approved plans and selects the first by default. */
    private void initializePlanSelectionCombo() {
        if (planSelectionCombo == null) {
            return;
        }

        planDisplayToId.clear();
        planIdToDisplay.clear();

        List<BudgetPlan> approvedPlans = budgetPlanService.loadAll().stream()
                .filter(plan -> plan.getStatus() == BudgetStatus.APPROVED)
                .toList();

        for (BudgetPlan plan : approvedPlans) {
            String display = buildPlanDisplayName(plan);
            planDisplayToId.put(display, plan.getId());
            planIdToDisplay.put(plan.getId(), display);
        }

        planSelectionCombo.setItems(FXCollections.observableArrayList(planDisplayToId.keySet()));
        planSelectionCombo.setPromptText("Genehmigten Plan auswählen...");
        planSelectionCombo.setDisable(approvedPlans.isEmpty());

        if (!approvedPlans.isEmpty()) {
            BudgetPlan initialPlan = approvedPlans.get(0);
            selectedPlanId = initialPlan.getId();
            setPlanSelectionValue(initialPlan.getId());
        } else {
            selectedPlanId = "";
            planSelectionCombo.setValue(null);
        }

        planSelectionCombo.setOnAction(event -> onPlanSelectionChanged());
    }

    /** Resolves the active plan and refreshes the transaction table and budget overview. */
    private void refreshDashboardData() {
        BudgetPlan activePlan = resolveActivePlan();
        if (activePlan == null) {
            clearDashboardData();
            return;
        }

        selectedPlanId = activePlan.getId();
        if (mainController != null && mainController.getSelectedPlan() != activePlan) {
            mainController.setSelectedPlan(activePlan);
        }

        loadTransactions(activePlan);
        refreshBudgetOverview(activePlan);
    }

    /**
     * Builds the KPI cards and category progress rows for the given plan.
     *
     * @param plan approved budget plan whose snapshot is rendered
     */
    private void refreshBudgetOverview(BudgetPlan plan) {
        if (kpiCardsPane == null || budgetRowsContainer == null) return;
        BudgetDashboardSnapshot snapshot = budgetPlanService.buildDashboardSnapshotForPlan(plan, transactionService.loadAll());

        kpiCardsPane.getChildren().setAll(
                createKpiCard("Gesamtbudget", formatCurrency(snapshot.totalBudget()), "Projekt: " + snapshot.planName(), "kpi-card-budget"),
                createKpiCard("Verfügbar", formatCurrency(snapshot.availableBudget()), "Verbleibend in diesem Projekt", 
                snapshot.availableBudget().compareTo(BigDecimal.ZERO) < 0 ? "kpi-card-danger" : "kpi-card-success"),
                createKpiCard("Ausgegeben", formatCurrency(snapshot.totalSpent()), "Ist-Ausgaben Projekt", "kpi-card-warning")
        );

        budgetRowsContainer.getChildren().setAll(snapshot.categoryProgresses().stream().map(this::createProgressRow).toList());
    }

    /** Handles user-initiated plan selection changes in the combo box. */
    private void onPlanSelectionChanged() {
        if (suppressPlanSelectionEvents || planSelectionCombo == null) {
            return;
        }

        String selectedDisplay = planSelectionCombo.getValue();
        String planId = selectedDisplay != null ? planDisplayToId.getOrDefault(selectedDisplay, "") : "";
        if (planId.isBlank()) {
            return;
        }

        selectedPlanId = planId;
        BudgetPlan selectedPlan = budgetPlanService.loadById(planId);
        if (selectedPlan != null && mainController != null) {
            mainController.setSelectedPlan(selectedPlan);
        }

        applyRoleView();
        refreshDashboardData();
    }

    /**
     * Synchronises the combo selection with the plan stored in the main controller,
     * falling back to the first approved plan if none is set.
     */
    private void syncPlanSelectionFromMainController() {
        if (planSelectionCombo == null) {
            return;
        }

        BudgetPlan currentPlan = mainController != null ? mainController.getSelectedPlan() : null;
        if (currentPlan != null && currentPlan.getStatus() == BudgetStatus.APPROVED
                && planIdToDisplay.containsKey(currentPlan.getId())) {
            selectedPlanId = currentPlan.getId();
            setPlanSelectionValue(currentPlan.getId());
            return;
        }

        if (selectedPlanId == null || selectedPlanId.isBlank()) {
            BudgetPlan fallback = getFirstApprovedPlan();
            if (fallback != null) {
                selectedPlanId = fallback.getId();
                setPlanSelectionValue(fallback.getId());
                if (mainController != null) {
                    mainController.setSelectedPlan(fallback);
                }
            }
        }
    }

    /**
     * Resolves the active plan using a priority chain:
     * selected plan ID → main controller's plan → first approved plan.
     *
     * @return an approved {@link BudgetPlan}, or {@code null} if none is available
     */
    private BudgetPlan resolveActivePlan() {
        if (selectedPlanId != null && !selectedPlanId.isBlank()) {
            BudgetPlan selectedPlan = budgetPlanService.loadById(selectedPlanId);
            if (selectedPlan != null && selectedPlan.getStatus() == BudgetStatus.APPROVED) {
                return selectedPlan;
            }
        }

        BudgetPlan currentPlan = mainController != null ? mainController.getSelectedPlan() : null;
        if (currentPlan != null && currentPlan.getStatus() == BudgetStatus.APPROVED) {
            selectedPlanId = currentPlan.getId();
            setPlanSelectionValue(currentPlan.getId());
            return currentPlan;
        }

        return getFirstApprovedPlan();
    }

    /**
     * Returns the first approved plan from the display-to-ID map, or {@code null}
     * if no approved plans are registered.
     *
     * @return first approved {@link BudgetPlan}, or {@code null}
     */
    private BudgetPlan getFirstApprovedPlan() {
        if (planDisplayToId.isEmpty()) {
            return null;
        }

        String firstPlanId = planDisplayToId.values().stream()
                .filter(id -> id != null && !id.isBlank())
                .findFirst()
                .orElse(null);
        return firstPlanId == null ? null : budgetPlanService.loadById(firstPlanId);
    }

    /**
     * Sets the combo selection to the display label for the given plan ID while
     * suppressing the onChange event to avoid recursive refresh calls.
     *
     * @param planId ID of the plan to select in the combo
     */
    private void setPlanSelectionValue(String planId) {
        if (planSelectionCombo == null) {
            return;
        }

        String display = planIdToDisplay.get(planId);
        if (display == null) {
            return;
        }

        suppressPlanSelectionEvents = true;
        try {
            planSelectionCombo.setValue(display);
        } finally {
            suppressPlanSelectionEvents = false;
        }
    }

    /**
     * Loads transactions for the given plan, sorted by date descending, and populates
     * the transaction table.
     *
     * @param plan the approved plan whose transactions are shown
     */
    private void loadTransactions(BudgetPlan plan) {
        if (transactionTable == null || plan == null) {
            return;
        }

        String pid = plan.getId();
        List<Transaction> filtered = transactionService.loadAll().stream()
                .filter(t -> pid.equals(t.getBudgetPlanId()))
                .sorted(Comparator.comparing(Transaction::getDate, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .toList();
        transactionTable.setItems(FXCollections.observableArrayList(filtered));
    }

    /** Clears the transaction table and KPI panes when no approved plan is available. */
    private void clearDashboardData() {
        if (transactionTable != null) {
            transactionTable.setItems(FXCollections.observableArrayList());
        }
        if (kpiCardsPane != null) {
            kpiCardsPane.getChildren().clear();
        }
        if (budgetRowsContainer != null) {
            budgetRowsContainer.getChildren().clear();
        }
    }

    /**
     * Builds the display name for a plan, appending the event name if present.
     *
     * @param plan plan whose display name is built
     * @return display string in the format {@code "title"} or {@code "title – event"}
     */
    private String buildPlanDisplayName(BudgetPlan plan) {
        String display = plan.getTitle();
        if (plan.getEvent() != null && !plan.getEvent().isBlank()) {
            display = plan.getTitle() + " – " + plan.getEvent();
        }
        return display;
    }

    /**
     * Creates a styled KPI card node for the KPI flow pane.
     *
     * @param title  card heading text
     * @param value  large metric value text
     * @param detail smaller descriptive text below the value
     * @param style  CSS class applied to the card for colour theming
     * @return constructed {@link VBox} card node
     */
    private VBox createKpiCard(String title, String value, String detail, String style) {
        Label t = new Label(title); t.getStyleClass().add("kpi-title");
        Label v = new Label(value); v.getStyleClass().add("kpi-value");
        Label d = new Label(detail); d.getStyleClass().add("kpi-detail"); d.setWrapText(true);
        VBox card = new VBox(6, t, v, d);
        card.getStyleClass().addAll("card", "kpi-card", style);
        card.setMinWidth(200); card.setPrefWidth(240);
        return card;
    }

    /**
     * Creates a budget progress row node for the category comparison section.
     *
     * @param row progress data for a single category
     * @return constructed {@link VBox} row node with header, progress bar, and footer
     */
    private VBox createProgressRow(BudgetCategoryProgress row) {
        Label cat = new Label(row.category()); cat.getStyleClass().add("budget-row-title");
        Label amt = new Label("CHF " + formatCurrency(row.actualAmount()) + " / CHF " + formatCurrency(row.plannedAmount()));
        amt.getStyleClass().add("budget-row-amount");

        HBox header = new HBox(12, cat, createSpacer(), amt);
        header.setAlignment(Pos.CENTER_LEFT);

        ProgressBar pb = new ProgressBar(Math.min(row.utilizationRatio(), 1.0));
        pb.getStyleClass().addAll("budget-progress-bar", row.isOverBudget() ? "over-budget" : "within-budget");
        HBox.setHgrow(pb, Priority.ALWAYS); pb.setMaxWidth(Double.MAX_VALUE);

        Label pct = new Label(String.format(Locale.GERMAN, "%d%%", Math.round(row.utilizationRatio() * 100)));
        pct.getStyleClass().add(row.isOverBudget() ? "budget-over-budget-label" : "budget-normal-label");

        HBox footer = new HBox(10, pct, createRemainingLabel(row));
        footer.setAlignment(Pos.CENTER_LEFT);

        return new VBox(8, header, pb, footer);
    }

    /**
     * Creates a label showing either the remaining or exceeded amount for a category.
     *
     * @param row progress data for the category
     * @return colour-coded label (green = within budget, red = over budget)
     */
    private Label createRemainingLabel(BudgetCategoryProgress row) {
        BigDecimal rem = row.remainingAmount();
        Label l = new Label(rem.compareTo(BigDecimal.ZERO) >= 0
                ? "Verfügbar: CHF " + formatCurrency(rem)
                : "Überschritten: CHF " + formatCurrency(rem.abs()));
        l.getStyleClass().add(row.isOverBudget() ? "budget-over-budget-label" : "budget-normal-label");
        return l;
    }

    /**
     * Creates a flexible spacer region that grows horizontally inside an HBox.
     *
     * @return a {@link Region} configured with {@code HGrow.ALWAYS}
     */
    private Region createSpacer() {
        Region s = new Region(); HBox.setHgrow(s, Priority.ALWAYS); return s;
    }

    /** Updates the welcome title label with the current username. */
    private void applyRoleView() {
        if (welcomeTitleLabel != null) {
            welcomeTitleLabel.setText("Willkommen, " + (username.isBlank() ? userRole.getDisplayName() : username));
        }
    }

    /**
     * Returns a role-specific subtitle describing the user's capabilities.
     *
     * @return subtitle text
     */
    private String getSubtitleForRole() {
        return switch (userRole) {
            case MITGLIED -> "Sie können Ausgaben, Einnahmen und CSV-Import nutzen.";
            case KASSIERER -> "Sie können Einnahmen, Kategorien und Budgetpläne verwalten.";
            case PRAESIDENT -> "Sie können Budgetpläne prüfen und genehmigen.";
            default -> "Sie haben Zugriff auf alle Funktionen.";
        };
    }


    /**
     * Formats a {@link BigDecimal} as a plain decimal string with two decimal places.
     *
     * @param amount value to format
     * @return formatted string, e.g. {@code "500.00"}
     */
    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Shows an error alert for the CSV import feature (which is not yet available).
     *
     * @param message error message text
     */
    private void showImportError(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR); a.setTitle("CSV-Import"); a.setHeaderText("Fehler");
        a.setContentText(message); a.showAndWait();
    }
}
