package AccPrisma;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

//Figure 2 controller - this same FXML/controller pair is loaded TWICE by
//ViewManager, one instance for faculty and one for student, distinguished by
//setExpectedRole(). The login logic mirrors LoginPanel's switch statement:
//each failure case gets its own precise message, and only SUCCESS navigates onward.
public class LoginController {

    @FXML private ImageView logoView;
    @FXML private Label titleLabel;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label statusLabel;

    private String expectedType;

    @FXML
    public void initialize() {
        logoView.setImage(new Image(getClass().getResourceAsStream("Prisma.png")));
    }

    //called once by ViewManager right after loading, since FXML controllers
    //can't take constructor arguments the way LoginPanel's constructor did
    public void setExpectedRole(String expectedType) {
        this.expectedType = expectedType;
        titleLabel.setText("LOG IN (" + capitalize(expectedType) + ")");
    }

    @FXML
    private void onLogin() {
        //usernames are saved in lowercase at registration, so match them the same way here
        String username = usernameField.getText().trim().toLowerCase();
        String password = passwordField.getText();

        AccountService.LoginAttempt attempt = ViewManager.accountService.login(username, password, expectedType);

        switch (attempt.result) {
            case ACCOUNT_NOT_FOUND -> statusLabel.setText("Account does not exist");
            case WRONG_PASSWORD -> statusLabel.setText("Wrong password");
            case WRONG_ROLE -> statusLabel.setText("This account is registered as "
                    + attempt.account.type + ", not " + expectedType + ".");
            case ERROR -> statusLabel.setText("Something went wrong. Try again.");
            case SUCCESS -> {
                statusLabel.setText(" ");
                usernameField.clear();
                passwordField.clear();
                if (expectedType.equals("instructor")) {
                    ViewManager.getTeacherDashboardController().setCurrentUsername(username);
                    ViewManager.show(ViewManager.TEACHER_DASHBOARD);
                } else {
                    ViewManager.getStudentDashboardController().setCurrentUsername(username);
                    ViewManager.show(ViewManager.STUDENT_DASHBOARD);
                }
            }
        }
    }

    @FXML
    private void onBack() {
        ViewManager.show(ViewManager.LANDING);
    }

    private String capitalize(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
