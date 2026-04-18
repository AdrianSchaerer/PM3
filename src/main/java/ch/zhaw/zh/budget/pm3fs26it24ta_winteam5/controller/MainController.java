package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ControllerFactory;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Main Application Controller.
 *
 * Manages the BorderPane shell (header + content area). Loads child views into
 * the center StackPane and exposes navigation methods called by child controllers.
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 18.04.2026
 */
public class MainController {

    @FXML private Label      usernameLabel;
    @FXML private Label      roleLabel;
    @FXML private Button     logoutButton;
    @FXML private StackPane  contentContainer;

    private String currentUsername = "Max Musteruser";
    private String currentRole     = "Mitglied";

    private ControllerFactory controllerFactory;

    @FXML
    public void initialize() {
        usernameLabel.setText(currentUsername);
        roleLabel.setText(currentRole);
        if (controllerFactory != null) {
            loadDashboardView();
        }
    }

    @FXML
    public void loadDashboardView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/dashboard-view.fxml"));
            if (controllerFactory != null) {
                loader.setControllerFactory(controllerFactory);
            }
            Node view = loader.load();
            DashboardController dc = loader.getController();
            dc.setMainController(this);
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(view);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void loadExpenseView() {
        loadView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/expense-view.fxml");
    }

    @FXML
    public void loadIncomeView() {
        loadView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/income-view.fxml");
    }

    private void loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            if (controllerFactory != null) {
                loader.setControllerFactory(controllerFactory);
            }
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(loader.load());
            Object controller = loader.getController();
            if (controller instanceof Cancellable) {
                ((Cancellable) controller).setOnCancel(this::loadDashboardView);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onLogoutClicked() {
        Stage stage = (Stage) logoutButton.getScene().getWindow();
        stage.close();
    }

    public void setControllerFactory(ControllerFactory controllerFactory) {
        this.controllerFactory = controllerFactory;
    }

    public void setUser(String username, String role) {
        this.currentUsername = username;
        this.currentRole     = role;
        if (usernameLabel != null) usernameLabel.setText(username);
        if (roleLabel     != null) roleLabel.setText(role);
    }
}
