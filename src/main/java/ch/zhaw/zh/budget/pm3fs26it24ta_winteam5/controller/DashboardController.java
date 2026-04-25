package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

/**
 * Controller for the main dashboard view (UC-02 / UC-03 entry point).
 *
 * Displays the welcome card, action buttons, and the combined recent-transactions table.
 * Navigation to expense/income forms is delegated to {@link MainController}.
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 18.04.2026
 */
public class DashboardController implements Initializable {

    @FXML private TableView<Transaction>        transactionTable;
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;
    @FXML private TableColumn<Transaction, String>    descriptionColumn;
    @FXML private TableColumn<Transaction, String>    categoryColumn;
    @FXML private TableColumn<Transaction, String>    eventColumn;
    @FXML private TableColumn<Transaction, Double>    amountColumn;
    @FXML private Label welcomeTitleLabel;
    @FXML private Label welcomeSubtitleLabel;
    @FXML private Button expenseButton;
    @FXML private Button incomeButton;
    @FXML private Button csvImportButton;
    @FXML private Button budgetPlanButton;
    @FXML private Button categoryButton;
    @FXML private Button budgetOverviewButton;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d.M.yyyy");
    private static final String PROJECT_SEPARATOR = " | Projekt: ";

    private final TransactionService transactionService;
    private final BudgetPlanService  budgetPlanService;
    private MainController mainController;
    private String username = "";
    private UserRole userRole = UserRole.MITGLIED;

    /** Plan-ID → Anzeigename (für die Event-Spalte). */
    private final Map<String, String> planIdToDisplay = new HashMap<>();

    public DashboardController(TransactionService transactionService,
                               BudgetPlanService budgetPlanService) {
        this.transactionService = transactionService;
        this.budgetPlanService  = budgetPlanService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadPlanIndex();
        initializeTableColumns();
        loadTransactions();
        applyRoleView();
    }

    private void loadPlanIndex() {
        planIdToDisplay.clear();
        for (BudgetPlan plan : budgetPlanService.loadAll()) {
            String display = (plan.getEvent() != null && !plan.getEvent().isBlank())
                    ? plan.getEvent() : plan.getTitle();
            planIdToDisplay.put(plan.getId(), display);
        }
    }
    
    public void setUserContext(String username, UserRole userRole) {
        this.username = username;
        this.userRole = userRole;
        applyRoleView();
    }

    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    @FXML
    private void onLoadExpenseView() {
        if (mainController != null) mainController.loadExpenseView();
    }

    @FXML
    private void onLoadIncomeView() {
        if (mainController != null) mainController.loadIncomeView();
    }

    @FXML
    private void onCsvImport() {
        // CSV import not yet implemented
    }

    @FXML
    private void onLoadBudgetPlanView() {
        if (mainController != null) mainController.loadBudgetPlanView();
    }

    @FXML
    private void onLoadCategoryView() {
        if (mainController != null) mainController.loadCategoryView();
    }

    @FXML
    private void onLoadBudgetOverviewView() {
        if (mainController != null) mainController.loadBudgetPlanOverviewView();
    }

    private void initializeTableColumns() {
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DATE_FORMAT));
            }
        });

        descriptionColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(extractDescription(cellData.getValue())));

        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        categoryColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label badge = new Label(item);
                    badge.setStyle(
                        "-fx-background-color: #dde3f0;" +
                        "-fx-text-fill: #3d5a99;" +
                        "-fx-background-radius: 4;" +
                        "-fx-padding: 2 8 2 8;" +
                        "-fx-font-size: 11px;"
                    );
                    setText(null);
                    setGraphic(badge);
                }
            }
        });

        eventColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(extractEvent(cellData.getValue())));

        amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        amountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                Transaction t = getTableView().getItems().get(getIndex());
                if (t.getType() == TransactionType.EXPENSE) {
                    setText(String.format("-CHF %.2f", item));
                    setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-alignment: center-right;");
                } else {
                    setText(String.format("+CHF %.2f", item));
                    setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-alignment: center-right;");
                }
            }
        });
    }

    private void applyRoleView() {
        if (welcomeTitleLabel != null) {
            String displayName = (username == null || username.isBlank()) ? userRole.getDisplayName() : username;
            welcomeTitleLabel.setText("Willkommen, " + displayName);
        }
        if (welcomeSubtitleLabel != null) {
            welcomeSubtitleLabel.setText(getSubtitleForRole());
        }
        if (expenseButton != null) {
            boolean allowed = userRole == UserRole.MITGLIED || userRole == UserRole.ADMIN;
            expenseButton.setDisable(!allowed);
            expenseButton.setVisible(true);
            expenseButton.setManaged(true);
        }
        if (incomeButton != null) {
            boolean allowed = userRole == UserRole.KASSIERER || userRole == UserRole.ADMIN;
            incomeButton.setDisable(!allowed);
            incomeButton.setVisible(true);
            incomeButton.setManaged(true);
        }
        if (csvImportButton != null) {
            boolean allowed = userRole == UserRole.ADMIN;
            csvImportButton.setDisable(!allowed);
            csvImportButton.setVisible(true);
            csvImportButton.setManaged(true);
        }
        if (budgetPlanButton != null) {
            boolean allowed = userRole == UserRole.KASSIERER || userRole == UserRole.ADMIN;
            budgetPlanButton.setDisable(!allowed);
            budgetPlanButton.setVisible(true);
            budgetPlanButton.setManaged(true);
        }
        if (categoryButton != null) {
            boolean allowed = userRole == UserRole.KASSIERER || userRole == UserRole.ADMIN;
            categoryButton.setDisable(!allowed);
            categoryButton.setVisible(true);
            categoryButton.setManaged(true);
        }
        if (budgetOverviewButton != null) {
            boolean allowed = userRole == UserRole.PRAESIDENT || userRole == UserRole.ADMIN;
            budgetOverviewButton.setDisable(!allowed);
            budgetOverviewButton.setVisible(true);
            budgetOverviewButton.setManaged(true);
        }
    }

    private String getSubtitleForRole() {
        return switch (userRole) {
            case MITGLIED -> "Sie können Ausgaben erfassen.";
            case KASSIERER -> "Sie können Einnahmen, Kategorien und Budgetpläne verwalten.";
            case ADMIN -> "Sie haben Zugriff auf alle Funktionen.";
            case PRAESIDENT -> "Sie können Budgetpläne prüfen und genehmigen.";
        };
    }

    private void loadTransactions() {
        List<Transaction> all = transactionService.loadAll();
        all.sort(Comparator.comparing(Transaction::getDate).reversed());
        transactionTable.setItems(FXCollections.observableArrayList(all));
    }

    private String extractDescription(Transaction t) {
        String desc = t.getDescription();
        if (desc == null || desc.isBlank()) return "-";
        if (t.getType() == TransactionType.INCOME && desc.contains(PROJECT_SEPARATOR)) {
            return desc.substring(0, desc.indexOf(PROJECT_SEPARATOR));
        }
        return desc;
    }

    private String extractEvent(Transaction t) {
        // Formal link via budgetPlanId (UC-02 Schritt 4)
        String planId = t.getBudgetPlanId();
        if (planId != null && !planId.isBlank()) {
            return planIdToDisplay.getOrDefault(planId, "-");
        }
        // Legacy fallback: income stores event in description ("source | Projekt: event")
        String desc = t.getDescription();
        if (desc != null && desc.contains(PROJECT_SEPARATOR)) {
            return desc.substring(desc.indexOf(PROJECT_SEPARATOR) + PROJECT_SEPARATOR.length());
        }
        return "-";
    }
}
