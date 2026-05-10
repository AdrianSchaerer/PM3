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
 * Displays data specific to a selected project.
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

    private final TransactionService transactionService;
    private final BudgetPlanService budgetPlanService;
    private MainController mainController;
    private String username = "";
    private UserRole userRole = UserRole.MITGLIED;
    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();
    private final Map<String, String> planIdToDisplay = new LinkedHashMap<>();
    private String selectedPlanId = "";
    private boolean suppressPlanSelectionEvents;

    public MemberDashboardController(TransactionService transactionService, BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService = budgetPlanService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializePlanSelectionCombo();
        initializeTableColumns();
    }

    public void setUserContext(String username, UserRole userRole) {
        this.username = username;
        this.userRole = userRole;
        applyRoleView();
        refreshDashboardData();
    }

    public void setMainController(MainController mainController) {
        this.mainController = mainController;
        syncPlanSelectionFromMainController();
        applyRoleView();
        refreshDashboardData();
    }

    @FXML
    private void onLoadExpenseView() {
        if (mainController != null) mainController.loadExpenseView();
    }

    @FXML
    private void onLoadIncomeView() {
        if (mainController != null) mainController.loadIncomeView();
    }

    @FXML
    private void onCsvImport() {
        showImportError("CSV-Import ist in dieser Version nicht verfügbar.");
    }

    @FXML
    private void onLoadBudgetPlanView() {
        if (mainController != null) mainController.loadBudgetPlanView();
    }

    @FXML
    private void onLoadCategoryView() {
        if (mainController != null) mainController.loadCategoryView();
    }

    @FXML
    private void onLoadBudgetOverviewView() {
        if (mainController != null) mainController.loadBudgetPlanOverviewView();
    }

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

    private String buildPlanDisplayName(BudgetPlan plan) {
        String display = plan.getTitle();
        if (plan.getEvent() != null && !plan.getEvent().isBlank()) {
            display = plan.getTitle() + " – " + plan.getEvent();
        }
        return display;
    }

    private VBox createKpiCard(String title, String value, String detail, String style) {
        Label t = new Label(title); t.getStyleClass().add("kpi-title");
        Label v = new Label(value); v.getStyleClass().add("kpi-value");
        Label d = new Label(detail); d.getStyleClass().add("kpi-detail"); d.setWrapText(true);
        VBox card = new VBox(6, t, v, d);
        card.getStyleClass().addAll("card", "kpi-card", style);
        card.setMinWidth(200); card.setPrefWidth(240);
        return card;
    }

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

    private Label createRemainingLabel(BudgetCategoryProgress row) {
        BigDecimal rem = row.remainingAmount();
        Label l = new Label(rem.compareTo(BigDecimal.ZERO) >= 0
                ? "Verfügbar: CHF " + formatCurrency(rem)
                : "Überschritten: CHF " + formatCurrency(rem.abs()));
        l.getStyleClass().add(row.isOverBudget() ? "budget-over-budget-label" : "budget-normal-label");
        return l;
    }

    private Region createSpacer() {
        Region s = new Region(); HBox.setHgrow(s, Priority.ALWAYS); return s;
    }

    private void applyRoleView() {
        if (welcomeTitleLabel != null) {
            welcomeTitleLabel.setText("Willkommen, " + (username.isBlank() ? userRole.getDisplayName() : username));
        }
    }

    private String getSubtitleForRole() {
        return switch (userRole) {
            case MITGLIED -> "Sie können Ausgaben, Einnahmen und CSV-Import nutzen.";
            case KASSIERER -> "Sie können Einnahmen, Kategorien und Budgetpläne verwalten.";
            case PRAESIDENT -> "Sie können Budgetpläne prüfen und genehmigen.";
            default -> "Sie haben Zugriff auf alle Funktionen.";
        };
    }


    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void showImportError(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR); a.setTitle("CSV-Import"); a.setHeaderText("Fehler");
        a.setContentText(message); a.showAndWait();
    }
}
