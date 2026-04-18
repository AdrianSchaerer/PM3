package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5;

import java.io.IOException;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ControllerFactory;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di.ServiceContainer;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Entry point of the BudgetPlan application.
 *
 * <p>Loads the main view (UC-02: Ausgabe erfassen) and opens the
 * application window at a reasonable starting size.</p>
 * 
 * <p>Uses a controller factory for dependency injection, providing
 * services to controllers rather than having them instantiate dependencies.</p>
 * 
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 09.03.2026
 */
public class BudgetApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        // Initialize dependency injection container
        ServiceContainer serviceContainer = new ServiceContainer();
        
        // Configure FXML loader with controller factory
        FXMLLoader fxmlLoader = new FXMLLoader(
                BudgetApplication.class.getResource("main-view.fxml"));
        fxmlLoader.setControllerFactory(new ControllerFactory(serviceContainer));
        
        var root = (Parent) fxmlLoader.load();
        Scene scene = new Scene(root, 1024, 768);

        // Load application styles
        String stylesheetResource = BudgetApplication.class.getResource("styles.css").toExternalForm();
        scene.getStylesheets().add(stylesheetResource);

        stage.setTitle("BudgetPlan – Ausgabenverwaltung");
        stage.setMinWidth(800);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }


    public static void main(String[] args) {
        launch();
    }
}
