package AccPrisma;

import javafx.application.Application;
import javafx.stage.Stage;

//JavaFX entry point - replaces MainFrame's role as the top-level window owner.
//All the actual screen-building work is delegated to ViewManager.
public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        ViewManager.init(primaryStage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
