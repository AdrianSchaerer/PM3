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

    /** Label displaying the current user's display name in the header. */
    @FXML private Label      usernameLabel;
    /** Label displaying the current user's role name in the header. */
    @FXML private Label      roleLabel;
    /** Logout button; also used as an anchor to resolve the current {@link Stage}. */
    @FXML private Button     logoutButton;
    /** Center pane that hosts the currently active child view. */
    @FXML private StackPane  contentContainer;

    /** Display name of the currently logged-in user. */
    private String currentUsername = "";
    /** Role of the currently logged-in user, used for role-specific dashboard routing. */
    private UserRole currentRole = UserRole.MITGLIED;
    /** Budget plan currently selected by a MITGLIED; {@code null} until the user picks a plan. */
    private BudgetPlan selectedPlan;

    /** Factory used to instantiate controllers with their service dependencies. */
    private ControllerFactory controllerFactory;

    /** Updates the header and loads the role-specific dashboard if the controller factory is ready. */
    @FXML
    public void initialize() {
        updateHeader();
        if (controllerFactory != null) {
            loadDashboardView();
        }
    }

    /**
     * Routes to the role-specific dashboard: project selection for MITGLIED without a plan,
     * the member dashboard for MITGLIED with a plan, or the Kassierer/Admin/Präsident dashboard.
     */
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

    /**
     * Loads the member dashboard view after the user has selected a budget plan.
     * Called by {@link ProjectSelectionController} once a plan is confirmed.
     */
    public void loadMemberDashboardViewAfterSelection() {
        try {
            loadDashboardView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/dashboard/mitglied-dashboard-view.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Loads a dashboard view from the given FXML path, injects the main-controller and
     * user-context into any recognised dashboard-controller type, and replaces the
     * content pane.
     *
     * @param fxmlPath classpath-relative FXML resource path for the dashboard view
     * @throws IOException if the FXML resource cannot be loaded
     */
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

    /**
     * Loads the expense entry view and pre-selects the given budget plan.
     *
     * @param planId ID of the budget plan to pre-select, or {@code null} to leave unselected
     */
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

    /**
     * Loads the income entry view and pre-selects the given budget plan.
     *
     * @param planId ID of the budget plan to pre-select, or {@code null} to leave unselected
     */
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

    /**
     * Loads the category management view into the content pane.
     * The current user role is forwarded to the {@link CategoryController}.
     */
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

    /**
     * Loads the budget plan management view into the content pane.
     * Username and role are forwarded to the {@link BudgetPlanController}.
     */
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

    /**
     * Loads the financial report view into the content pane.
     */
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

    /**
     * Loads the standing order management view into the content pane.
     * The current username is forwarded to the {@link StandingOrderController}.
     */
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

    /**
     * Loads the audit review view into the content pane.
     * Username and role are forwarded to the {@link AuditReviewController}.
     */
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

    /**
     * Loads the budget plan overview by delegating to the Präsident dashboard view.
     */
    @FXML
    public void loadBudgetPlanOverviewView() {
        try {
            loadDashboardView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/views/dashboard/praesident-dashboard-view.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Generic helper that loads an FXML view into the content pane, injects
     * the main-controller into transaction controllers, and wires the cancel
     * callback for {@link Cancellable} controllers.
     *
     * @param fxmlPath classpath-relative FXML resource path
     */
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

    /**
     * Sets the dependency-injection controller factory used when loading FXML views.
     *
     * @param controllerFactory the factory that creates controller instances with their services
     */
    public void setControllerFactory(ControllerFactory controllerFactory) {
        this.controllerFactory = controllerFactory;
    }

    /**
     * Sets the authenticated user, updates the header labels, and navigates to the
     * role-appropriate dashboard.
     *
     * @param user the authenticated user whose username and role are applied
     */
    public void setUser(AuthenticatedUser user) {
        this.currentUsername = user.getUsername();
        this.currentRole = user.getRole();
        updateHeader();
        if (contentContainer != null) {
            loadDashboardView();
        }
    }

    /**
     * Returns the role of the currently logged-in user.
     *
     * @return the current {@link UserRole}
     */
    public UserRole getCurrentRole() {
        return currentRole;
    }

    /**
     * Returns the budget plan currently selected by the logged-in MITGLIED.
     *
     * @return the selected {@link BudgetPlan}, or {@code null} if none is selected
     */
    public BudgetPlan getSelectedPlan() {
        return selectedPlan;
    }

    /**
     * Sets the budget plan selected by the current MITGLIED.
     *
     * @param selectedPlan the plan to associate with the current session, or {@code null} to clear
     */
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

    /**
     * Refreshes the header labels with the current username and role display name.
     * Safe to call before the scene is fully initialised; null-checks guard both labels.
     */
    private void updateHeader() {
        if (usernameLabel != null) {
            usernameLabel.setText(currentUsername == null || currentUsername.isBlank() ? "" : currentUsername);
        }
        if (roleLabel != null) {
            roleLabel.setText(currentRole.getDisplayName());
        }
    }
}