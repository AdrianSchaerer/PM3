package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.AuditReviewController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.BudgetDialogController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.BudgetPlanController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.BudgetPlanOverviewController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.FinancialReportController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.CategoryController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.DashboardController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.ExpenseController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.IncomeController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.LoginController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.MainController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.MemberDashboardController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.PresidentDashboardController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.ProjectSelectionController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.RegistrationController;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller.StandingOrderController;
import javafx.util.Callback;

/**
 * Controller factory for JavaFX dependency injection.
 *
 * <p>This factory is used by FXMLLoader to instantiate controllers
 * with their required dependencies injected via constructor.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 13.04.2026
 */
public class ControllerFactory implements Callback<Class<?>, Object> {

    private final ServiceContainer serviceContainer;

    public ControllerFactory(ServiceContainer serviceContainer) {
        this.serviceContainer = serviceContainer;
    }

    @Override
    public Object call(Class<?> controllerClass) {
        if (controllerClass == LoginController.class) {
            return new LoginController(serviceContainer.getAuthService(), this);
        }
        if (controllerClass == ProjectSelectionController.class) {
            return new ProjectSelectionController(serviceContainer.getBudgetPlanService());
        }
        if (controllerClass == MainController.class) {
            MainController mainController = new MainController();
            mainController.setControllerFactory(this);
            return mainController;
        }

        if (controllerClass == DashboardController.class) {
            return new DashboardController(
                    serviceContainer.getTransactionService(),
                    serviceContainer.getBudgetPlanService());
        }

        if (controllerClass == MemberDashboardController.class) {
            return new MemberDashboardController(
                    serviceContainer.getTransactionService(),
                    serviceContainer.getBudgetPlanService());
        }

        if (controllerClass == PresidentDashboardController.class) {
            return new PresidentDashboardController(
                    serviceContainer.getBudgetPlanService(),
                    serviceContainer.getTransactionService());
        }

        if (controllerClass == AuditReviewController.class) {
            return new AuditReviewController(
                    serviceContainer.getTransactionService());
        }

        if (controllerClass == BudgetDialogController.class) {
            return new BudgetDialogController(
                    serviceContainer.getBudgetPlanService(),
                    serviceContainer.getCategoryService());
        }

        if (controllerClass == ExpenseController.class) {
            return new ExpenseController(
                    serviceContainer.getTransactionService(),
                    serviceContainer.getCategoryService(),
                    serviceContainer.getBudgetPlanService());
        }

        if (controllerClass == IncomeController.class) {
            return new IncomeController(
                    serviceContainer.getTransactionService(),
                    serviceContainer.getBudgetPlanService());
        }

        if (controllerClass == CategoryController.class) {
            return new CategoryController(serviceContainer.getCategoryService());
        }

        if (controllerClass == BudgetPlanController.class) {
            return new BudgetPlanController(serviceContainer.getBudgetPlanService(), serviceContainer.getCategoryService());
        }

        if (controllerClass == BudgetPlanOverviewController.class) {
            return new BudgetPlanOverviewController(
                    serviceContainer.getBudgetPlanService(),
                    serviceContainer.getTransactionService());
        }

        if (controllerClass == FinancialReportController.class) {
            return new FinancialReportController(
                    serviceContainer.getTransactionService(),
                    serviceContainer.getBudgetPlanService());
        }

        if (controllerClass == RegistrationController.class) {
            return new RegistrationController(serviceContainer.getUserService(), this);
        }

        if (controllerClass == StandingOrderController.class) {
            return new StandingOrderController(
                    serviceContainer.getStandingOrderService(),
                    serviceContainer.getCategoryService(),
                    serviceContainer.getBudgetPlanService());
        }

        throw new IllegalArgumentException(
            "Unexpected controller class: " + controllerClass.getName() +
            ". Did you forget to add it to ControllerFactory?"
        );
    }
}