package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Controller for UC-07: Budgetanträge prüfen und freigeben.
 *
 * <p>Displays all submitted budget plans and allows the president (or admin) to
 * approve or reject each pending plan. Rejection requires a mandatory comment.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 25.04.2026
 */
public class BudgetPlanOverviewController implements Cancellable, Initializable {

    // --- Main table ---
    /** Table listing all budget plans regardless of status. */
    @FXML private TableView<BudgetPlan>          budgetTable;
    /** Column showing the plan title. */
    @FXML private TableColumn<BudgetPlan, String> titleColumn;
    /** Column showing the associated event name, or {@code "-"} if none. */
    @FXML private TableColumn<BudgetPlan, String> eventColumn;
    /** Column showing the start-to-end date range. */
    @FXML private TableColumn<BudgetPlan, String> periodColumn;
    /** Column showing the computed total budget as a formatted CHF string. */
    @FXML private TableColumn<BudgetPlan, String> totalColumn;
    /** Column showing the current approval status as a colored badge label. */
    @FXML private TableColumn<BudgetPlan, String> statusColumn;
    /** Column showing who submitted the plan, or {@code "-"} if unknown. */
    @FXML private TableColumn<BudgetPlan, String> createdByColumn;
    /** Column with approve/reject buttons; hidden for non-president/admin roles. */
    @FXML private TableColumn<BudgetPlan, Void>   actionsColumn;

    // --- Detail panel (Ist-Soll-Vergleich des selektierten Plans) ---
    /** Panel showing the Ist-Soll comparison for the selected plan. */
    @FXML private VBox   detailPanel;
    /** Label at the top of the detail panel summarising the selected plan. */
    @FXML private Label  detailTitleLabel;
    /** Table with one row per budget position showing target, actual, and difference. */
    @FXML private TableView<PositionRow>           positionsTable;
    /** Column showing the category name of a position row. */
    @FXML private TableColumn<PositionRow, String> posCategoryColumn;
    /** Column showing the planned (Soll) amount of a position row. */
    @FXML private TableColumn<PositionRow, String> posAmountColumn;
    /** Column showing the actual (Ist) amount spent in a position row. */
    @FXML private TableColumn<PositionRow, String> posIstColumn;
    /** Column showing the signed difference (Soll minus Ist), coloured green or red. */
    @FXML private TableColumn<PositionRow, String> posDiffColumn;
    /** Label showing the rejection comment; hidden when no comment is present. */
    @FXML private Label  detailCommentLabel;

    // --- Rejection panel ---
    /** Panel that slides in when the user initiates a rejection action. */
    @FXML private VBox     rejectionPanel;
    /** Label identifying which plan is being rejected. */
    @FXML private Label    rejectionPlanLabel;
    /** Text area for the mandatory rejection comment. */
    @FXML private TextArea rejectionCommentArea;
    /** Label for validation feedback within the rejection panel. */
    @FXML private Label    rejectionStatusLabel;

    // --- Summary / status ---
    /** Label showing the total plan count and the number of pending plans. */
    @FXML private Label summaryLabel;
    /** Label for approve/reject action feedback in the main view. */
    @FXML private Label statusLabel;

    /** Date formatter used for period labels in the main table. */
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /**
     * View model for a single row in the Ist-Soll comparison table.
     *
     * @param category name of the budget category
     * @param target   planned (Soll) amount for this category
     * @param actual   actual (Ist) amount spent in this category
     */
    private record PositionRow(String category, BigDecimal target, BigDecimal actual) {
        BigDecimal diff() { return target.subtract(actual); }
    }

    /** Service used to load, approve, and reject budget plans. */
    private final BudgetPlanService  budgetPlanService;
    /** Service used to compute per-category actual spending amounts. */
    private final TransactionService transactionService;
    /** Callback invoked when the user navigates back to the dashboard. */
    private Runnable onCancel;
    /** Role of the logged-in user, used to control visibility of the actions column. */
    private UserRole userRole = UserRole.KASSIERER;
    /** Display name of the logged-in reviewer, stored in approval/rejection records. */
    private String reviewerUsername = "";
    /** Plan currently staged for rejection while the rejection panel is visible. */
    private BudgetPlan planToReject = null;

    /**
     * Creates the controller with its required service dependencies.
     *
     * @param budgetPlanService  service for loading, approving, and rejecting budget plans
     * @param transactionService service for computing actual category amounts
     */
    public BudgetPlanOverviewController(BudgetPlanService budgetPlanService,
                                        TransactionService transactionService) {
        this.budgetPlanService  = budgetPlanService;
        this.transactionService = transactionService;
    }

