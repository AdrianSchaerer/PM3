package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/**
 * Read-only overview of all submitted budget plans for the president.
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class BudgetPlanOverviewController implements Cancellable, Initializable {

    @FXML private TableView<BudgetPlan> budgetTable;
    @FXML private TableColumn<BudgetPlan, String> titleColumn;
    @FXML private TableColumn<BudgetPlan, String> eventColumn;
    @FXML private TableColumn<BudgetPlan, String> periodColumn;
    @FXML private TableColumn<BudgetPlan, String> totalColumn;
    @FXML private TableColumn<BudgetPlan, String> statusColumn;
    @FXML private TableColumn<BudgetPlan, String> createdByColumn;
    @FXML private Label summaryLabel;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final BudgetPlanService budgetPlanService;
    private Runnable onCancel;

    public BudgetPlanOverviewController(BudgetPlanService budgetPlanService) {
        this.budgetPlanService = budgetPlanService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initColumns();
        loadPlans();
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    @FXML
    private void onBackClicked() {
        if (onCancel != null) onCancel.run();
    }

    @FXML
    private void onRefreshClicked() {
        loadPlans();
    }

    private void initColumns() {
        titleColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getTitle()));

        eventColumn.setCellValueFactory(data -> {
            String event = data.getValue().getEvent();
            return new SimpleStringProperty(event == null || event.isBlank() ? "-" : event);
        });

        periodColumn.setCellValueFactory(data -> {
            BudgetPlan p = data.getValue();
            String period = p.getStartDate().format(DATE_FMT) + " – " + p.getEndDate().format(DATE_FMT);
            return new SimpleStringProperty(period);
        });

        totalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(String.format("CHF %.2f", data.getValue().computeTotal())));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatus().getDisplayName()));
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); return; }
                BudgetPlan plan = getTableView().getItems().get(getIndex());
                Label badge = new Label(item);
                badge.setStyle(badgeStyle(plan.getStatus()));
                setText(null);
                setGraphic(badge);
            }
        });

        createdByColumn.setCellValueFactory(data -> {
            String by = data.getValue().getCreatedBy();
            return new SimpleStringProperty(by == null || by.isBlank() ? "-" : by);
        });
    }

    private void loadPlans() {
        List<BudgetPlan> plans = budgetPlanService.loadAll();
        plans.sort(Comparator.comparing(BudgetPlan::getStatus)
                .thenComparing(p -> p.getStartDate()));
        budgetTable.setItems(FXCollections.observableArrayList(plans));

        long pending = plans.stream().filter(p -> p.getStatus() == BudgetStatus.PENDING).count();
        summaryLabel.setText("Total: " + plans.size() + " Budgetpläne  |  Ausstehend: " + pending);
    }

    private String badgeStyle(BudgetStatus status) {
        String color = switch (status) {
            case PENDING  -> "#f39c12";
            case APPROVED -> "#27ae60";
            case REJECTED -> "#e74c3c";
        };
        return "-fx-background-color: " + color + "22;" +
               "-fx-text-fill: " + color + ";" +
               "-fx-background-radius: 4;" +
               "-fx-padding: 2 8 2 8;" +
               "-fx-font-size: 11px;" +
               "-fx-font-weight: bold;";
    }
}
