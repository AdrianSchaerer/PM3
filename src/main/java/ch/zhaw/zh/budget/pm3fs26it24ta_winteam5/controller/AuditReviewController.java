package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controller for UC-10: Revisionsprüfung durchführen.
 *
 * <p>The president/admin can inspect all single transactions, filter them by
 * period and amount limits, and mark transactions as reviewed.</p>
 */
public class AuditReviewController implements Initializable, Cancellable {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private TextField minAmountField;
    @FXML private TextField maxAmountField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private ComboBox<String> reviewStatusCombo;
    @FXML private Label statusLabel;

    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;
    @FXML private TableColumn<Transaction, String> typeColumn;
    @FXML private TableColumn<Transaction, BigDecimal> amountColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> descriptionColumn;
    @FXML private TableColumn<Transaction, String> memberColumn;
    @FXML private TableColumn<Transaction, String> receiptColumn;
    @FXML private TableColumn<Transaction, String> bookingStatusColumn;
    @FXML private TableColumn<Transaction, String> reviewStatusColumn;
    @FXML private TableColumn<Transaction, String> reviewedByColumn;
    @FXML private TableColumn<Transaction, LocalDateTime> reviewedAtColumn;
    @FXML private TableColumn<Transaction, Void> actionColumn;

    /** Service used to load, filter, and review transactions. */
    private final TransactionService transactionService;

    /** Callback invoked when the user navigates back to the dashboard. */
    private Runnable onCancel;

    /** Display name of the currently logged-in reviewer. */
    private String currentUsername = "";

    /** Role of the currently logged-in reviewer, used for permission checks. */
    private UserRole currentRole = UserRole.MITGLIED;

    /**
     * Creates the controller with its required service dependency.
     *
     * @param transactionService service for loading, filtering, and reviewing transactions
     */
    public AuditReviewController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    /**
     * Initialises filter controls, table columns, and loads all transactions.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeFilters();
        initializeTable();
        loadTransactions();
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    /**
     * Sets the current reviewer context used when marking transactions as reviewed.
     *
     * @param username display name of the logged-in reviewer
     * @param role     role of the logged-in reviewer
     */
    public void setUserContext(String username, UserRole role) {
        this.currentUsername = username != null ? username : "";
        this.currentRole = role != null ? role : UserRole.MITGLIED;
    }

    /** Applies the current filter values and reloads the transaction table. */
    @FXML
    private void onFilterClicked() {
        loadTransactions();
    }

    /** Resets all filter controls to their defaults and reloads all transactions. */
    @FXML
    private void onResetFilterClicked() {
        fromDatePicker.setValue(null);
        toDatePicker.setValue(null);
        minAmountField.clear();
        maxAmountField.clear();
        typeCombo.setValue("Alle");
        reviewStatusCombo.setValue("Alle");
        clearStatus();
        loadTransactions();
    }

    /** Navigates back to the dashboard via the injected cancel callback. */
    @FXML
    private void onBackClicked() {
        if (onCancel != null) {
            onCancel.run();
        }
    }

    /** Populates the type and review-status combo boxes with their fixed options. */
    private void initializeFilters() {
        typeCombo.setItems(FXCollections.observableArrayList(
                "Alle",
                "Ausgaben",
                "Einnahmen"
        ));
        typeCombo.setValue("Alle");

        reviewStatusCombo.setItems(FXCollections.observableArrayList(
                "Alle",
                "Nur ungeprüfte",
                "Nur geprüfte"
        ));
        reviewStatusCombo.setValue("Alle");
    }

