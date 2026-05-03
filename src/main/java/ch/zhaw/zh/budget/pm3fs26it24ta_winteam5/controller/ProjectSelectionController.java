package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;

/**
 * Simple project selection view shown for members before opening the dashboard.
 */
public class ProjectSelectionController implements Initializable {

    @FXML private ListView<BudgetPlan> projectListView;

    private final BudgetPlanService budgetPlanService;
    private MainController mainController;

    public ProjectSelectionController(BudgetPlanService budgetPlanService) {
        this.budgetPlanService = budgetPlanService;
    }

    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (projectListView != null) {
            projectListView.setCellFactory(list -> new ListCell<>() {
                @Override
                protected void updateItem(BudgetPlan item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        return;
                    }
                    String status = item.getStatus() != null ? item.getStatus().getDisplayName() : BudgetStatus.PENDING.getDisplayName();
                    setText(item.getTitle() + " (" + status + ")");
                }
            });
        }
        reloadPlans();
    }

    private void reloadPlans() {
        List<BudgetPlan> approvedPlans = budgetPlanService.loadAll().stream()
                .filter(plan -> plan.getStatus() == BudgetStatus.APPROVED)
                .toList();
        projectListView.setItems(FXCollections.observableArrayList(approvedPlans));
        if (!approvedPlans.isEmpty()) {
            projectListView.getSelectionModel().selectFirst();
        }
    }

    @FXML
    private void onSelectClicked() {
        BudgetPlan selected = projectListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Projekt wählen");
            alert.setHeaderText("Bitte wählen Sie ein Projekt aus.");
            alert.showAndWait();
            return;
        }

        if (mainController != null) {
            mainController.setSelectedPlan(selected);
            mainController.loadMemberDashboardViewAfterSelection();
        }
    }

    @FXML
    private void onCancelClicked() {
        if (mainController != null) {
            mainController.loadDashboardView();
        }
    }
}

