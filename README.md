# PM3-FS26-IT24ta_WIN-Team5
# BudgetPlan

BudgetPlan is a JavaFX application for recording and managing expenses.

## Features

- Capture expenses with amount, date, category, and description
- Validate user input directly in the UI
- Save transactions to a CSV file
- Display saved expenses in a table

## Project Structure

- `controller` – JavaFX controller logic
- `model` – domain classes such as `Transaction`
- `service` – persistence logic for CSV storage
- `util` – helper classes such as `CsvUtil`
- `di` - custom dependency injection implementation

## Dependency injection
We use a manual **dependency injection container** pattern, which is lightweight and simple for such a project size.
Otherwise, there would also be frameworks such as `com.google.inject` which handles this also well.

### How It Works

1. **ServiceContainer** creates and holds all services as singletons
2. **ControllerFactory** uses the container to inject services into controllers
3. **BudgetApplication** initializes the container and sets the factory

### Adding new Service

In the `ServiceContainer.java` class add the initialization of the new service and the getter.

```java
private final UserService userService;

public ServiceContainer() {
    //...
    this.userService = new UserService();  // Add new initialization of service
}
// Add getter for the service
public UserService getUserService() {
    return userService;
}
```

### Adding new controller
In the `ControllerFactory.java` class add a new if statement, which creates the instance of a controller based on the given `controllClass`.
```java
//...
public Object call(Class<?> controllerClass) {
    if (controllerClass == ExpenseController.class) {
        return new ExpenseController(serviceContainer.getTransactionService());
    }
    // Add new if statement with initialization.
    if (controllerClass == LoginController.class) {
        return new LoginController(serviceContainer.getUserService()); 
    }
    // ...
}
```


## Technologies

- Java
- JavaFX
- FXML
- CSV-based persistence

## Start the Application

Run the class:

`BudgetApplication`

