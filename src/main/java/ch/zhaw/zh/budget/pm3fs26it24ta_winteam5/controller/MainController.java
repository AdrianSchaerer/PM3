package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.io.IOException;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.BudgetApplication;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ControllerFactory;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.AuthenticatedUser;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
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
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/dashboard-view.fxml"));
            if (controllerFactory != null) {
                loader.setControllerFactory(controllerFactory);
            }
            Node view = loader.load();
            DashboardController dashboardController = loader.getController();
            dashboardController.setMainController(this);
            dashboardController.setUserContext(currentUsername, currentRole);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(view);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadExpenseView() {
        loadExpenseView(null);
    }

    public void loadExpenseView(String planId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/expense-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            ExpenseController controller = loader.getController();
            controller.setOnCancel(this::loadDashboardView);
            if (planId != null) controller.preselectPlan(planId);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadIncomeView() {
        loadIncomeView(null);
    }

    public void loadIncomeView(String planId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/income-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            IncomeController controller = loader.getController();
            controller.setOnCancel(this::loadDashboardView);
            if (planId != null) controller.preselectPlan(planId);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadCategoryView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/category-view.fxml"));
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
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/budget-plan-view.fxml"));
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

    @FXML
    public void loadBudgetPlanOverviewView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/budget-plan-overview-view.fxml"));
            if (controllerFactory != null) loader.setControllerFactory(controllerFactory);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            BudgetPlanOverviewController controller = loader.getController();
            controller.setUserContext(currentUsername, currentRole);
            controller.setOnCancel(this::loadDashboardView);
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
            FXMLLoader loader = new FXMLLoader(BudgetApplication.class.getResource("login-view.fxml"));
            if (controllerFactory != null) {
                loader.setControllerFactory(controllerFactory);
            }
            Scene scene = new Scene(loader.load(), 460, 420);
            String stylesheetResource = BudgetApplication.class.getResource("styles.css").toExternalForm();
            scene.getStylesheets().add(stylesheetResource);

            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setTitle("BudgetPlan – Login");
            stage.setScene(scene);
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

    private void updateHeader() {
        if (usernameLabel != null) {
            usernameLabel.setText(currentUsername == null || currentUsername.isBlank() ? "" : currentUsername);
        }
        if (roleLabel != null) {
            roleLabel.setText(currentRole.getDisplayName());
        }
    }
}
