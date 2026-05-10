package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Category;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.CategoryService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for UC-06: Finanzkategorien verwalten.
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class CategoryController implements Cancellable, javafx.fxml.Initializable {

    /** Text field for entering or editing a category name. */
    @FXML private TextField nameField;

    /** Button that switches label between "Speichern" and "Aktualisieren" during editing. */
    @FXML private Button saveButton;

    /** Label that shows success or error feedback below the form. */
    @FXML private Label statusLabel;

    /** Table displaying all categories with their active/inactive status. */
    @FXML private TableView<Category> categoryTable;

    /** Column showing the category name. */
    @FXML private TableColumn<Category, String> nameColumn;

    /** Column showing the active/inactive status with colour-coded text. */
    @FXML private TableColumn<Category, String> statusColumn;

    /** Column containing edit and toggle-active action buttons. */
    @FXML private TableColumn<Category, Void> actionsColumn;

    /** Service used for all category CRUD operations. */
    private final CategoryService categoryService;

    /** Role of the currently logged-in user, used for permission checks. */
    private UserRole userRole = UserRole.KASSIERER;

    /** Callback invoked when the user navigates back to the dashboard. */
    private Runnable onCancel;

    /** Category currently being edited; {@code null} when creating a new one. */
    private Category editingCategory = null;

    /**
     * Creates the controller with its required service dependency.
     *
     * @param categoryService service for category management
     */
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * Initialises the table columns and loads existing categories.
     *
     * @param location  URL of the FXML resource (unused)
     * @param resources resource bundle (unused)
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initTable();
        refreshTable();
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    /**
     * Sets the role of the currently logged-in user for permission checks.
     *
     * @param role the user's role
     */
    public void setUserRole(UserRole role) {
        this.userRole = role;
    }

    /** Saves a new category or persists edits to the category currently being edited. */
    @FXML
    private void onSaveClicked() {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        try {
            if (editingCategory == null) {
                categoryService.createCategory(userRole, name);
                showSuccess("Kategorie '" + name + "' wurde erstellt.");
            } else {
                categoryService.updateCategory(userRole, editingCategory, name);
                showSuccess("Kategorie wurde aktualisiert.");
                editingCategory = null;
                saveButton.setText("Speichern");
            }
            nameField.clear();
            refreshTable();
        } catch (SecurityException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /** Discards the current edit and resets the form to "create new category" state. */
    @FXML
    private void onCancelFormClicked() {
        editingCategory = null;
        nameField.clear();
        saveButton.setText("Speichern");
        clearStatus();
    }

    /** Navigates back to the dashboard via the injected cancel callback. */
    @FXML
    private void onBackClicked() {
        if (onCancel != null) onCancel.run();
    }

    /** Configures column value factories and cell factories for the category table. */
    private void initTable() {
        nameColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().isActive() ? "Aktiv" : "Inaktiv"));
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle("Aktiv".equals(item)
                        ? "-fx-text-fill: #27ae60; -fx-font-weight: bold;"
                        : "-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
            }
        });

        actionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Bearbeiten");
            private final Button toggleBtn = new Button();
            private final HBox box = new HBox(6, editBtn, toggleBtn);

            {
                editBtn.setStyle("-fx-font-size: 11px; -fx-padding: 3 8; -fx-cursor: hand;");
                toggleBtn.setStyle("-fx-font-size: 11px; -fx-padding: 3 8; -fx-cursor: hand;");

                editBtn.setOnAction(e -> {
                    Category cat = getTableView().getItems().get(getIndex());
                    editingCategory = cat;
                    nameField.setText(cat.getName());
                    saveButton.setText("Aktualisieren");
                    clearStatus();
                });

                toggleBtn.setOnAction(e -> {
                    Category cat = getTableView().getItems().get(getIndex());
                    try {
                        if (cat.isActive()) {
                            categoryService.deactivateCategory(userRole, cat);
                        } else {
                            categoryService.reactivateCategory(userRole, cat);
                        }
                        refreshTable();
                    } catch (SecurityException | IllegalArgumentException ex) {
                        showError(ex.getMessage());
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); return; }
                Category cat = getTableView().getItems().get(getIndex());
                toggleBtn.setText(cat.isActive() ? "Deaktivieren" : "Aktivieren");
                setGraphic(box);
            }
        });
    }

    /** Reloads all categories from the service and refreshes the table view. */
    private void refreshTable() {
        List<Category> categories = categoryService.loadAll();
        categoryTable.setItems(FXCollections.observableArrayList(categories));
    }

    /**
     * Displays a success message in the status label.
     *
     * @param msg message text to display
     */
    private void showSuccess(String msg) {
        statusLabel.setText("✓ " + msg);
        statusLabel.setStyle("-fx-text-fill: #27ae60;");
    }

    /**
     * Displays an error message in the status label.
     *
     * @param msg message text to display
     */
    private void showError(String msg) {
        statusLabel.setText("⚠ " + msg);
        statusLabel.setStyle("-fx-text-fill: #c0392b;");
    }

    /** Clears any existing feedback text from the status label. */
    private void clearStatus() {
        statusLabel.setText("");
    }
}
