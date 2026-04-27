package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.io.File;
import java.io.UncheckedIOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetCategoryProgress;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetDashboardSnapshot;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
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
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;

/**
 * Controller for the main dashboard view.
 *
 * <p>Renders KPI cards, the category progress overview, and the recent
 * transaction table. Budget submission is delegated to the modal dialog.</p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 2.0
 * @since 18.04.2026
 */
public class DashboardController implements Initializable {

    @FXML private Label welcomeTitleLabel;
    @FXML private Label welcomeSubtitleLabel;
    @FXML private Button expenseButton;
    @FXML private Button incomeButton;
    @FXML private Button csvImportButton;
    @FXML private Button budgetPlanButton;
    @FXML private Button categoryButton;
    @FXML private ComboBox<BudgetPlan> planSelectorCombo;
    @FXML private Button budgetOverviewButton;
    @FXML private FlowPane kpiCardsPane;
    @FXML private VBox budgetRowsContainer;
    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;
    @FXML private TableColumn<Transaction, String> descriptionColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> eventColumn;
    @FXML private TableColumn<Transaction, Double> amountColumn;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d.M.yyyy");
    private static final String PROJECT_SEPARATOR = " | Projekt: ";

    private final TransactionService transactionService;
    private final BudgetPlanService budgetPlanService;
    private MainController mainController;
    private String username = "";
    private UserRole userRole = UserRole.MITGLIED;

    /** Plan-ID → Anzeigename für die Event-Spalte. */
    private final Map<String, String> planIdToDisplay = new HashMap<>();

    public DashboardController(TransactionService transactionService, BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService = budgetPlanService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadPlanIndex();
        initializeTableColumns();
        refreshDashboardData();
        applyRoleView();
    }

    private void loadPlanIndex() {
        planIdToDisplay.clear();

        List<BudgetPlan> plans = budgetPlanService.loadAll();
        if (plans == null) {
            return;
        }

        for (BudgetPlan plan : plans) {
            String display = plan.getEvent() != null && !plan.getEvent().isBlank()
                    ? plan.getEvent()
                    : plan.getTitle();

            planIdToDisplay.put(plan.getId(), display);
        }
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
    private void onLoadExpenseView() {
        if (mainController != null) {
            mainController.loadExpenseView(selectedPlanId());
        }
    }

    @FXML
    private void onLoadIncomeView() {
        if (mainController != null) {
            mainController.loadIncomeView(selectedPlanId());
        }
    }

    private String selectedPlanId() {
        BudgetPlan selected = planSelectorCombo != null ? planSelectorCombo.getValue() : null;
        return selected != null ? selected.getId() : null;
    }

    @FXML
    private void onCsvImport() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("CSV-Datei importieren");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV-Dateien", "*.csv")
        );

        Window window = csvImportButton.getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(window);

        if (selectedFile == null) {
            return;
        }

