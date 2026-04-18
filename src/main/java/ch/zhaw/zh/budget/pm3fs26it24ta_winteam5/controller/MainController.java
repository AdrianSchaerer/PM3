package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ControllerFactory;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Main Application Controller
 *
 * Verwaltet das Hauptlayout mit BorderPane (Header, Content-Bereich, Footer).
 * Zeigt Benutzername, Rolle und stellt Logout-Funktionalität bereit.
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 18.04.2026
 */
public class MainController {

    @FXML
    private Label usernameLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private Button logoutButton;

    @FXML
    private StackPane contentContainer;

    @FXML
    private Label statusBar;

    private String currentUsername = "Max Musteruser";
    private String currentRole = "Mitglied";  // Mitglied, Kassierer, oder Präsident

    private ControllerFactory controllerFactory;

    /**
     * Initialisiert den MainController und lädt die Standard-View (Ausgabe erfassen)
     */
    @FXML
    public void initialize() {
        // Setze Benutzernamen und Rolle
        usernameLabel.setText(currentUsername);
        roleLabel.setText(currentRole);

        // Lade die Ausgabe-Erfassen View als Standard-Content
        if (controllerFactory != null) {
            loadExpenseView();
        } else {
            updateStatusBar("Controller Factory nicht verfügbar");
        }
    }

    /**
     * Lädt die Ausgabe-Erfassen-View in den Content-Container
     */
    @FXML
    public void loadExpenseView() {
        loadView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/expense-view.fxml",
                "Ausgabe erfassen-Ansicht geladen");
    }

    /**
     * Lädt die Einnahme-Erfassen-View in den Content-Container
     */
    @FXML
    public void loadIncomeView() {
        loadView("/ch/zhaw/zh/budget/pm3fs26it24ta_winteam5/income-view.fxml",
                "Einnahme erfassen-Ansicht geladen");
    }

    /**
     * Lädt eine FXML-View in den Content-Container
     *
     * @param fxmlPath  Pfad zur FXML-Datei
     * @param statusMsg Statusnachricht nach dem Laden
     */
    private void loadView(String fxmlPath, String statusMsg) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource(fxmlPath));
            if (controllerFactory != null) {
                fxmlLoader.setControllerFactory(controllerFactory);
            }
            contentContainer.getChildren().clear();
            contentContainer.getChildren().add(fxmlLoader.load());
            updateStatusBar(statusMsg);
        } catch (IOException e) {
            updateStatusBar("Fehler beim Laden der Ansicht: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Logout-Aktion: Schließt die Anwendung
     */
    @FXML
    private void onLogoutClicked() {
        Stage stage = (Stage) logoutButton.getScene().getWindow();
        stage.close();
    }

    /**
     * Aktualisiert die Status-Bar mit einer Nachricht
     *
     * @param message Die anzuzeigende Nachricht
     */
    private void updateStatusBar(String message) {
        if (statusBar != null) {
            statusBar.setText(message);
        }
    }

    /**
     * Setzt den ControllerFactory für die Dependency Injection
     *
     * @param controllerFactory die Factory für Controller-Instanzierung
     */
    public void setControllerFactory(ControllerFactory controllerFactory) {
        this.controllerFactory = controllerFactory;
    }

    /**
     * Setzt den aktuellen Benutzer (optional für spätere Login-Implementierung)
     *
     * @param username Der Benutzername
     * @param role Die Benutzerrolle
     */
    public void setUser(String username, String role) {
        this.currentUsername = username;
        this.currentRole = role;
        if (usernameLabel != null) {
            usernameLabel.setText(username);
        }
        if (roleLabel != null) {
            roleLabel.setText(role);
        }
    }
}






