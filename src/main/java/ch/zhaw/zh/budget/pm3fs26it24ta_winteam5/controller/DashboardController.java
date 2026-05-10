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
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controller for the cashier dashboard.
 *
 * <p>Renders KPI cards, action buttons, the category comparison, and the
 * budget plan overview table with a details popup.</p>
 */
public class DashboardController implements Initializable {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d.M.yyyy");

    @FXML private Label welcomeTitleLabel;
    @FXML private Label welcomeSubtitleLabel;
    @FXML private Button expenseButton;
    @FXML private Button budgetButton;
    @FXML private Button categoryButton;
    @FXML private Button financeReportButton;
    @FXML private Button standingOrdersButton;
    @FXML private ComboBox<String> planSelectionCombo;
    @FXML private FlowPane kpiCardsPane;
    @FXML private VBox budgetRowsContainer;

    @FXML private TableView<BudgetPlan> budgetPlansTable;
    @FXML private TableColumn<BudgetPlan, String> planNameColumn;
    @FXML private TableColumn<BudgetPlan, LocalDate> planDateColumn;
    @FXML private TableColumn<BudgetPlan, String> planStatusColumn;
    @FXML private TableColumn<BudgetPlan, BigDecimal> planAmountColumn;
    @FXML private TableColumn<BudgetPlan, Void> planActionColumn;

    private final TransactionService transactionService;
    private final BudgetPlanService budgetPlanService;

    /** Maps the plan display label to its internal ID for the combo selection. */
    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();

    /** Maps the plan ID to its display label for reverse lookup. */
    private final Map<String, String> planIdToDisplay = new LinkedHashMap<>();

    /** Reference to the shell controller for navigation callbacks. */
    private MainController mainController;

    /** Display name of the currently logged-in user. */
    private String username = "";

    /** Role of the currently logged-in user, used for access control. */
    private UserRole userRole = UserRole.MITGLIED;

    /** ID of the budget plan currently selected in the combo box. */
    private String selectedPlanId = null;

    /**
     * Creates the controller with its required service dependencies.
     *
     * @param transactionService service for loading transactions
     * @param budgetPlanService  service for loading and managing budget plans
     */
    public DashboardController(TransactionService transactionService, BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService = budgetPlanService;
    }

    /**
     * Initialises the plan selection combo, the budget plans table, and
     * loads all dashboard data.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializePlanSelectionCombo();
        initializeBudgetPlansTable();
        refreshDashboardData();
        applyRoleView();
    }

    /**
     * Sets the current user context and refreshes the dashboard.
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
     * Injects the main controller so this controller can trigger navigation.
     *
     * @param mainController the application shell controller
     */
    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    /** Opens the budget plan submission dialog and refreshes data after it closes. */
    @FXML
    private void onOpenBudgetDialog() {
        if (mainController != null) {
            mainController.openBudgetDialog();
            refreshDashboardData();
        }
    }

    /** Navigates to the expense entry view. */
    @FXML
    private void onLoadExpenseView() {
        if (mainController != null) {
            mainController.loadExpenseView();
        }
    }

    /** Navigates to the category management view. */
    @FXML
    private void onLoadCategoryView() {
        if (mainController != null) {
            mainController.loadCategoryView();
        }
    }

    /** Navigates to the financial report view. */
    @FXML
    private void onFinanceReport() {
        if (mainController != null) {
            mainController.loadFinancialReportView();
        }
    }

    /** Navigates to the standing orders management view. */
    @FXML
    private void onStandingOrders() {
        if (mainController != null) {
            mainController.loadStandingOrderView();
        }
    }

    // Kept for backwards compatibility with older navigation wiring.
    @FXML
    private void onLoadIncomeView() {
        if (mainController != null) {
            mainController.loadIncomeView();
        }
    }

    // Kept for backwards compatibility with older navigation wiring.
    @FXML
    private void onCsvImport() {
        showInfoMessage("CSV-Import", "Der CSV-Import ist in dieser Dashboard-Ansicht nicht verfügbar.");
    }

    /** Navigates to the budget plan submission view. */
    @FXML
    private void onLoadBudgetPlanView() {
        if (mainController != null) {
            mainController.loadBudgetPlanView();
        }
    }

    /** Navigates to the budget plan overview / approval view. */
    @FXML
    private void onLoadBudgetOverviewView() {
        if (mainController != null) {
            mainController.loadBudgetPlanOverviewView();
        }
    }

