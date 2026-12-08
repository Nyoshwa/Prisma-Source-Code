package AccPrisma;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

//Central navigation helper - mimics MainFrame's CardLayout approach: every
//screen is built ONCE at startup and kept alive in memory, and show(name)
//just brings the matching screen to the front of a shared StackPane. This
//preserves each screen's state across navigation, exactly like the Swing version.
public class ViewManager {

    public static final String LANDING = "Landing";
    public static final String LOGIN_FACULTY = "LoginFaculty";
    public static final String LOGIN_STUDENT = "LoginStudent";
    public static final String REGISTER = "Register";
    public static final String TEACHER_DASHBOARD = "TeacherDashboard";
    public static final String STUDENT_DASHBOARD = "StudentDashboard";

    private static final Map<String, Parent> screens = new HashMap<>();
    private static final Map<String, Object> controllers = new HashMap<>();
    private static StackPane rootPane;

    public static final AccountService accountService = new AccountService();

    public static void init(Stage stage) throws IOException {
        rootPane = new StackPane();

        register(LANDING, "Landing.fxml");
        register(LOGIN_FACULTY, "Login.fxml");
        register(LOGIN_STUDENT, "Login.fxml"); //same FXML loaded twice - each copy configured with a different role below
        register(REGISTER, "Register.fxml");
        register(TEACHER_DASHBOARD, "TeacherDashboard.fxml");
        register(STUDENT_DASHBOARD, "StudentDashboard.fxml");

        ((LoginController) controllers.get(LOGIN_FACULTY)).setExpectedRole("instructor");
        ((LoginController) controllers.get(LOGIN_STUDENT)).setExpectedRole("student");

        Scene scene = new Scene(rootPane, 1920, 1080);

        for (String css : new String[]{"prisma-base.css", "prisma-layout.css", "prisma-data.css"}) {
            var url = ViewManager.class.getResource(css);
            System.out.println(css + " -> " + url);   // temporary debug line
            if (url != null) scene.getStylesheets().add(url.toExternalForm());
        }

        stage.setTitle("PRISMA");
        stage.getIcons().add(new Image(ViewManager.class.getResourceAsStream("Prisma.png"))); //window / taskbar icon
        stage.setScene(scene);
        show(LANDING);
        stage.show();
    }

    private static void register(String name, String fxmlFile) throws IOException {
        FXMLLoader loader = new FXMLLoader(ViewManager.class.getResource(fxmlFile));
        Parent view = loader.load();
        screens.put(name, view);
        controllers.put(name, loader.getController());
        rootPane.getChildren().add(view);
        view.setVisible(false);
        view.setManaged(false);
    }

    public static void show(String name) {
        for (Parent p : screens.values()) {
            p.setVisible(false);
            p.setManaged(false);
        }
        Parent target = screens.get(name);
        target.setVisible(true);
        target.setManaged(true);
    }

    public static StudentDashboardController getStudentDashboardController() {
        return (StudentDashboardController) controllers.get(STUDENT_DASHBOARD);
    }

    public static TeacherDashboardController getTeacherDashboardController() {
        return (TeacherDashboardController) controllers.get(TEACHER_DASHBOARD);
    }
}
