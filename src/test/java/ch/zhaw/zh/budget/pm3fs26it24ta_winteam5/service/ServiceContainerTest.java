package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;


import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import org.junit.jupiter.api.Test;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ServiceContainer;

class ServiceContainerTest {

    @Test
    void getters_returnNonNullServicesAndRepositories() {
        ServiceContainer container = new ServiceContainer();

        assertNotNull(container.getTransactionService());
        assertNotNull(container.getBudgetPlanService());
        assertNotNull(container.getAuthService());
        assertNotNull(container.getCategoryService());
        assertNotNull(container.getUserService());
        assertNotNull(container.getTransactionRepository());
        assertNotNull(container.getUserRepository());
    }

    @Test
    void getters_returnSameSingletonInstances() {
        ServiceContainer container = new ServiceContainer();

        assertSame(container.getTransactionService(), container.getTransactionService());
        assertSame(container.getBudgetPlanService(), container.getBudgetPlanService());
        assertSame(container.getAuthService(), container.getAuthService());
        assertSame(container.getCategoryService(), container.getCategoryService());
        assertSame(container.getUserService(), container.getUserService());
    }
}