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
    @FXML private TableView<BudgetPlan>          budgetTable;
    @FXML private TableColumn<BudgetPlan, String> titleColumn;
    @FXML private TableColumn<BudgetPlan, String> eventColumn;
    @FXML private TableColumn<BudgetPlan, String> periodColumn;
    @FXML private TableColumn<BudgetPlan, String> totalColumn;
    @FXML private TableColumn<BudgetPlan, String> statusColumn;
    @FXML private TableColumn<BudgetPlan, String> createdByColumn;
    @FXML private TableColumn<BudgetPlan, Void>   actionsColumn;

    // --- Detail panel (Ist-Soll-Vergleich des selektierten Plans) ---
    @FXML private VBox   detailPanel;
    @FXML private Label  detailTitleLabel;
    @FXML private TableView<PositionRow>           positionsTable;
    @FXML private TableColumn<PositionRow, String> posCategoryColumn;
    @FXML private TableColumn<PositionRow, String> posAmountColumn;   // SOLL
    @FXML private TableColumn<PositionRow, String> posIstColumn;      // IST
    @FXML private TableColumn<PositionRow, String> posDiffColumn;     // DIFFERENZ
    @FXML private Label  detailCommentLabel;

    // --- Rejection panel ---
    @FXML private VBox     rejectionPanel;
    @FXML private Label    rejectionPlanLabel;
    @FXML private TextArea rejectionCommentArea;
    @FXML private Label    rejectionStatusLabel;

    // --- Summary / status ---
    @FXML private Label summaryLabel;
    @FXML private Label statusLabel;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /** View-Modell für eine Zeile im Ist-Soll-Vergleich. */
    private record PositionRow(String category, BigDecimal target, BigDecimal actual) {
        BigDecimal diff() { return target.subtract(actual); }
    }

    private final BudgetPlanService  budgetPlanService;
    private final TransactionService transactionService;
    private Runnable onCancel;
    private UserRole userRole = UserRole.KASSIERER;
    private String reviewerUsername = "";
    private BudgetPlan planToReject = null;

    public BudgetPlanOverviewController(BudgetPlanService budgetPlanService,
                                        TransactionService transactionService) {
        this.budgetPlanService  = budgetPlanService;
        this.transactionService = transactionService;
    }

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

    @FXML
    private void onBackClicked() {
        if (onCancel != null) onCancel.run();
    }

    @FXML
    private void onRefreshClicked() {
        hideRejectionPanel();
        hideDetailPanel();
        loadPlans();
    }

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

    @FXML
    private void onRejectCancelled() {
        hideRejectionPanel();
    }

    // -------------------------------------------------------------------------
    // Approve / Reject (called from table cell buttons)
    // -------------------------------------------------------------------------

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

    private String formatDiff(BigDecimal diff) {
        return diff.compareTo(BigDecimal.ZERO) >= 0
                ? "+CHF " + formatCurrency(diff)
                : "-CHF " + formatCurrency(diff.abs());
    }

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

    private void hideDetailPanel() {
        if (detailPanel != null) {
            detailPanel.setVisible(false);
            detailPanel.setManaged(false);
        }
    }

    private void showRejectionPanel() {
        if (rejectionPanel != null) {
            rejectionPanel.setVisible(true);
            rejectionPanel.setManaged(true);
        }
    }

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

    private void showStatus(String message, boolean isError) {
        if (statusLabel != null) {
            statusLabel.setText(message);
            statusLabel.setStyle(isError
                    ? "-fx-text-fill: #dc2626; -fx-font-size: 12px;"
                    : "-fx-text-fill: #16a34a; -fx-font-size: 12px;");
        }
    }

    private void clearStatus() {
        if (statusLabel != null) statusLabel.setText("");
    }

    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void showRejectionError(String message) {
        if (rejectionStatusLabel != null) {
            rejectionStatusLabel.setText(message);
            rejectionStatusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
        }
    }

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
