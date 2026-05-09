package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.io.IOException;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.BudgetApplication;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ControllerFactory;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.AuthenticatedUser;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Main Application Controller.
 *
 * Manages the BorderPane shell (header + content area). Loads child views into
 * the center StackPane and exposes navigation methods called by child controllers.
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 18.04.2026
 */
public class MainController {

    @FXML private Label      usernameLabel;
    @FXML private Label      roleLabel;
    @FXML private Button     logoutButton;
    @FXML private StackPane  contentContainer;

    private String currentUsername = "";
    private UserRole currentRole = UserRole.MITGLIED;
    private BudgetPlan selectedPlan;

    private ControllerFactory controllerFactory;

    @FXML
    public void initialize() {
        updateHeader();
        if (controllerFactory != null) {
            loadDashboardView();
        }
    }

    @FXML
    public void loadDashboardView() {
        try {
            switch (currentRole) {
                case MITGLIED -> {
                    if (selectedPlan == null) {
                        loadProjectSelectionView();
                    } else {
                        loadDashboardView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/dashboard/mitglied-dashboard-view.fxml");
                    }
                }
                case KASSIERER -> loadDashboardView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/dashboard/kassierer-dashboard-view.fxml");
                case ADMIN -> loadDashboardView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/dashboard/admin-dashboard-view.fxml");
                case PRAESIDENT -> loadDashboardView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/dashboard/praesident-dashboard-view.fxml");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadProjectSelectionView() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/auth/project-selection-view.fxml"));
        if (controllerFactory != null) {
            loader.setControllerFactory(controllerFactory);
        }
        Node view = loader.load();
        ProjectSelectionController controller = loader.getController();
        controller.setMainController(this);
        
        contentContainer.getChildren().clear();
        contentContainer.getChildren().add(view);
    }