        try {
            String resultMessage = transactionService.importFromCsv(selectedFile.toPath());

            refreshDashboardData();
            showImportSuccess(resultMessage);
        } catch (IllegalArgumentException | UncheckedIOException e) {
            showImportError(e.getMessage());
        }
    }

    @FXML
    private void onLoadBudgetPlanView() {
        if (mainController != null) {
            mainController.loadBudgetPlanView();
        }
    }

    private void initPlanSelector() {
        if (planSelectorCombo == null) return;

        List<BudgetPlan> plans = budgetPlanService.loadAll();
        if (plans.isEmpty()) return;

        planSelectorCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(BudgetPlan p) {
                if (p == null) return "";
                String status = switch (p.getStatus()) {
                    case PENDING  -> "ausstehend";
                    case REJECTED -> "abgelehnt";
                    case APPROVED -> "genehmigt";
                };
                return p.getTitle() + " (" + status + ")";
            }
            @Override
            public BudgetPlan fromString(String s) { return null; }
        });

        planSelectorCombo.setItems(FXCollections.observableArrayList(plans));

        // Vorauswahl: zuletzt genehmigter Plan (wie die bisherige Logik)
        plans.stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .max(Comparator.comparing(BudgetPlan::getStartDate))
                .ifPresent(p -> planSelectorCombo.setValue(p));

        planSelectorCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) refreshBudgetOverviewForPlan(newVal);
        });
    }

    @FXML
    private void onLoadCategoryView() {
        if (mainController != null) {
            mainController.loadCategoryView();
        }
    }

    @FXML
    private void onLoadBudgetOverviewView() {
        if (mainController != null) {
            mainController.loadBudgetPlanOverviewView();
        }
    }

    private void initializeTableColumns() {
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DATE_FORMAT));
            }
        });

        descriptionColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(extractDescription(cellData.getValue())));

        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        categoryColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label badge = new Label(item);
                    badge.getStyleClass().add("category-badge");
                    setText(null);
                    setGraphic(badge);
                }
            }
        });

        eventColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(extractEvent(cellData.getValue())));

        amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        amountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }

                Transaction transaction = getTableView().getItems().get(getIndex());

                if (transaction.getType() == TransactionType.EXPENSE) {
                    setText(String.format(Locale.GERMAN, "-CHF %.2f", item));
                    setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-alignment: center-right;");
                } else {
                    setText(String.format(Locale.GERMAN, "+CHF %.2f", item));
                    setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-alignment: center-right;");
                }
            }
        });
    }

    private void refreshDashboardData() {
        loadPlanIndex();
        loadTransactions();
        refreshBudgetOverview();
        initPlanSelector();
    }

    private void refreshBudgetOverview() {
        if (kpiCardsPane == null || budgetRowsContainer == null) {
            return;
        }

        BudgetDashboardSnapshot snapshot = budgetPlanService.buildDashboardSnapshot(
                transactionService.loadAll());

        kpiCardsPane.getChildren().setAll(
                createKpiCard(
                        "Gesamtbudget",
                        formatCurrency(snapshot.totalBudget()),
                        "Aktiver Budgetplan: " + snapshot.planName(),
                        "kpi-card-budget"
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
                        "Aktuell wartende Budgetpläne",
                        "kpi-card-warning"
                )
        );

        budgetRowsContainer.getChildren().setAll(
                snapshot.categoryProgresses().stream()
                        .map(this::createProgressRow)
                        .toList()
        );
    }

    private void refreshBudgetOverviewForPlan(BudgetPlan plan) {
        if (kpiCardsPane == null || budgetRowsContainer == null) return;

        BudgetDashboardSnapshot snapshot = budgetPlanService.buildDashboardSnapshotForPlan(
                plan, transactionService.loadAll());

        kpiCardsPane.getChildren().setAll(
                createKpiCard(
                        "Gesamtbudget",
                        formatCurrency(snapshot.totalBudget()),
                        "Budgetplan: " + snapshot.planName(),
                        "kpi-card-budget"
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
                        "Aktuell wartende Budgetpläne",
                        "kpi-card-warning"
                )
        );

        budgetRowsContainer.getChildren().setAll(
                snapshot.categoryProgresses().stream()
                        .map(this::createProgressRow)
                        .toList()
        );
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

        Label amountLabel = new Label(String.format(
                Locale.GERMAN,
                "CHF %.2f / CHF %.2f",
                row.actualAmount(),
                row.plannedAmount()
        ));
        amountLabel.getStyleClass().add("budget-row-amount");

        HBox header = new HBox(12, categoryLabel, createSpacer(), amountLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        ProgressBar progressBar = new ProgressBar(Math.min(row.utilizationRatio(), 1.0));
        progressBar.getStyleClass().add("budget-progress-bar");
        progressBar.getStyleClass().add(row.isOverBudget() ? "over-budget" : "within-budget");
        HBox.setHgrow(progressBar, Priority.ALWAYS);
        progressBar.setMaxWidth(Double.MAX_VALUE);

        Label percentLabel = new Label(String.format(
                Locale.GERMAN,
                "%d%%",
                Math.round(row.utilizationRatio() * 100)
        ));
        percentLabel.getStyleClass().add(
                row.isOverBudget() ? "budget-over-budget-label" : "budget-normal-label"
        );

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

        label.getStyleClass().add(
                row.isOverBudget() ? "budget-over-budget-label" : "budget-normal-label"
        );

        return label;
    }

    private Region createSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void applyRoleView() {
        if (welcomeTitleLabel != null) {
            String displayName = username == null || username.isBlank()
                    ? userRole.getDisplayName()
                    : username;

            welcomeTitleLabel.setText("Willkommen, " + displayName);
        }

        if (welcomeSubtitleLabel != null) {
            welcomeSubtitleLabel.setText(getSubtitleForRole());
        }

        if (expenseButton != null) {
            boolean allowed = userRole == UserRole.MITGLIED
                    || userRole == UserRole.KASSIERER
                    || userRole == UserRole.ADMIN;
            expenseButton.setDisable(!allowed);
            expenseButton.setVisible(true);
            expenseButton.setManaged(true);
        }

        if (incomeButton != null) {
            boolean allowed = userRole == UserRole.KASSIERER
                    || userRole == UserRole.ADMIN;
            incomeButton.setDisable(!allowed);
            incomeButton.setVisible(true);
            incomeButton.setManaged(true);
        }

        if (csvImportButton != null) {
            boolean allowed = userRole == UserRole.ADMIN;
            csvImportButton.setDisable(!allowed);
            csvImportButton.setVisible(true);
            csvImportButton.setManaged(true);
        }

        if (budgetPlanButton != null) {
            boolean allowed = userRole == UserRole.KASSIERER
                    || userRole == UserRole.ADMIN;
            budgetPlanButton.setDisable(!allowed);
            budgetPlanButton.setVisible(true);
            budgetPlanButton.setManaged(true);
        }

        if (categoryButton != null) {
            boolean allowed = userRole == UserRole.KASSIERER
                    || userRole == UserRole.ADMIN;
            categoryButton.setDisable(!allowed);
            categoryButton.setVisible(true);
            categoryButton.setManaged(true);
        }

        if (budgetOverviewButton != null) {
            boolean allowed = userRole == UserRole.PRAESIDENT
                    || userRole == UserRole.ADMIN;
            budgetOverviewButton.setDisable(!allowed);
            budgetOverviewButton.setVisible(true);
            budgetOverviewButton.setManaged(true);
        }
    }

    private String getSubtitleForRole() {
        return switch (userRole) {
            case MITGLIED -> "Sie können Ausgaben erfassen.";
            case KASSIERER -> "Sie können Einnahmen, Kategorien und Budgetpläne verwalten.";
            case ADMIN -> "Sie haben Zugriff auf alle Funktionen.";
            case PRAESIDENT -> "Sie können Budgetpläne prüfen und genehmigen.";
        };
    }

    private void loadTransactions() {
        if (transactionTable == null) {
            return;
        }

        List<Transaction> all = transactionService.loadAll();

        if (all == null) {
            all = List.of();
        }

        all = all.stream()
                .sorted(Comparator.comparing(
                        Transaction::getDate,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .toList();

        transactionTable.setItems(FXCollections.observableArrayList(all));
    }

    private String extractDescription(Transaction transaction) {
        String description = transaction.getDescription();

        if (description == null || description.isBlank()) {
            return "-";
        }

        if (transaction.getType() == TransactionType.INCOME
                && description.contains(PROJECT_SEPARATOR)) {
            return description.substring(0, description.indexOf(PROJECT_SEPARATOR));
        }

        return description;
    }

    private String extractEvent(Transaction transaction) {
        String planId = transaction.getBudgetPlanId();

        if (planId != null && !planId.isBlank()) {
            return planIdToDisplay.getOrDefault(planId, "-");
        }

        String description = transaction.getDescription();

        if (description != null
                && transaction.getType() == TransactionType.INCOME
                && description.contains(PROJECT_SEPARATOR)) {
            return description.substring(description.indexOf(PROJECT_SEPARATOR) + PROJECT_SEPARATOR.length());
        }

        return "-";
    }

    private String formatCurrency(double amount) {
        return String.format(Locale.GERMAN, "CHF %.2f", amount);
    }

    /**
     * Shows the CSV import result after a successful import attempt.
     *
     * @param message import summary returned by the service
     */
    private void showImportSuccess(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("CSV-Import");
        alert.setHeaderText("CSV-Import abgeschlossen");
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Shows an error message if the CSV import could not be started or completed.
     *
     * @param message error message to display
     */
    private void showImportError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("CSV-Import");
        alert.setHeaderText("CSV-Import fehlgeschlagen");
        alert.setContentText(message);
        alert.showAndWait();
    }
}