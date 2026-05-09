package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.BudgetApplication;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ControllerFactory;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.UserService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * JavaFX controller for user registration.
 *
 * <p>Provides a form for new users to register with the BudgetPlan application.
 * Validates all inputs and creates new user accounts with hashed passwords.</p>
 *
 * <p>After successful registration, the user is redirected to the login screen.</p>
 * 
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class RegistrationController implements Initializable {

    // -------------------------------------------------------------------------
    // FXML fields
    // -------------------------------------------------------------------------

    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ComboBox<UserRole> roleComboBox;
    @FXML private Label statusLabel;

    // -------------------------------------------------------------------------
    // Service dependencies
    // -------------------------------------------------------------------------

    private final UserService userService;
    private final ControllerFactory controllerFactory;

    /**
     * Creates a new RegistrationController with dependency injection.
     *
     * @param userService       the service for user management
     * @param controllerFactory the factory for creating controllers
     */
    public RegistrationController(UserService userService, ControllerFactory controllerFactory) {
        this.userService = userService;
        this.controllerFactory = controllerFactory;
    }

    // -------------------------------------------------------------------------
    // Initialization
    // -------------------------------------------------------------------------

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Populate role combo box (only MITGLIED and KASSIERER for self-registration)
        roleComboBox.setItems(FXCollections.observableArrayList(
                UserRole.MITGLIED,
                UserRole.KASSIERER
        ));
        // Set default role to MITGLIED
        roleComboBox.getSelectionModel().select(UserRole.MITGLIED);

        // Clear status label
        statusLabel.setText("");
    }

    // -------------------------------------------------------------------------
    // Event handlers
    // -------------------------------------------------------------------------

    /**
     * Handles the registration button click.
     * Validates inputs and creates a new user account.
     */
    @FXML
    public void onRegister() {
        statusLabel.setText("");

        try {
            // Validate all inputs
            if (!validateInputs()) {
                return; // Validation failed, error message already shown
            }

            // Get input values (trimmed)
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String username = usernameField.getText().trim();
            String password = passwordField.getText();
            UserRole role = roleComboBox.getValue();

            // Register user (returned user is not used, but registration creates the account)
            userService.register(username, password, firstName, lastName, role);

            // Show success message
            showSuccessMessage("Registrierung erfolgreich! Sie werden zum Login weitergeleitet...");

            // Navigate to login after short delay
            new Thread(() -> {
                try {
                    Thread.sleep(1500);
                    javafx.application.Platform.runLater(this::navigateToLogin);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();

        } catch (IllegalArgumentException e) {
            showErrorMessage(e.getMessage());
        } catch (Exception e) {
            showErrorMessage("Fehler bei der Registrierung: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Handles the cancel button click.
     * Navigates back to login screen.
     */
    @FXML
    public void onCancel() {
        navigateToLogin();
    }

    /**
     * Handles the "Zurück zum Login" link click.
     */
    @FXML
    public void onNavigateToLogin() {
        navigateToLogin();
    }

    // -------------------------------------------------------------------------
    // Validation
    // -------------------------------------------------------------------------

    /**
     * Validates all form inputs.
     *
     * @return {@code true} if all validations pass, {@code false} otherwise
     */
    private boolean validateInputs() {
        // Check if all fields are filled
        if (firstNameField.getText().trim().isEmpty()) {
            showErrorMessage("Bitte geben Sie Ihren Vornamen ein.");
            firstNameField.requestFocus();
            return false;
        }

        if (lastNameField.getText().trim().isEmpty()) {
            showErrorMessage("Bitte geben Sie Ihren Nachnamen ein.");
            lastNameField.requestFocus();
            return false;
        }

        if (usernameField.getText().trim().isEmpty()) {
            showErrorMessage("Bitte geben Sie einen Benutzernamen ein.");
            usernameField.requestFocus();
            return false;
        }

        if (passwordField.getText().isEmpty()) {
            showErrorMessage("Bitte geben Sie ein Passwort ein.");
            passwordField.requestFocus();
            return false;
        }

        if (confirmPasswordField.getText().isEmpty()) {
            showErrorMessage("Bitte bestätigen Sie Ihr Passwort.");
            confirmPasswordField.requestFocus();
            return false;
        }

        if (roleComboBox.getValue() == null) {
            showErrorMessage("Bitte wählen Sie eine Rolle aus.");
            roleComboBox.requestFocus();
            return false;
        }

        // Check if passwords match
        if (!passwordField.getText().equals(confirmPasswordField.getText())) {
            showErrorMessage("Die Passwörter stimmen nicht überein.");
            confirmPasswordField.requestFocus();
            confirmPasswordField.selectAll();
            return false;
        }

        // Validate username format (delegated to service)
        try {
            userService.validateUsername(usernameField.getText().trim());
        } catch (IllegalArgumentException e) {
            showErrorMessage(e.getMessage());
            usernameField.requestFocus();
            return false;
        }

        // Validate password strength (delegated to service)
        try {
            userService.validatePassword(passwordField.getText());
        } catch (IllegalArgumentException e) {
            showErrorMessage(e.getMessage());
            passwordField.requestFocus();
            return false;
        }

        // Validate names (delegated to service)
        try {
            userService.validateName(firstNameField.getText().trim(), "Vorname");
            userService.validateName(lastNameField.getText().trim(), "Nachname");
        } catch (IllegalArgumentException e) {
            showErrorMessage(e.getMessage());
            return false;
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // UI feedback methods
    // -------------------------------------------------------------------------

    /**
     * Displays an error message in the status label.
     *
     * @param message the error message to display
     */
    private void showErrorMessage(String message) {
        statusLabel.setText("⚠ " + message);
        statusLabel.setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold;");
    }

    /**
     * Displays a success message in the status label.
     *
     * @param message the success message to display
     */
    private void showSuccessMessage(String message) {
        statusLabel.setText("✓ " + message);
        statusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
    }

    // -------------------------------------------------------------------------
    // Navigation
    // -------------------------------------------------------------------------

    /**
     * Navigates to the login screen.
     */
    private void navigateToLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    BudgetApplication.class.getResource("views/auth/login-view.fxml"));
            loader.setControllerFactory(controllerFactory);
            Parent root = loader.load();

            Scene scene = new Scene(root, 460, 420);
            String stylesheetResource = BudgetApplication.class.getResource("styles.css").toExternalForm();
            scene.getStylesheets().add(stylesheetResource);

            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setTitle("BudgetPlan – Login");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            showErrorMessage("Fehler beim Laden des Login-Bildschirms.");
            e.printStackTrace();
        }
    }
}