    /** Configures all column value factories and cell factories for the transaction table. */
    private void initializeTable() {
        dateColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(data.getValue().getDate()));
        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DATE_FORMAT));
            }
        });

        typeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(formatTransactionType(data.getValue().getType())));

        amountColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(data.getValue().getAmount()));
        amountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);

                if (empty || amount == null) {
                    setText(null);
                    setStyle("");
                    return;
                }

                Transaction transaction = getTableView().getItems().get(getIndex());
                String sign = transaction.getType() == TransactionType.EXPENSE ? "-" : "+";
                setText(String.format(Locale.GERMAN, "%sCHF %s", sign, formatCurrency(amount)));

                if (transaction.getType() == TransactionType.EXPENSE) {
                    setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-alignment: center-right;");
                } else {
                    setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-alignment: center-right;");
                }
            }
        });

        categoryColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullToDash(data.getValue().getCategory())));

        descriptionColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullToDash(data.getValue().getDescription())));

        memberColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullToDash(data.getValue().getMemberId())));

        receiptColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullToDash(data.getValue().getReceiptId())));

        bookingStatusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(formatBookingStatus(data.getValue().getStatus())));

        reviewStatusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().isReviewed() ? "Geprüft" : "Offen"));
        reviewStatusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }

                setText(item);
                setStyle("Geprüft".equals(item)
                        ? "-fx-text-fill: #16a34a; -fx-font-weight: bold;"
                        : "-fx-text-fill: #d97706; -fx-font-weight: bold;");
            }
        });

        reviewedByColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullToDash(data.getValue().getReviewedBy())));

        reviewedAtColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(data.getValue().getReviewedAt()));
        reviewedAtColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "-" : item.format(DATE_TIME_FORMAT));
            }
        });

        actionColumn.setCellFactory(col -> new TableCell<>() {
            private final Button reviewButton = new Button("Als geprüft markieren");

            {
                reviewButton.getStyleClass().addAll("button", "primary-button");
                reviewButton.setOnAction(event -> {
                    Transaction transaction = getTableView().getItems().get(getIndex());
                    markTransactionAsReviewed(transaction);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }

                Transaction transaction = getTableView().getItems().get(getIndex());
                reviewButton.setDisable(transaction.isReviewed());
                reviewButton.setText(transaction.isReviewed() ? "Geprüft" : "Als geprüft markieren");

                setGraphic(reviewButton);
            }
        });
    }

    /**
     * Reads the current filter values, calls the service, and populates the table.
     * Shows an error message if the filter values are invalid.
     */
    private void loadTransactions() {
        try {
            LocalDate from = fromDatePicker.getValue();
            LocalDate to = toDatePicker.getValue();

            BigDecimal minAmount = parseOptionalAmount(minAmountField.getText());
            BigDecimal maxAmount = parseOptionalAmount(maxAmountField.getText());

            if (from != null && to != null && to.isBefore(from)) {
                showError("Bis-Datum darf nicht vor dem Von-Datum liegen.");
                return;
            }

            if (minAmount != null && maxAmount != null && maxAmount.compareTo(minAmount) < 0) {
                showError("Maximalbetrag darf nicht kleiner als Minimalbetrag sein.");
                return;
            }

            TransactionType selectedType = mapSelectedType();
            Boolean reviewedOnly = mapSelectedReviewStatus();

            List<Transaction> filtered = transactionService
                    .filterForAudit(from, to, minAmount, maxAmount, selectedType, reviewedOnly)
                    .stream()
                    .sorted(Comparator.comparing(
                            Transaction::getDate,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ).reversed())
                    .toList();

            transactionTable.setItems(FXCollections.observableArrayList(filtered));

            showSuccess(filtered.size() + " Transaktion(en) gefunden.");

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Marks the given transaction as reviewed using the current user context,
     * then reloads the table.
     *
     * @param transaction transaction to mark as reviewed
     */
    private void markTransactionAsReviewed(Transaction transaction) {
        try {
            transactionService.markAsReviewed(
                    transaction,
                    currentRole,
                    currentUsername,
                    ""
            );

            loadTransactions();
            showSuccess("Transaktion wurde als geprüft markiert.");

        } catch (SecurityException | IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Parses an optional amount string from a filter text field.
     *
     * @param value text to parse; {@code null} or blank returns {@code null}
     * @return parsed amount, or {@code null} if the field is empty
     * @throws IllegalArgumentException if the text cannot be parsed or is negative
     */
    private BigDecimal parseOptionalAmount(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            BigDecimal amount = new BigDecimal(value.trim().replace(',', '.'));

            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Betragsgrenzen dürfen nicht negativ sein.");
            }

            return amount;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Betrag '" + value + "' ist ungültig. Bitte z.B. 100.00 eingeben.");
        }
    }

    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Maps the type combo selection to a {@link TransactionType} filter value.
     *
     * @return {@code EXPENSE}, {@code INCOME}, or {@code null} for "all"
     */
    private TransactionType mapSelectedType() {
        String selected = typeCombo.getValue();

        if ("Ausgaben".equals(selected)) {
            return TransactionType.EXPENSE;
        }

        if ("Einnahmen".equals(selected)) {
            return TransactionType.INCOME;
        }

        return null;
    }

    /**
     * Maps the review-status combo selection to a Boolean filter value.
     *
     * @return {@code true} for "only reviewed", {@code false} for "only unreviewed",
     *         {@code null} for "all"
     */
    private Boolean mapSelectedReviewStatus() {
        String selected = reviewStatusCombo.getValue();

        if ("Nur geprüfte".equals(selected)) {
            return true;
        }

        if ("Nur ungeprüfte".equals(selected)) {
            return false;
        }

        return null;
    }

    /**
     * Returns the German display label for a transaction type.
     *
     * @param type transaction type to format; {@code null} returns {@code "-"}
     * @return {@code "Ausgabe"}, {@code "Einnahme"}, or {@code "-"}
     */
    private String formatTransactionType(TransactionType type) {
        if (type == null) {
            return "-";
        }

        return switch (type) {
            case EXPENSE -> "Ausgabe";
            case INCOME -> "Einnahme";
        };
    }

    /**
     * Returns the German display label for a transaction booking status.
     *
     * @param status booking status to format; {@code null} returns {@code "-"}
     * @return {@code "Offen"}, {@code "Gebucht"}, {@code "Storniert"}, or {@code "-"}
     */
    private String formatBookingStatus(TransactionStatus status) {
        if (status == null) {
            return "-";
        }

        return switch (status) {
            case OPEN -> "Offen";
            case BOOKED -> "Gebucht";
            case CANCELLED -> "Storniert";
        };
    }

    /**
     * Returns the given string, or {@code "-"} if it is {@code null} or blank.
     *
     * @param value string to check
     * @return the original value, or {@code "-"}
     */
    private String nullToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    /**
     * Displays a success message in the status label.
     *
     * @param message message text to display
     */
    private void showSuccess(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message);
            statusLabel.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");
        }
    }

    /**
     * Displays an error in the status label and shows an alert dialog.
     *
     * @param message error description to display
     */
    private void showError(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message);
            statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
        }

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Revisionsprüfung");
        alert.setHeaderText("Fehler");
        alert.setContentText(message);
        alert.showAndWait();
    }

    /** Clears any existing feedback text from the status label. */
    private void clearStatus() {
        if (statusLabel != null) {
            statusLabel.setText("");
            statusLabel.setStyle("");
        }
    }
}