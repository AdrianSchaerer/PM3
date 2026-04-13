package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;

/**
 * Simple service container for dependency injection.
 * 
 * <p>Manages the lifecycle of services and provides singleton instances
 * to controllers and other components that need them.</p>
 * <p>If the service must not be a singleton, the getter can be modified to create a new instance on each call.</p>
 * 
 * @author Team 5
 * @version 1.0
 * @since 13.04.2026
 */
public class ServiceContainer {
    
    // Singleton instances (if the initialization is expensive, it could also be lazily initialized if needed)
    private final TransactionService transactionService;
    
    /**
     * Creates a new service container and initializes all services.
     */
    public ServiceContainer() {
        // Initialize services (can add configuration parameters here)
        this.transactionService = new TransactionService();
        
        // Future services can be added here:
        // this.userService = new UserService();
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
    
    // Add getters for other services as needed:
    // public UserService getUserService() { return userService; }
    // public AuthService getAuthService() { return authService; }
}
