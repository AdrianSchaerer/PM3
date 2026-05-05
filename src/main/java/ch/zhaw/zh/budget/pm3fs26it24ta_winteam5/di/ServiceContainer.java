package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.BudgetPlanRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.CategoryRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.StandingOrderRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.UserRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.AuthService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.CategoryService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.StandingOrderService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.UserService;

/**
 * Simple service container for dependency injection.
 * 
 * <p>Manages the lifecycle of services and repositories, providing singleton instances
 * to controllers and other components that need them.</p>
 * <p>If a service must not be a singleton, the getter can be modified to create a new instance on each call.</p>
 * 
 * @author Team 5
 * @version 1.0
 * @since 13.04.2026
 */
public class ServiceContainer {
    
    // Repository instances
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final BudgetPlanRepository budgetPlanRepository;
    private final UserRepository userRepository;
    private final StandingOrderRepository standingOrderRepository;

    // Service instances
    private final TransactionService transactionService;
    private final CategoryService categoryService;
    private final BudgetPlanService budgetPlanService;
    private final UserService userService;
    private final StandingOrderService standingOrderService;

    /** Service handling minimal login authentication. */
    private final AuthService authService;

    /**
     * Creates a new service container and initializes all repositories and services.
     */
    public ServiceContainer() {
        this.transactionRepository = new TransactionRepository();
        this.categoryRepository = new CategoryRepository();
        this.budgetPlanRepository = new BudgetPlanRepository();
        this.userRepository = new UserRepository();
        this.standingOrderRepository = new StandingOrderRepository();

        // Initialize default users if user.csv doesn't exist
        this.userRepository.initializeDefaultUsers();

        this.transactionService = new TransactionService(transactionRepository);
        this.categoryService = new CategoryService(categoryRepository);
        this.budgetPlanService = new BudgetPlanService(budgetPlanRepository);
        this.userService = new UserService(userRepository);
        this.authService = new AuthService(userRepository);
        this.standingOrderService = new StandingOrderService(standingOrderRepository, transactionRepository);
    }
    
    /**
     * Gets the transaction service instance.
     * 
     * @return singleton instance of TransactionService
     */
    public TransactionService getTransactionService() {
        return transactionService;
    }

    /**
     * Gets the finance overview and budget submission service.
     *
     * @return singleton instance of {@link BudgetPlanService}
     */
    public BudgetPlanService getBudgetPlanService() {
        return budgetPlanService;
    }

    /**
     * Gets the transaction repository instance.
     * 
     * @return singleton instance of TransactionRepository
     */
    public TransactionRepository getTransactionRepository() {
        return transactionRepository;
    }
    
    /**
     * Gets the authentication service instance.
     *
     * @return singleton instance of {@link AuthService}
     */
    public AuthService getAuthService() {
        return authService;
    }

    public CategoryService getCategoryService() {
        return categoryService;
    }

    /**
     * Gets the user repository instance.
     *
     * @return singleton instance of UserRepository
     */
    public UserRepository getUserRepository() {
        return userRepository;
    }

    /**
     * Gets the user service instance.
     *
     * @return singleton instance of UserService
     */
    public UserService getUserService() {
        return userService;
    }

    /**
     * Gets the standing order service instance.
     *
     * @return singleton instance of StandingOrderService
     */
    public StandingOrderService getStandingOrderService() {
        return standingOrderService;
    }
}
