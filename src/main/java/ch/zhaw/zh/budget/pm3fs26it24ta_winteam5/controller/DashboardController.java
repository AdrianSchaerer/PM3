package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;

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

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d.M.yyyy");
    private static final String PROJECT_SEPARATOR = " | Projekt: ";

    private final TransactionService transactionService;
    private MainController mainController;

    public DashboardController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeTableColumns();
        loadTransactions();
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
        String desc = t.getDescription();
        if (desc != null && t.getType() == TransactionType.INCOME && desc.contains(PROJECT_SEPARATOR)) {
            return desc.substring(desc.indexOf(PROJECT_SEPARATOR) + PROJECT_SEPARATOR.length());
        }
        return "-";
    }
}
