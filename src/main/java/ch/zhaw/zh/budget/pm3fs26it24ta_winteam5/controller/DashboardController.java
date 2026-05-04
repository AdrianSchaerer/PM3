package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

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
    @FXML private TableColumn<BudgetPlan, Double> planAmountColumn;
    @FXML private TableColumn<BudgetPlan, Void> planActionColumn;

    private final TransactionService transactionService;
    private final BudgetPlanService budgetPlanService;

    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();
    private final Map<String, String> planIdToDisplay = new LinkedHashMap<>();

    private MainController mainController;
    private String username = "";
    private UserRole userRole = UserRole.MITGLIED;
    private String selectedPlanId = null;

    public DashboardController(TransactionService transactionService, BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService = budgetPlanService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializePlanSelectionCombo();
        initializeBudgetPlansTable();
        refreshDashboardData();
        applyRoleView();
    }

    public void setUserContext(String username, UserRole userRole) {
        this.username = username;
        this.userRole = userRole;
        applyRoleView();
        refreshDashboardData();
    }

    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    @FXML
    private void onOpenBudgetDialog() {
        if (mainController != null) {
            mainController.openBudgetDialog();
            refreshDashboardData();
        }
    }

    @FXML
    private void onLoadExpenseView() {
        if (mainController != null) {
            mainController.loadExpenseView();
        }
    }

    @FXML
    private void onLoadCategoryView() {
        if (mainController != null) {
            mainController.loadCategoryView();
        }
    }

    @FXML
    private void onFinanceReport() {
        showInfoMessage("Finanzbericht", "Die Ansicht 'Finanzbericht' wird in einem nächsten Schritt ergänzt.");
    }

    @FXML
    private void onStandingOrders() {
        showInfoMessage("Daueraufträge", "Die Ansicht 'Daueraufträge' wird in einem nächsten Schritt ergänzt.");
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

    @FXML
    private void onLoadBudgetPlanView() {
        if (mainController != null) {
            mainController.loadBudgetPlanView();
        }
    }

    @FXML
    private void onLoadBudgetOverviewView() {
        if (mainController != null) {
            mainController.loadBudgetPlanOverviewView();
        }
    }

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
            protected void updateItem(Double amount, boolean empty) {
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

    private void initializePlanSelectionCombo() {
        if (planSelectionCombo == null) {
            return;
        }

        planDisplayToId.clear();
        planIdToDisplay.clear();

        List<BudgetPlan> plans = budgetPlanService.loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .toList();

        // Meta-Option: Übersicht aller Pläne
        String allPlansLabel = "– Übersicht aller Pläne –";
        planDisplayToId.put(allPlansLabel, "");
        planIdToDisplay.put("", allPlansLabel);

        // Reale Pläne hinzufügen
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
        planSelectionCombo.setValue(allPlansLabel);
        planSelectionCombo.setOnAction(event -> onPlanSelectionChanged());
    }

    private void onPlanSelectionChanged() {
        String selected = planSelectionCombo.getValue();
        selectedPlanId = (selected != null) ? planDisplayToId.get(selected) : "";
        refreshBudgetOverview();
        refreshBudgetPlansTable();
    }

    private void refreshDashboardData() {
        refreshBudgetOverview();
        refreshBudgetPlansTable();
    }

    private void refreshBudgetOverview() {
        if (kpiCardsPane == null || budgetRowsContainer == null) {
            return;
        }

        BudgetDashboardSnapshot snapshot;
        if (selectedPlanId != null && !selectedPlanId.isBlank()) {
            // Spezifischer Plan wurde ausgewählt
            BudgetPlan plan = budgetPlanService.loadById(selectedPlanId);
            if (plan != null) {
                snapshot = budgetPlanService.buildDashboardSnapshotForPlan(plan, transactionService.loadAll());
            } else {
                // Fallback auf allgemeinen Snapshot, falls Plan nicht gefunden
                snapshot = budgetPlanService.buildDashboardSnapshot(transactionService.loadAll());
            }
        } else {
            // Alle Pläne - allgemeiner Snapshot
            snapshot = budgetPlanService.buildDashboardSnapshot(transactionService.loadAll());
        }

        kpiCardsPane.getChildren().setAll(
                createKpiCard(
                        "Gesamtbudget",
                        formatCurrency(snapshot.totalBudget()),
                        selectedPlanId == null || selectedPlanId.isBlank()
                                ? "Übersicht aller genehmigten Pläne"
                                : "Aktiver Budgetplan: " + snapshot.planName(),
                        "kpi-card-budget"
                ),
                createKpiCard(
                        "Ausgaben aktuell",
                        formatCurrency(snapshot.totalSpent()),
                        selectedPlanId == null || selectedPlanId.isBlank()
                                ? "Gesamtausgaben aller Pläne"
                                : "Ausgaben im Plan: " + snapshot.planName(),
                        "kpi-card-warning"
                ),
                createKpiCard(
                        "Verfügbar",
                        formatCurrency(snapshot.availableBudget()),
                        "Budget nach aktuellen Ausgaben",
                        snapshot.availableBudget() < 0 ? "kpi-card-danger" : "kpi-card-success"
                ),
                createKpiCard(
                        "Offene Anträge",
                        Integer.toString(snapshot.openRequests()),
                        selectedPlanId == null || selectedPlanId.isBlank()
                                ? "Aktuell wartende Budgetpläne (alle)"
                                : "Offene Anträge",
                        "kpi-card-warning"
                )
        );

        budgetRowsContainer.getChildren().setAll(
                snapshot.categoryProgresses().stream()
                        .map(this::createProgressRow)
                        .toList()
        );
    }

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

    private VBox createProgressRow(BudgetCategoryProgress row) {
        Label categoryLabel = new Label(row.category());
        categoryLabel.getStyleClass().add("budget-row-title");

        Label amountLabel = new Label(String.format(Locale.GERMAN, "CHF %.2f / CHF %.2f", row.actualAmount(), row.plannedAmount()));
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

    private Label createRemainingLabel(BudgetCategoryProgress row) {
        double remaining = row.remainingAmount();
        Label label = new Label(remaining >= 0
                ? String.format(Locale.GERMAN, "Verfügbar: CHF %.2f", remaining)
                : String.format(Locale.GERMAN, "Überschritten: CHF %.2f", Math.abs(remaining)));
        label.getStyleClass().add(row.isOverBudget() ? "budget-over-budget-label" : "budget-normal-label");
        return label;
    }

    private Region createSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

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

    private String getSubtitleForRole() {
        return switch (userRole) {
            case MITGLIED -> "Sie können Ausgaben erfassen.";
            case KASSIERER -> "Sie können Budgetpläne, Kategorien und Finanzübersicht verwalten.";
            case ADMIN -> "Sie haben Zugriff auf alle Funktionen.";
            case PRAESIDENT -> "Sie können Budgetpläne prüfen und genehmigen.";
        };
    }

    private String formatCurrency(double amount) {
        return String.format(Locale.GERMAN, "CHF %.2f", amount);
    }

    private String formatDateRange(BudgetPlan plan) {
        String start = plan.getStartDate() == null ? "-" : plan.getStartDate().format(DATE_FORMAT);
        String end = plan.getEndDate() == null ? "-" : plan.getEndDate().format(DATE_FORMAT);
        return start + " - " + end;
    }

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
        metaGrid.add(new Label(formatCurrency(plan.computeTotal())), 1, 2);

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

    private String buildPositionsText(List<BudgetPosition> positions) {
        if (positions == null || positions.isEmpty()) {
            return "Keine Positionen vorhanden.";
        }

        StringBuilder builder = new StringBuilder();
        for (BudgetPosition position : positions) {
            builder.append(position.getCategory())
                    .append(": ")
                    .append(formatCurrency(position.getTargetAmount()))
                    .append(System.lineSeparator());
        }
        return builder.toString();
    }

    private void showInfoMessage(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