    /**
     * Initialises table columns, the positions table, the selection listener, and loads plans.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initBudgetTableColumns();
        initPositionsTable();
        initSelectionListener();
        loadPlans();
    }

    /**
     * Sets the current user's context so role-dependent UI elements are shown correctly.
     * Must be called after the FXML has been loaded.
     *
     * @param username display name of the logged-in user
     * @param role     role of the logged-in user
     */
    public void setUserContext(String username, UserRole role) {
        this.reviewerUsername = username == null ? "" : username;
        this.userRole = role;
        boolean canReview = role == UserRole.PRAESIDENT || role == UserRole.ADMIN;
        if (actionsColumn != null) {
            actionsColumn.setVisible(canReview);
        }
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    // -------------------------------------------------------------------------
    // FXML handlers
    // -------------------------------------------------------------------------

    /** Navigates back to the dashboard via the injected cancel callback. */
    @FXML
    private void onBackClicked() {
        if (onCancel != null) onCancel.run();
    }

    /** Hides both panels and reloads all budget plans from the service. */
    @FXML
    private void onRefreshClicked() {
        hideRejectionPanel();
        hideDetailPanel();
        loadPlans();
    }

    /** Validates the rejection comment and, if valid, rejects the staged plan via the service. */
    @FXML
    private void onRejectConfirmed() {
        String comment = rejectionCommentArea.getText();
        if (comment == null || comment.isBlank()) {
            showRejectionError("Begründung ist obligatorisch.");
            return;
        }
        try {
            budgetPlanService.reject(planToReject, userRole, reviewerUsername, comment.trim());
            hideRejectionPanel();
            hideDetailPanel();
            loadPlans();
            showStatus("Budgetplan wurde abgelehnt.", false);
        } catch (Exception e) {
            showRejectionError(e.getMessage());
        }
    }

    /** Dismisses the rejection panel without changing the plan's status. */
    @FXML
    private void onRejectCancelled() {
        hideRejectionPanel();
    }

    // -------------------------------------------------------------------------
    // Approve / Reject (called from table cell buttons)
    // -------------------------------------------------------------------------

    /**
     * Approves the given plan via the service, then reloads the table.
     *
     * @param plan budget plan to approve
     */
    private void onApproveClicked(BudgetPlan plan) {
        try {
            budgetPlanService.approve(plan, userRole, reviewerUsername);
            hideRejectionPanel();
            hideDetailPanel();
            loadPlans();
            showStatus("Budgetplan «" + plan.getTitle() + "» wurde genehmigt.", false);
        } catch (Exception e) {
            showStatus(e.getMessage(), true);
        }
    }

    /**
     * Stages the given plan for rejection and reveals the rejection comment panel.
     *
     * @param plan budget plan to reject
     */
    private void onRejectClicked(BudgetPlan plan) {
        planToReject = plan;
        rejectionPlanLabel.setText("Budgetplan: " + plan.getTitle());
        rejectionCommentArea.clear();
        rejectionStatusLabel.setText("");
        showRejectionPanel();
    }

    // -------------------------------------------------------------------------
    // Column initialisation
    // -------------------------------------------------------------------------

    /** Configures all value factories and cell factories for the main budget table. */
    private void initBudgetTableColumns() {
        titleColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getTitle()));

        eventColumn.setCellValueFactory(data -> {
            String event = data.getValue().getEvent();
            return new SimpleStringProperty(event == null || event.isBlank() ? "-" : event);
        });

        periodColumn.setCellValueFactory(data -> {
            BudgetPlan p = data.getValue();
            return new SimpleStringProperty(
                    p.getStartDate().format(DATE_FMT) + " – " + p.getEndDate().format(DATE_FMT));
        });

