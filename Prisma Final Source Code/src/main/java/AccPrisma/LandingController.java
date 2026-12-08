package AccPrisma;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

//Figure 1 controller - loads the logo image and wires the three landing
//buttons to ViewManager navigation, matching LandingPanel's behavior exactly.
public class LandingController {

    @FXML private ImageView logoView;
    @FXML private Button facultyButton, studentButton, createButton;

    @FXML
    public void initialize() {
        logoView.setImage(new Image(getClass().getResourceAsStream("Prisma.png")));
        facultyButton.setGraphic(Icons.of(Icons.BRIEFCASE, 26));
        studentButton.setGraphic(Icons.of(Icons.SCHOOL, 26));
        createButton.setGraphic(Icons.of(Icons.PERSON_ADD, 26));
    }

    @FXML
    private void onFaculty() {
        ViewManager.show(ViewManager.LOGIN_FACULTY);
    }

    @FXML
    private void onStudent() {
        ViewManager.show(ViewManager.LOGIN_STUDENT);
    }

    @FXML
    private void onCreateAccount() {
        ViewManager.show(ViewManager.REGISTER);
    }
}
