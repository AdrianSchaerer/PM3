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

    @FXML private TextField nameField;
    @FXML private Button saveButton;
    @FXML private Label statusLabel;
    @FXML private TableView<Category> categoryTable;
    @FXML private TableColumn<Category, String> nameColumn;
    @FXML private TableColumn<Category, String> statusColumn;
    @FXML private TableColumn<Category, Void> actionsColumn;

    private final CategoryService categoryService;
    private UserRole userRole = UserRole.KASSIERER;
    private Runnable onCancel;
    private Category editingCategory = null;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initTable();
        refreshTable();
    }

    @Override
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    public void setUserRole(UserRole role) {
        this.userRole = role;
    }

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

    @FXML
    private void onCancelFormClicked() {
        editingCategory = null;
        nameField.clear();
        saveButton.setText("Speichern");
        clearStatus();
    }

    @FXML
    private void onBackClicked() {
        if (onCancel != null) onCancel.run();
    }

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

    private void refreshTable() {
        List<Category> categories = categoryService.loadAll();
        categoryTable.setItems(FXCollections.observableArrayList(categories));
    }

    private void showSuccess(String msg) {
        statusLabel.setText("✓ " + msg);
        statusLabel.setStyle("-fx-text-fill: #27ae60;");
    }

    private void showError(String msg) {
        statusLabel.setText("⚠ " + msg);
        statusLabel.setStyle("-fx-text-fill: #c0392b;");
    }

    private void clearStatus() {
        statusLabel.setText("");
    }
}