    /** Configures column value factories and cell factories for the budget plans table. */
    private void initializeBudgetPlansTable() {
        if (budgetPlansTable == null) {
            return;
        }

        planNameColumn.setCellValueFactory(new PropertyValueFactory<>("title"));

        planDateColumn.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        planDateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setText(null);
                    return;
                }
                BudgetPlan plan = getTableView().getItems().get(getIndex());
                setText(formatDateRange(plan));
            }
        });

        planStatusColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getStatus().getDisplayName()));

        planAmountColumn.setCellValueFactory(cellData ->
                new SimpleObjectProperty<>(cellData.getValue().computeTotal()));
        planAmountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);
                if (empty || amount == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(formatCurrency(amount));
                setStyle("-fx-alignment: center-right; -fx-font-weight: bold;");
            }
        });

        planActionColumn.setCellFactory(col -> new TableCell<>() {
            private final Button detailsButton = new Button("Details");

            {
                detailsButton.getStyleClass().addAll("button", "secondary-button");
                detailsButton.setOnAction(event -> {
                    if (getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                        return;
                    }
                    showBudgetPlanDetails(getTableView().getItems().get(getIndex()));
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : detailsButton);
            }
        });
    }

    /** Populates the plan selection combo with all approved plans and selects the first. */
    private void initializePlanSelectionCombo() {
        if (planSelectionCombo == null) {
            return;
        }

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

        planSelectionCombo.setItems(FXCollections.observableArrayList(planDisplayToId.keySet()));
        planSelectionCombo.setPromptText("Plan auswählen...");

        // WICHTIG: Ersten Plan als Default setzen
        if (!plans.isEmpty()) {
            BudgetPlan firstPlan = plans.get(0);
            String firstDisplay = firstPlan.getTitle();
            if (firstPlan.getEvent() != null && !firstPlan.getEvent().isBlank()) {
                firstDisplay = firstPlan.getTitle() + " – " + firstPlan.getEvent();
            }
            selectedPlanId = firstPlan.getId();
            planSelectionCombo.setValue(firstDisplay);
        }

        planSelectionCombo.setOnAction(event -> onPlanSelectionChanged());
    }

    /** Responds to a plan selection change by updating the stored ID and refreshing data. */
    private void onPlanSelectionChanged() {
        String selected = planSelectionCombo.getValue();
        selectedPlanId = (selected != null) ? planDisplayToId.get(selected) : "";
        refreshBudgetOverview();
        refreshBudgetPlansTable();
    }

    /** Triggers a full refresh of both the KPI overview and the budget plans table. */
    private void refreshDashboardData() {
        refreshBudgetOverview();
        refreshBudgetPlansTable();
    }

    /** Rebuilds the KPI cards and category progress rows for the currently selected plan. */
    private void refreshBudgetOverview() {
        if (kpiCardsPane == null || budgetRowsContainer == null) {
            return;
        }

        BudgetDashboardSnapshot snapshot;

        // Immer den aktuell gewählten Plan verwenden
        if (selectedPlanId != null && !selectedPlanId.isBlank()) {
            BudgetPlan plan = budgetPlanService.loadById(selectedPlanId);
            if (plan != null) {
                snapshot = budgetPlanService.buildDashboardSnapshotForPlan(plan, transactionService.loadAll());
            } else {
                // Fallback falls Plan nicht gefunden
                snapshot = budgetPlanService.buildDashboardSnapshot(transactionService.loadAll());
            }
        } else {
            // Kein Plan verfügbar, leerer Snapshot
            snapshot = budgetPlanService.buildDashboardSnapshot(transactionService.loadAll());
        }

        kpiCardsPane.getChildren().setAll(
                createKpiCard(
                        "Gesamtbudget",
                        formatCurrency(snapshot.totalBudget()),
                        "Aktiver Budgetplan: " + snapshot.planName(),
                        "kpi-card-budget"
                ),
                createKpiCard(
                        "Ausgaben aktuell",
                        formatCurrency(snapshot.totalSpent()),
                        "Ausgaben im Plan: " + snapshot.planName(),
                        "kpi-card-warning"
                ),
                createKpiCard(
                        "Verfügbar",
                        formatCurrency(snapshot.availableBudget()),
                        "Budget nach aktuellen Ausgaben",
                    snapshot.availableBudget().compareTo(BigDecimal.ZERO) < 0 ? "kpi-card-danger" : "kpi-card-success"
                )
        );

        budgetRowsContainer.getChildren().setAll(
                snapshot.categoryProgresses().stream()
                        .map(this::createProgressRow)
                        .toList()
        );
    }

    /** Reloads all budget plans (sorted by start date descending) and updates the table. */
    private void refreshBudgetPlansTable() {
        if (budgetPlansTable == null) {
            return;
        }

        List<BudgetPlan> plans = budgetPlanService.loadAll();
        if (plans == null) {
            plans = List.of();
        }

        plans = plans.stream()
                .sorted(Comparator.comparing(BudgetPlan::getStartDate, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .toList();

        budgetPlansTable.setItems(FXCollections.observableArrayList(plans));
    }

    /**
     * Creates a styled KPI card node for the KPI flow pane.
     *
     * @param title          card heading text
     * @param value          large metric value text
     * @param detail         smaller descriptive text below the value
     * @param extraStyleClass CSS class applied to the card container for colour theming
     * @return constructed {@link VBox} card node
     */
    private VBox createKpiCard(String title, String value, String detail, String extraStyleClass) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("kpi-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("kpi-value");
        if ("kpi-card-warning".equals(extraStyleClass)
                && value.chars().allMatch(Character::isDigit)
                && Integer.parseInt(value) > 0) {
            valueLabel.getStyleClass().add("kpi-value-warning");
        } else if ("kpi-card-danger".equals(extraStyleClass)) {
            valueLabel.getStyleClass().add("kpi-value-danger");
        }

        Label detailLabel = new Label(detail);
        detailLabel.getStyleClass().add("kpi-detail");
        detailLabel.setWrapText(true);

        VBox card = new VBox(6, titleLabel, valueLabel, detailLabel);
        card.getStyleClass().addAll("card", "kpi-card", extraStyleClass);
        card.setMinWidth(200);
        card.setPrefWidth(240);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    /**
     * Creates a budget progress row node for the category comparison section.
     *
     * @param row progress data for a single category
     * @return constructed {@link VBox} row node with header, progress bar, and footer
     */
    private VBox createProgressRow(BudgetCategoryProgress row) {
        Label categoryLabel = new Label(row.category());
        categoryLabel.getStyleClass().add("budget-row-title");

        Label amountLabel = new Label("CHF " + formatCurrency(row.actualAmount()) + " / CHF " + formatCurrency(row.plannedAmount()));
        amountLabel.getStyleClass().add("budget-row-amount");

        HBox header = new HBox(12, categoryLabel, createSpacer(), amountLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        ProgressBar progressBar = new ProgressBar(Math.min(row.utilizationRatio(), 1.0));
        progressBar.getStyleClass().add("budget-progress-bar");
        progressBar.getStyleClass().add(row.isOverBudget() ? "over-budget" : "within-budget");
        HBox.setHgrow(progressBar, Priority.ALWAYS);
        progressBar.setMaxWidth(Double.MAX_VALUE);

        Label percentLabel = new Label(String.format(Locale.GERMAN, "%d%%", Math.round(row.utilizationRatio() * 100)));
        percentLabel.getStyleClass().add(row.isOverBudget() ? "budget-over-budget-label" : "budget-normal-label");

        HBox footer = new HBox(10, percentLabel, createRemainingLabel(row));
        footer.setAlignment(Pos.CENTER_LEFT);

        VBox rowBox = new VBox(8, header, progressBar, footer);
        rowBox.getStyleClass().add("budget-progress-row");
        return rowBox;
    }

    /**
     * Creates a label that shows either the remaining or exceeded amount for a category.
     *
     * @param row progress data for the category
     * @return label with colour-coded text (green = within budget, red = over budget)
     */
    private Label createRemainingLabel(BudgetCategoryProgress row) {
        BigDecimal remaining = row.remainingAmount();
        Label label = new Label(remaining.compareTo(BigDecimal.ZERO) >= 0
            ? "Verfügbar: CHF " + formatCurrency(remaining)
            : "Überschritten: CHF " + formatCurrency(remaining.abs()));
        label.getStyleClass().add(row.isOverBudget() ? "budget-over-budget-label" : "budget-normal-label");
        return label;
    }

    /**
     * Creates a flexible spacer region that grows horizontally inside an {@link javafx.scene.layout.HBox}.
     *
     * @return a {@link Region} configured with {@code HGrow.ALWAYS}
     */
    private Region createSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    /** Applies role-dependent visibility and text to header labels and action buttons. */
    private void applyRoleView() {
        if (welcomeTitleLabel != null) {
            String displayName = username == null || username.isBlank() ? userRole.getDisplayName() : username;
            welcomeTitleLabel.setText("Willkommen, " + displayName);
        }

        if (welcomeSubtitleLabel != null) {
            welcomeSubtitleLabel.setText(getSubtitleForRole());
        }

        boolean allowedForCashier = userRole == UserRole.KASSIERER || userRole == UserRole.ADMIN;

        if (expenseButton != null) {
            boolean allowed = userRole == UserRole.MITGLIED || allowedForCashier;
            expenseButton.setDisable(!allowed);
            expenseButton.setVisible(true);
            expenseButton.setManaged(true);
        }

        if (budgetButton != null) {
            budgetButton.setDisable(!allowedForCashier);
            budgetButton.setVisible(true);
            budgetButton.setManaged(true);
        }

        if (categoryButton != null) {
            categoryButton.setDisable(!allowedForCashier);
            categoryButton.setVisible(true);
            categoryButton.setManaged(true);
        }

        if (financeReportButton != null) {
            financeReportButton.setDisable(!allowedForCashier);
            financeReportButton.setVisible(true);
            financeReportButton.setManaged(true);
        }

        if (standingOrdersButton != null) {
            standingOrdersButton.setDisable(!allowedForCashier);
            standingOrdersButton.setVisible(true);
            standingOrdersButton.setManaged(true);
        }
    }

    /**
     * Returns a role-specific subtitle text for the welcome area.
     *
     * @return subtitle text describing the user's permissions
     */
    private String getSubtitleForRole() {
        return switch (userRole) {
            case MITGLIED -> "Sie können Ausgaben erfassen.";
            case KASSIERER -> "Sie können Budgetpläne, Kategorien und Finanzübersicht verwalten.";
            case ADMIN -> "Sie haben Zugriff auf alle Funktionen.";
            case PRAESIDENT -> "Sie können Budgetpläne prüfen und genehmigen.";
        };
    }

    /**
     * Formats a {@link BigDecimal} as a plain decimal string with two decimal places.
     *
     * @param amount value to format
     * @return formatted string, e.g. {@code "1500.00"}
     */
    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Formats a plan's date range as a human-readable string.
     *
     * @param plan budget plan whose dates are formatted
     * @return string in the format {@code "d.M.yyyy - d.M.yyyy"}, or {@code "-"} for null dates
     */
    private String formatDateRange(BudgetPlan plan) {
        String start = plan.getStartDate() == null ? "-" : plan.getStartDate().format(DATE_FORMAT);
        String end = plan.getEndDate() == null ? "-" : plan.getEndDate().format(DATE_FORMAT);
        return start + " - " + end;
    }

    /**
     * Shows an alert dialog with detailed information and a Soll-Ist comparison for the given plan.
     *
     * @param plan budget plan to display
     */
    private void showBudgetPlanDetails(BudgetPlan plan) {
        Alert alert = new Alert(Alert.AlertType.NONE);
        alert.setTitle("Budgetplan Details");
        alert.setHeaderText(plan.getTitle());

        GridPane metaGrid = new GridPane();
        metaGrid.setHgap(10);
        metaGrid.setVgap(8);

        metaGrid.add(new Label("Zeitraum:"), 0, 0);
        metaGrid.add(new Label(formatDateRange(plan)), 1, 0);
        metaGrid.add(new Label("Status:"), 0, 1);
        metaGrid.add(new Label(plan.getStatus().getDisplayName()), 1, 1);
        metaGrid.add(new Label("Gesamtbetrag:"), 0, 2);
        metaGrid.add(new Label("CHF " + formatCurrency(plan.computeTotal())), 1, 2);

        TextArea positionsArea = new TextArea(buildPositionsText(plan.getPositions()));
        positionsArea.setEditable(false);
        positionsArea.setWrapText(false);
        positionsArea.setPrefRowCount(8);

        VBox content = new VBox(12,
                new Label("Planinformationen"),
                metaGrid,
                new Label("Soll-Ist-Vergleich pro Kategorie"),
                positionsArea);
        content.setPadding(new Insets(8, 0, 0, 0));

        alert.getDialogPane().setContent(content);
        alert.getDialogPane().setPrefWidth(560);
        alert.getButtonTypes().setAll(new ButtonType("Schliessen", ButtonBar.ButtonData.OK_DONE));
        alert.showAndWait();
    }

    /**
     * Builds a multi-line text representation of all budget positions.
     *
     * @param positions list of positions to format; may be {@code null} or empty
     * @return formatted string with one {@code "category: CHF amount"} line per position,
     *         or a placeholder message when the list is empty
     */
    private String buildPositionsText(List<BudgetPosition> positions) {
        if (positions == null || positions.isEmpty()) {
            return "Keine Positionen vorhanden.";
        }

        StringBuilder builder = new StringBuilder();
        for (BudgetPosition position : positions) {
            builder.append(position.getCategory())
                    .append(": ")
                    .append("CHF ").append(formatCurrency(position.getTargetAmount()))
                    .append(System.lineSeparator());
        }
        return builder.toString();
    }

    /**
     * Shows an information alert dialog.
     *
     * @param title   dialog title and header text
     * @param message body text to display
     */
    private void showInfoMessage(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
