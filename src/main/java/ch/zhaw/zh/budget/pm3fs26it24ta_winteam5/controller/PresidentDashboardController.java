package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.TransactionService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Enhanced controller for the president approval dashboard.
 * Matches the visual design of UC-09: Budget freigeben.
 */
public class PresidentDashboardController implements Initializable {

    @FXML private Label waitingCountLabel;
    @FXML private Label approvedCountLabel;
    @FXML private Label transactionCountLabel;
    @FXML private Label balanceLabel;
    
    @FXML private VBox requestsContainer;
    @FXML private VBox noRequestsBox;
    @FXML private Label statusLabel;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final BudgetPlanService budgetPlanService;
    private final TransactionService transactionService;
    private MainController mainController;
    private String reviewerUsername = "Präsident";
    private UserRole reviewerRole = UserRole.PRAESIDENT;

    public PresidentDashboardController(BudgetPlanService budgetPlanService, TransactionService transactionService) {
        this.budgetPlanService = budgetPlanService;
        this.transactionService = transactionService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadPlans();
    }

    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    public void setUserContext(String username, UserRole role) {
        if (username != null && !username.isBlank()) {
            this.reviewerUsername = username;
        }
        if (role != null) {
            this.reviewerRole = role;
        }
    }

    @FXML
    private void onLoadAuditReviewView() {
        if (mainController != null) {
            mainController.loadAuditReviewView();
        }
    }

    private void loadPlans() {
        List<BudgetPlan> allPlans = budgetPlanService.loadAll();
        updateKpis(allPlans);
        
        List<BudgetPlan> openPlans = allPlans.stream()
                .filter(p -> p.getStatus() == BudgetStatus.PENDING)
                .sorted(Comparator.comparing(BudgetPlan::getStartDate))
                .toList();

        requestsContainer.getChildren().clear();
        
        if (openPlans.isEmpty()) {
            noRequestsBox.setVisible(true);
            noRequestsBox.setManaged(true);
        } else {
            noRequestsBox.setVisible(false);
            noRequestsBox.setManaged(false);
            for (BudgetPlan plan : openPlans) {
                requestsContainer.getChildren().add(createRequestCard(plan));
            }
        }
        clearStatus();
    }

    private void updateKpis(List<BudgetPlan> allPlans) {
        long waiting = allPlans.stream().filter(p -> p.getStatus() == BudgetStatus.PENDING).count();
        waitingCountLabel.setText(String.valueOf(waiting));
        
        approvedCountLabel.setText(String.valueOf(budgetPlanService.getApprovedThisMonthCount()));
        transactionCountLabel.setText(String.valueOf(transactionService.getYearlyTransactionCount()));
        balanceLabel.setText("CHF " + formatCurrency(transactionService.getCurrentBalance()));
    }

    private VBox createRequestCard(BudgetPlan plan) {
        VBox card = new VBox(16);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(20));

        // Header: Title and Total
        HBox header = new HBox(12);
        header.setAlignment(Pos.TOP_LEFT);
        
        VBox titleBox = new VBox(4);
        Label titleLabel = new Label(plan.getTitle());
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        
        Label metaLabel = new Label(String.format("Kassierer: %s  •  Eingereicht: %s  •  Zeitraum: %s", 
                plan.getCreatedBy(), "20.3.2026", formatDateRange(plan))); // Date is dummy for now
        metaLabel.setStyle("-fx-text-fill: #6b7280; -fx-font-size: 12px;");
        titleBox.getChildren().addAll(titleLabel, metaLabel);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        VBox totalBox = new VBox(2);
        totalBox.setAlignment(Pos.TOP_RIGHT);
        Label amountLabel = new Label("CHF " + formatCurrency(plan.computeTotal()));
        amountLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label totalHint = new Label("Gesamtbudget");
        totalHint.setStyle("-fx-text-fill: #6b7280; -fx-font-size: 11px;");
        totalBox.getChildren().addAll(amountLabel, totalHint);
        
        header.getChildren().addAll(titleBox, spacer, totalBox);
        
        // Content Area: Positions and Plausibility
        VBox content = new VBox(12);
        content.setPadding(new Insets(10, 0, 0, 0));
        