        totalColumn.setCellValueFactory(data ->
            new SimpleStringProperty("CHF " + formatCurrency(data.getValue().computeTotal())));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatus().getDisplayName()));
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); return; }
                int i = getIndex();
                if (i < 0 || i >= getTableView().getItems().size()) { setText(null); setGraphic(null); return; }
                BudgetPlan plan = getTableView().getItems().get(i);
                Label badge = new Label(item);
                badge.setStyle(badgeStyle(plan.getStatus()));
                setText(null);
                setGraphic(badge);
            }
        });

        createdByColumn.setCellValueFactory(data -> {
            String by = data.getValue().getCreatedBy();
            return new SimpleStringProperty(by == null || by.isBlank() ? "-" : by);
        });

        actionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button approveBtn = new Button("Genehmigen");
            private final Button rejectBtn  = new Button("Ablehnen");
            private final HBox   box        = new HBox(6, approveBtn, rejectBtn);

            {
                approveBtn.setStyle(
                        "-fx-background-color: #27ae60; -fx-text-fill: white;" +
                        "-fx-font-size: 11px; -fx-padding: 4 10; -fx-cursor: hand;" +
                        "-fx-background-radius: 4;");
                rejectBtn.setStyle(
                        "-fx-background-color: #e74c3c; -fx-text-fill: white;" +
                        "-fx-font-size: 11px; -fx-padding: 4 10; -fx-cursor: hand;" +
                        "-fx-background-radius: 4;");
                box.setAlignment(Pos.CENTER_LEFT);

                approveBtn.setOnAction(e -> {
                    int i = getIndex();
                    if (i >= 0 && i < getTableView().getItems().size()) {
                        onApproveClicked(getTableView().getItems().get(i));
                    }
                });
                rejectBtn.setOnAction(e -> {
                    int i = getIndex();
                    if (i >= 0 && i < getTableView().getItems().size()) {
                        onRejectClicked(getTableView().getItems().get(i));
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); return; }
                int i = getIndex();
                if (i < 0 || i >= getTableView().getItems().size()) { setGraphic(null); return; }
                boolean isPending = getTableView().getItems().get(i).getStatus() == BudgetStatus.PENDING;
                approveBtn.setDisable(!isPending);
                rejectBtn.setDisable(!isPending);
                setGraphic(box);
            }
        });
    }

    /** Configures the value and cell factories for the Ist-Soll positions table. */
    private void initPositionsTable() {
        if (posCategoryColumn != null) {
            posCategoryColumn.setCellValueFactory(data ->
                    new SimpleStringProperty(data.getValue().category()));
        }
        if (posAmountColumn != null) {
            posAmountColumn.setCellValueFactory(data ->
                    new SimpleStringProperty("CHF " + formatCurrency(data.getValue().target())));
        }
        if (posIstColumn != null) {
            posIstColumn.setCellValueFactory(data ->
                    new SimpleStringProperty("CHF " + formatCurrency(data.getValue().actual())));
        }
        if (posDiffColumn != null) {
            posDiffColumn.setCellValueFactory(data ->
                    new SimpleStringProperty(formatDiff(data.getValue().diff())));
            posDiffColumn.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) { setText(null); setStyle(""); return; }
                    int i = getIndex();
                    if (i < 0 || i >= getTableView().getItems().size()) { setText(null); return; }
                    BigDecimal diff = getTableView().getItems().get(i).diff();
                    setText(item);
                    // Positiv = noch Budget übrig (grün), Negativ = überschritten (rot)
                    setStyle(diff.compareTo(BigDecimal.ZERO) >= 0
                            ? "-fx-text-fill: #27ae60; -fx-font-weight: bold;"
                            : "-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                }
            });
        }
    }

    /**
     * Formats a signed difference value with a leading {@code +} or {@code -} and the CHF prefix.
     *
     * @param diff difference to format (positive means budget remaining, negative means overrun)
     * @return formatted string, e.g. {@code "+CHF 50.00"} or {@code "-CHF 20.00"}
     */
    private String formatDiff(BigDecimal diff) {
        return diff.compareTo(BigDecimal.ZERO) >= 0
                ? "+CHF " + formatCurrency(diff)
                : "-CHF " + formatCurrency(diff.abs());
    }

    /** Wires up the table row selection listener to show or hide the detail panel. */
    private void initSelectionListener() {
        budgetTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                showDetailPanel(newVal);
            } else {
                hideDetailPanel();
            }
        });
    }

    // -------------------------------------------------------------------------
    // Data loading
    // -------------------------------------------------------------------------

    /** Loads all budget plans from the service, sorts them, and refreshes the table and summary. */
    private void loadPlans() {
        List<BudgetPlan> plans = budgetPlanService.loadAll();
        plans.sort(Comparator.comparing(BudgetPlan::getStatus)
                .thenComparing(p -> p.getStartDate()));
        budgetTable.setItems(FXCollections.observableArrayList(plans));

        long pending = plans.stream().filter(p -> p.getStatus() == BudgetStatus.PENDING).count();
        summaryLabel.setText("Total: " + plans.size() + " Budgetpläne  |  Ausstehend: " + pending);
        clearStatus();
    }

    // -------------------------------------------------------------------------
    // Panel visibility helpers
    // -------------------------------------------------------------------------

    /**
     * Populates and shows the Ist-Soll detail panel for the given plan.
     * Computes per-category actual spending from all expenses linked to this plan.
     *
     * @param plan budget plan whose positions are displayed
     */
    private void showDetailPanel(BudgetPlan plan) {
        if (detailPanel == null) return;

        // Alle Ausgaben, die diesem Budgetplan zugeordnet sind
        List<Transaction> expenses = transactionService.loadAll().stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE
                        && plan.getId().equals(t.getBudgetPlanId()))
                .toList();

        // Ist-Soll pro Kategorie aufbauen
        List<PositionRow> rows = plan.getPositions().stream().map(pos -> {
            BigDecimal actual = expenses.stream()
                    .filter(t -> t.getCategory().equals(pos.getCategory()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new PositionRow(pos.getCategory(), pos.getTargetAmount(), actual);
        }).toList();

        BigDecimal totalSoll = plan.computeTotal();
        BigDecimal totalIst  = expenses.stream()
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        detailTitleLabel.setText("Positionen: " + plan.getTitle()
            + "   |   Soll: CHF " + formatCurrency(totalSoll)
            + "   Ist: CHF " + formatCurrency(totalIst));

        positionsTable.setItems(FXCollections.observableArrayList(rows));

        String comment = plan.getReviewComment();
        if (comment != null && !comment.isBlank()) {
            detailCommentLabel.setText("Ablehnungsgrund: " + comment);
            detailCommentLabel.setVisible(true);
            detailCommentLabel.setManaged(true);
        } else {
            detailCommentLabel.setVisible(false);
            detailCommentLabel.setManaged(false);
        }

        detailPanel.setVisible(true);
        detailPanel.setManaged(true);
    }

    /** Hides and removes the detail panel from the layout flow. */
    private void hideDetailPanel() {
        if (detailPanel != null) {
            detailPanel.setVisible(false);
            detailPanel.setManaged(false);
        }
    }

    /** Shows the rejection comment panel in the layout flow. */
    private void showRejectionPanel() {
        if (rejectionPanel != null) {
            rejectionPanel.setVisible(true);
            rejectionPanel.setManaged(true);
        }
    }

    /** Hides the rejection panel and clears the staged plan reference. */
    private void hideRejectionPanel() {
        if (rejectionPanel != null) {
            rejectionPanel.setVisible(false);
            rejectionPanel.setManaged(false);
        }
        planToReject = null;
    }

    // -------------------------------------------------------------------------
    // Status / badge helpers
    // -------------------------------------------------------------------------

    /**
     * Displays a feedback message in the main status label.
     *
     * @param message message text to display
     * @param isError {@code true} to render the message in red, {@code false} for green
     */
    private void showStatus(String message, boolean isError) {
        if (statusLabel != null) {
            statusLabel.setText(message);
            statusLabel.setStyle(isError
                    ? "-fx-text-fill: #dc2626; -fx-font-size: 12px;"
                    : "-fx-text-fill: #16a34a; -fx-font-size: 12px;");
        }
    }

    /** Clears any existing feedback text from the main status label. */
    private void clearStatus() {
        if (statusLabel != null) statusLabel.setText("");
    }

    /**
     * Formats a {@link BigDecimal} as a plain decimal string with two decimal places.
     *
     * @param amount value to format
     * @return formatted string, e.g. {@code "1500.00"}
     */
    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Displays a validation error inside the rejection panel's status label.
     *
     * @param message error description to show below the comment area
     */
    private void showRejectionError(String message) {
        if (rejectionStatusLabel != null) {
            rejectionStatusLabel.setText(message);
            rejectionStatusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
        }
    }

    /**
     * Returns an inline CSS style string for a status badge label based on the given status.
     *
     * @param status budget plan status that determines the badge colour
     * @return inline JavaFX CSS style string
     */
    private String badgeStyle(BudgetStatus status) {
        String color = switch (status) {
            case PENDING  -> "#f39c12";
            case APPROVED -> "#27ae60";
            case REJECTED -> "#e74c3c";
        };
        return "-fx-background-color: " + color + "22;" +
               "-fx-text-fill: " + color + ";" +
               "-fx-background-radius: 4;" +
               "-fx-padding: 2 8 2 8;" +
               "-fx-font-size: 11px;" +
               "-fx-font-weight: bold;";
    }
}
