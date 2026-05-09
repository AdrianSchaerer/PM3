package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.io.IOException;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.BudgetApplication;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ControllerFactory;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.AuthenticatedUser;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.AuthService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * JavaFX controller for UC-01 "Login".
 *
 * <p>
 * Responsible for validating the user input, authenticating the user
 * against the minimal {@link AuthService}, showing error messages for invalid
 * credentials, and opening the main application shell after a successful login.
 * </p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian,
 *         Locher Andri
 * @version 1.0
 * @since 19.04.2026
 */
public class LoginController {

    /** Input field for the username. */
    @FXML
    private TextField usernameField;

    /** Password input field. */
    @FXML
    private PasswordField passwordField;

    /** Label used for validation and authentication messages. */
    @FXML
    private Label statusLabel;

    /** Service for minimal user authentication. */
    private final AuthService authService;

    /** Controller factory reused when switching from login to main view. */
    private final ControllerFactory controllerFactory;

    /**
     * Constructor for dependency injection.
     *
     * @param authService       service used to validate credentials
     * @param controllerFactory factory used when loading the next view
     */
    public LoginController(AuthService authService, ControllerFactory controllerFactory) {
        this.authService = authService;
        this.controllerFactory = controllerFactory;
    }

    /**
     * Handles the login button click.
     *
     * <p>
     * Checks for empty fields, validates credentials and opens the main view
     * when authentication succeeds.
     * </p>
     */
    @FXML
    private void onLoginClicked() {
        statusLabel.setText("");

        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            showError("Bitte Benutzername und Passwort eingeben.");
            return;
        }

        AuthenticatedUser user = authService.authenticate(username, password);
        if (user == null) {
            showError("Falscher Benutzername oder falsches Passwort.");
            return;
        }

        openMainView(user);
    }

    /**
     * Opens the main application shell and passes the authenticated user context.
     *
     * @param user authenticated user returned by the authentication service
     */
    private void openMainView(AuthenticatedUser user) {
        try {
            FXMLLoader loader = new FXMLLoader(BudgetApplication.class.getResource("views/shell/main-view.fxml"));
            loader.setControllerFactory(controllerFactory);
            Parent root = loader.load();

            MainController mainController = loader.getController();
            mainController.setUser(user);

            Scene scene = new Scene(root, 1024, 768);
            String stylesheetResource = BudgetApplication.class.getResource("styles.css").toExternalForm();
            scene.getStylesheets().add(stylesheetResource);

            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setTitle("BudgetPlan – " + user.getRole().getDisplayName());
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            showError("Die Hauptansicht konnte nicht geladen werden.");
        }
    }

    /**
     * Shows an error message in the status label.
     *
     * @param message message to display below the login form
     */
    private void showError(String message) {
        statusLabel.setText(message);
        statusLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
    }

    /**
     * Navigates to the registration screen.
     *
     * <p>
     * Called when the user clicks the "Jetzt registrieren" link.
     * </p>
     */
    @FXML
    private void onNavigateToRegistration() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    BudgetApplication.class.getResource("views/auth/registration-view.fxml"));
            loader.setControllerFactory(controllerFactory);
            Parent root = loader.load();

            Scene scene = new Scene(root, 460, 540);
            String stylesheetResource = BudgetApplication.class.getResource("styles.css").toExternalForm();
            scene.getStylesheets().add(stylesheetResource);

            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setTitle("BudgetPlan - Registrierung");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            showError("Die Registrierung konnte nicht geladen werden.");
            e.printStackTrace();
        }
    }
}