        Label breakdownTitle = new Label("Kategorien-Aufschlüsselung:");
        breakdownTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        
        GridPane positionsGrid = new GridPane();
        positionsGrid.setHgap(20);
        positionsGrid.setVgap(6);
        int row = 0;
        for (BudgetPosition pos : plan.getPositions()) {
            Label cat = new Label(pos.getCategory());
            cat.setStyle("-fx-text-fill: #374151;");
            Label val = new Label("CHF " + formatCurrency(pos.getTargetAmount()));
            val.setStyle("-fx-font-weight: bold;");
            
            positionsGrid.add(cat, 0, row);
            positionsGrid.add(val, 1, row);
            GridPane.setHgrow(cat, Priority.ALWAYS);
            row++;
        }
        
        // Plausibility Check Box
        VBox plausiBox = new VBox(8);
        plausiBox.setStyle("-fx-background-color: #eff6ff; -fx-background-radius: 6; -fx-border-color: #dbeafe; -fx-border-radius: 6; -fx-padding: 12;");
        HBox plausiHeader = new HBox(8);
        plausiHeader.setAlignment(Pos.CENTER_LEFT);
        Label infoIcon = new Label("ⓘ");
        infoIcon.setStyle("-fx-text-fill: #3b82f6; -fx-font-weight: bold;");
        Label plausiTitle = new Label("Plausibilitätsprüfung:");
        plausiTitle.setStyle("-fx-text-fill: #1e40af; -fx-font-weight: bold; -fx-font-size: 12px;");
        plausiHeader.getChildren().addAll(infoIcon, plausiTitle);
        
        BigDecimal currentBalance = transactionService.getCurrentBalance();
        BigDecimal afterApproval = currentBalance.subtract(plan.computeTotal());
        Label plausiText = new Label("Vereinsvermögen: CHF " + formatCurrency(currentBalance)
            + " • Nach Genehmigung: CHF " + formatCurrency(afterApproval));
        plausiText.setStyle("-fx-text-fill: #1e40af; -fx-font-size: 12px;");
        plausiBox.getChildren().addAll(plausiHeader, plausiText);
        
        // Rejection Area
        VBox rejectArea = new VBox(8);
        Label rejectLabel = new Label("Ablehnungsgrund (optional bei Ablehnung)");
        rejectLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #374151;");
        TextArea rejectComment = new TextArea();
        rejectComment.setPromptText("Begründung für Ablehnung eingeben...");
        rejectComment.setPrefRowCount(2);
        rejectComment.setWrapText(true);
        rejectArea.getChildren().addAll(rejectLabel, rejectComment);
        
        // Buttons
        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER_RIGHT);
        
        Button cancelBtn = new Button("Abbrechen");
        cancelBtn.getStyleClass().add("secondary-button");
        cancelBtn.setPrefWidth(200);
        
        Button rejectBtn = new Button("Ablehnen");
        rejectBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 24; -fx-cursor: hand; -fx-background-radius: 6;");
        rejectBtn.setPrefWidth(200);
        rejectBtn.setOnAction(e -> {
            String comment = rejectComment.getText();
            if (comment == null || comment.isBlank()) comment = "Kein Grund angegeben.";
            budgetPlanService.reject(plan, reviewerRole, reviewerUsername, comment);
            loadPlans();
        });
        
        Button approveBtn = new Button("Genehmigen");
        approveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 24; -fx-cursor: hand; -fx-background-radius: 6;");
        approveBtn.setPrefWidth(200);
        approveBtn.setOnAction(e -> {
            budgetPlanService.approve(plan, reviewerRole, reviewerUsername);
            loadPlans();
        });
        
        actions.getChildren().addAll(cancelBtn, rejectBtn, approveBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(rejectBtn, Priority.ALWAYS);
        HBox.setHgrow(approveBtn, Priority.ALWAYS);

        content.getChildren().addAll(breakdownTitle, positionsGrid, plausiBox, rejectArea, actions);
        card.getChildren().addAll(header, new Separator(), content);
        
        return card;
    }

    private String formatDateRange(BudgetPlan plan) {
        return plan.getStartDate().format(DATE_FMT) + " - " + plan.getEndDate().format(DATE_FMT);
    }

    private String formatCurrency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void clearStatus() {
        if (statusLabel != null) statusLabel.setText("");
    }
}