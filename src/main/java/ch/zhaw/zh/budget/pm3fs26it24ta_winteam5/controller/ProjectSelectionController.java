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
 *
 * <p>Displays all approved budget plans and allows the member to pick one as
 * their active project context before navigating to the member dashboard.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class ProjectSelectionController implements Initializable {

    /** List view displaying all approved budget plans. */
    @FXML private ListView<BudgetPlan> projectListView;

    /** Service used to load and filter budget plans. */
    private final BudgetPlanService budgetPlanService;

    /** Reference to the shell controller for navigation callbacks. */
    private MainController mainController;

    /**
     * Creates the controller with its required service dependency.
     *
     * @param budgetPlanService service used to load available budget plans
     */
    public ProjectSelectionController(BudgetPlanService budgetPlanService) {
        this.budgetPlanService = budgetPlanService;
    }

    /**
     * Injects the main controller so this controller can trigger navigation.
     *
     * @param mainController the application shell controller
     */
    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    /**
     * Configures the list cell factory and loads approved plans on startup.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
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

    /** Fetches all approved plans from the service and populates the list view. */
    private void reloadPlans() {
        List<BudgetPlan> approvedPlans = budgetPlanService.loadAll().stream()
                .filter(plan -> plan.getStatus() == BudgetStatus.APPROVED)
                .toList();
        projectListView.setItems(FXCollections.observableArrayList(approvedPlans));
        if (!approvedPlans.isEmpty()) {
            projectListView.getSelectionModel().selectFirst();
        }
    }

    /** Validates that a plan is selected and navigates to the member dashboard. */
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

    /** Navigates back to the default dashboard view without selecting a plan. */
    @FXML
    private void onCancelClicked() {
        if (mainController != null) {
            mainController.loadDashboardView();
        }
    }
}