    public void loadMemberDashboardViewAfterSelection() {
        try {
            loadDashboardView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/dashboard/mitglied-dashboard-view.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadDashboardView(String fxmlPath) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
        if (controllerFactory != null) {
            loader.setControllerFactory(controllerFactory);
        }
        Node view = loader.load();
        Object controller = loader.getController();
        if (controller instanceof DashboardController dashboardController) {
            dashboardController.setMainController(this);
            dashboardController.setUserContext(currentUsername, currentRole);
        } else if (controller instanceof MemberDashboardController memberDashboardController) {
            memberDashboardController.setMainController(this);
            memberDashboardController.setUserContext(currentUsername, currentRole);
        } else if (controller instanceof PresidentDashboardController presidentDashboardController) {
            presidentDashboardController.setMainController(this);
            presidentDashboardController.setUserContext(currentUsername, currentRole);
        } else if (controller instanceof ProjectSelectionController projectSelectionController) {
            projectSelectionController.setMainController(this);
        }
        if (controller instanceof Cancellable cancellable) {
            cancellable.setOnCancel(this::loadDashboardView);
        }
        contentContainer.getChildren().clear();
        contentContainer.getChildren().add(view);
    }

    @FXML
    public void loadExpenseView() {
        loadExpenseView(selectedPlan != null ? selectedPlan.getId() : null);
    }

    public void loadExpenseView(String planId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/transactions/expense-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            ExpenseController controller = loader.getController();
            controller.setMainController(this);
            controller.setOnCancel(this::loadDashboardView);
            String activePlanId = planId != null ? planId : (selectedPlan != null ? selectedPlan.getId() : null);
            if (activePlanId != null) controller.preselectPlan(activePlanId);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadIncomeView() {
        loadIncomeView(selectedPlan != null ? selectedPlan.getId() : null);
    }

    public void loadIncomeView(String planId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/transactions/income-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            IncomeController controller = loader.getController();
            controller.setMainController(this);
            controller.setOnCancel(this::loadDashboardView);
            String activePlanId = planId != null ? planId : (selectedPlan != null ? selectedPlan.getId() : null);
            if (activePlanId != null) controller.preselectPlan(activePlanId);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadCategoryView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/management/category-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            CategoryController controller = loader.getController();
            controller.setUserRole(currentRole);
            controller.setOnCancel(this::loadDashboardView);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadBudgetPlanView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/budget/budget-plan-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            BudgetPlanController controller = loader.getController();
            controller.setUserContext(currentUsername, currentRole);
            controller.setOnCancel(this::loadDashboardView);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadFinancialReportView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/transactions/financial-report-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            FinancialReportController controller = loader.getController();
            controller.setOnCancel(this::loadDashboardView);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadStandingOrderView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/management/standing-order-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            StandingOrderController controller = loader.getController();
            controller.setUserContext(currentUsername);
            controller.setOnCancel(this::loadDashboardView);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadAuditReviewView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/transactions/audit-review-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            AuditReviewController controller = loader.getController();
            controller.setUserContext(currentUsername, currentRole);
            controller.setOnCancel(this::loadDashboardView);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadBudgetPlanOverviewView() {
        try {
            loadDashboardView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/dashboard/praesident-dashboard-view.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            if (controllerFactory != null) {
                loader.setControllerFactory(controllerFactory);
            }
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            Object controller = loader.getController();
            
            if (controller instanceof ExpenseController expenseController) {
                expenseController.setMainController(this);
            } else if (controller instanceof IncomeController incomeController) {
                incomeController.setMainController(this);
            }
            
            if (controller instanceof Cancellable cancellable) {
                cancellable.setOnCancel(this::loadDashboardView);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private Stage getCurrentStage() {
        Window window = logoutButton != null ? logoutButton.getScene().getWindow() : null;
        return window instanceof Stage stage ? stage : null;
    }

    @FXML
    private void onLogoutClicked() {
        try {
            FXMLLoader loader = new FXMLLoader(BudgetApplication.class.getResource("views/auth/login-view.fxml"));
            if (controllerFactory != null) {
                loader.setControllerFactory(controllerFactory);
            }
            Scene scene = new Scene(loader.load(), 460, 420);
            String stylesheetResource = BudgetApplication.class.getResource("styles.css").toExternalForm();
            scene.getStylesheets().add(stylesheetResource);

            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setTitle("BudgetPlan – Login");
            stage.setScene(scene);
            stage.setMaximized(false);
            stage.show();
        } catch (IOException e) {
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.close();
        }
    }

    public void setControllerFactory(ControllerFactory controllerFactory) {
        this.controllerFactory = controllerFactory;
    }

    public void setUser(AuthenticatedUser user) {
        this.currentUsername = user.getUsername();
        this.currentRole = user.getRole();
        updateHeader();
        if (contentContainer != null) {
            loadDashboardView();
        }
    }

    public UserRole getCurrentRole() {
        return currentRole;
    }

    public BudgetPlan getSelectedPlan() {
        return selectedPlan;
    }

    public void setSelectedPlan(BudgetPlan selectedPlan) {
        this.selectedPlan = selectedPlan;
    }

    /**
     * Opens a modal dialog for budget plan submission.
     */
    public void openBudgetDialog() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/budget/budget-dialog-view.fxml"));
            if (controllerFactory != null) {
                loader.setControllerFactory(controllerFactory);
            }
            Stage dialogStage = new Stage();
            dialogStage.setTitle("Budgetplan einreichen");
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(getCurrentStage());
            Scene scene = new Scene(loader.load());
            String stylesheetResource = BudgetApplication.class.getResource("styles.css").toExternalForm();
            scene.getStylesheets().add(stylesheetResource);
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void updateHeader() {
        if (usernameLabel != null) {
            usernameLabel.setText(currentUsername == null || currentUsername.isBlank() ? "" : currentUsername);
        }
        if (roleLabel != null) {
            roleLabel.setText(currentRole.getDisplayName());
        }
    }
}