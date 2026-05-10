package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.FinancialReportPdfExporter;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/**
 * Controller for the global financial report dashboard.
 *
 * <p>Accessible to KASSIERER and ADMIN. Supports filtering by approved budget
 * plan via a dropdown. Shows KPIs, a category pie chart, a monthly bar chart,
 * and recent transactions for the selected scope.</p>
 *
 * @author Team 5
 * @version 1.1
 * @since 04.05.2026
 */
public class FinancialReportController implements Initializable, Cancellable {

    private static final String ALL_PLANS_LABEL = "Alle Pläne";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d.M.yyyy");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MM/yy");

    @FXML private ComboBox<String> planCombo;
    @FXML private FlowPane kpiCardsPane;
    @FXML private PieChart categoryPieChart;
    @FXML private BarChart<String, Number> monthlyBarChart;
    @FXML private TableView<Transaction> recentTransactionsTable;
    @FXML private TableColumn<Transaction, String> txDateColumn;
    @FXML private TableColumn<Transaction, String> txCategoryColumn;
    @FXML private TableColumn<Transaction, String> txDescriptionColumn;
    @FXML private TableColumn<Transaction, String> txTypeColumn;
    @FXML private TableColumn<Transaction, String> txAmountColumn;

    private final TransactionService transactionService;
    private final BudgetPlanService budgetPlanService;

    /** display label → plan id; null id = "Alle Pläne" sentinel */
    private final Map<String, String> planDisplayToId = new LinkedHashMap<>();

    private Runnable onCancel;

    public FinancialReportController(TransactionService transactionService,
                                     BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService = budgetPlanService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initTableColumns();
        initPlanCombo();
        refresh();
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    @FXML
    private void onBack() {
        if (onCancel != null) onCancel.run();
    }

    @FXML
    private void onExportPdf() {
        String selectedLabel = planCombo.getValue();
        String selectedPlanId = planDisplayToId.get(selectedLabel);

        List<Transaction> active = transactionService.loadAll().stream()
                .filter(t -> t.getStatus() != TransactionStatus.CANCELLED)
                .filter(t -> selectedPlanId == null || selectedPlanId.equals(t.getBudgetPlanId()))
                .toList();

        FileChooser chooser = new FileChooser();
        chooser.setTitle("PDF speichern");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF-Dateien", "*.pdf"));
        String safePlan = selectedLabel.replaceAll("[^a-zA-Z0-9äöüÄÖÜ_\\- ]", "").trim();
        chooser.setInitialFileName("Finanzbericht_" + safePlan + "_"
                + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".pdf");

        Window window = planCombo.getScene().getWindow();
        File file = chooser.showSaveDialog(window);
        if (file == null) return;

        BigDecimal approvedBudget = computeApprovedBudget(selectedPlanId);

        try {
            FinancialReportPdfExporter.export(file, selectedLabel, active, approvedBudget);
            showInfo("PDF exportiert", "Bericht wurde gespeichert unter:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            showError("Export fehlgeschlagen", e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Initialisation helpers
    // -------------------------------------------------------------------------

    private void initPlanCombo() {
        planDisplayToId.put(ALL_PLANS_LABEL, null);

        budgetPlanService.loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .sorted(Comparator.comparing(BudgetPlan::getTitle))
                .forEach(p -> {
                    String label = p.getEvent() != null && !p.getEvent().isBlank()
                            ? p.getTitle() + " – " + p.getEvent()
                            : p.getTitle();
                    planDisplayToId.put(label, p.getId());
                });

        planCombo.setItems(FXCollections.observableArrayList(planDisplayToId.keySet()));
        planCombo.setValue(ALL_PLANS_LABEL);
        planCombo.setOnAction(e -> refresh());
    }

    private void initTableColumns() {
        txDateColumn.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getDate().format(DATE_FMT)));
        txCategoryColumn.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getCategory()));
        txDescriptionColumn.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getDescription()));
        txTypeColumn.setCellValueFactory(c ->
                new SimpleStringProperty(
                        c.getValue().getType() == TransactionType.INCOME ? "Einnahme" : "Ausgabe"));
        txAmountColumn.setCellValueFactory(c -> {
            Transaction t = c.getValue();
            String prefix = t.getType() == TransactionType.INCOME ? "+" : "−";
            return new SimpleStringProperty(prefix + formatCurrency(t.getAmount()));
        });
        txAmountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                boolean income = item.startsWith("+");
                setStyle("-fx-text-fill: " + (income ? "#16a34a" : "#dc2626")
                        + "; -fx-font-weight: bold; -fx-alignment: center-right;");
            }
        });
    }

    // -------------------------------------------------------------------------
    // Refresh – called on init and on every combo change
    // -------------------------------------------------------------------------

    private void refresh() {
        String selectedPlanId = planDisplayToId.get(planCombo.getValue());
        List<Transaction> active = transactionService.loadAll().stream()
                .filter(t -> t.getStatus() != TransactionStatus.CANCELLED)
                .filter(t -> selectedPlanId == null || selectedPlanId.equals(t.getBudgetPlanId()))
                .toList();

        BigDecimal approvedBudget = computeApprovedBudget(selectedPlanId);

        buildKpiCards(active, approvedBudget);
        buildPieChart(active);
        buildBarChart(active);
        buildTransactionTable(active);
    }

    private BigDecimal computeApprovedBudget(String planId) {
        if (planId != null) {
            BudgetPlan plan = budgetPlanService.loadById(planId);
            return plan != null ? plan.computeTotal() : BigDecimal.ZERO;
        }
        return budgetPlanService.loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .map(BudgetPlan::computeTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // -------------------------------------------------------------------------
    // Section builders – all driven by the filtered list
    // -------------------------------------------------------------------------

    private void buildKpiCards(List<Transaction> transactions, BigDecimal approvedBudget) {
        BigDecimal totalIncome = sum(transactions, TransactionType.INCOME);
        BigDecimal totalExpense = sum(transactions, TransactionType.EXPENSE);
        BigDecimal netBalance = totalIncome.subtract(totalExpense);

        kpiCardsPane.getChildren().setAll(
                createKpiCard("Genehmigtes Budget", formatCurrency(approvedBudget),
                        "Bewilligter Gesamtbetrag", "kpi-card-purple"),
                createKpiCard("Einnahmen", formatCurrency(totalIncome), "im gewählten Zeitraum", "kpi-card-success"),
                createKpiCard("Ausgaben", formatCurrency(totalExpense), "im gewählten Zeitraum", "kpi-card-warning"),
                createKpiCard("Bilanz", formatCurrency(netBalance), "Nettobetrag",
                    netBalance.compareTo(BigDecimal.ZERO) >= 0 ? "kpi-card-budget" : "kpi-card-danger"),
                createKpiCard("Transaktionen", String.valueOf(transactions.size()), "Aktive Buchungen", "kpi-card-budget")
        );
    }

    private void buildPieChart(List<Transaction> transactions) {
            Map<String, BigDecimal> byCategory = transactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        t -> t.getCategory() != null && !t.getCategory().isBlank()
                                ? t.getCategory() : "Sonstige",
                    Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));

        categoryPieChart.getData().clear();
        if (byCategory.isEmpty()) {
            categoryPieChart.setTitle("Keine Ausgaben vorhanden");
            return;
        }
        categoryPieChart.setTitle("");

        List<PieChart.Data> data = byCategory.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .map(e -> new PieChart.Data(e.getKey(), e.getValue().doubleValue()))
                .toList();

        categoryPieChart.setData(FXCollections.observableArrayList(data));
        categoryPieChart.setLabelsVisible(false);
        categoryPieChart.setLegendVisible(true);
    }

    private void buildBarChart(List<Transaction> transactions) {
        YearMonth current = YearMonth.now();

        XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
        incomeSeries.setName("Einnahmen");
        XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
        expenseSeries.setName("Ausgaben");

        for (int i = 5; i >= 0; i--) {
            YearMonth month = current.minusMonths(i);
            String label = month.format(MONTH_FMT);

                BigDecimal income = transactions.stream()
                    .filter(t -> t.getType() == TransactionType.INCOME
                            && t.getDate() != null
                            && YearMonth.from(t.getDate()).equals(month))
                    .map(Transaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal expense = transactions.stream()
                    .filter(t -> t.getType() == TransactionType.EXPENSE
                            && t.getDate() != null
                            && YearMonth.from(t.getDate()).equals(month))
                    .map(Transaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

                incomeSeries.getData().add(new XYChart.Data<>(label, income.doubleValue()));
                expenseSeries.getData().add(new XYChart.Data<>(label, expense.doubleValue()));
        }

        monthlyBarChart.getData().setAll(incomeSeries, expenseSeries);
    }

    private void buildTransactionTable(List<Transaction> transactions) {
        List<Transaction> sorted = transactions.stream()
                .filter(t -> t.getDate() != null)
                .sorted(Comparator.comparing(Transaction::getDate).reversed())
                .limit(15)
                .toList();

        recentTransactionsTable.setItems(FXCollections.observableArrayList(sorted));
    }

    // -------------------------------------------------------------------------
    // Utility
    // -------------------------------------------------------------------------

    private BigDecimal sum(List<Transaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private VBox createKpiCard(String title, String value, String detail, String styleClass) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("kpi-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("kpi-value");
        if ("kpi-card-danger".equals(styleClass)) {
            valueLabel.getStyleClass().add("kpi-value-danger");
        }

        Label detailLabel = new Label(detail);
        detailLabel.getStyleClass().add("kpi-detail");

        VBox card = new VBox(6, titleLabel, valueLabel, detailLabel);
        card.getStyleClass().addAll("card", "kpi-card", styleClass);
        card.setMinWidth(200);
        card.setPrefWidth(240);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
