package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.AuthService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;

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
    
    // Service instances
    private final TransactionService transactionService;
    private final BudgetPlanService budgetPlanService;

    /** Service handling minimal login authentication. */
    private final AuthService authService;
    
    /**
     * Creates a new service container and initializes all repositories and services.
     */
    public ServiceContainer() {
        // Initialize repositories first (data layer)
        this.transactionRepository = new TransactionRepository();
        
        // Then initialize services with their dependencies (business layer)
        this.transactionService = new TransactionService(transactionRepository);
        this.budgetPlanService = new BudgetPlanService(transactionService);
        this.authService = new AuthService();
        
        // Future services can be added here:
        // this.userRepository = new UserRepository();
        // this.userService = new UserService(userRepository);
        // this.authService = new AuthService(userService);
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
    
    // Add getters for other services as needed:
    // public UserService getUserService() { return userService; }
    // public AuthService getAuthService() { return authService; }
}
