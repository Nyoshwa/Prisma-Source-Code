package AccPrisma;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;

//"Create Account" screen controller. Rejects empty fields locally, then delegates
//to AccountService. A STUDENT must also type the Student ID their teacher gave them:
//it is looked up in the student records (a hash-table lookup), and on success the
//new login account is linked to that record.
public class RegisterController {

    @FXML private ComboBox<String> typeCombo;
    @FXML private Label studentIdLabel;
    @FXML private TextField studentIdField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label statusLabel;
    @FXML private ImageView logoView;

    @FXML
    public void initialize() {
        logoView.setImage(new Image(getClass().getResourceAsStream("Prisma.png")));
        typeCombo.setItems(FXCollections.observableArrayList("Student", "Instructor"));
        typeCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateStudentIdVisibility());
        typeCombo.getSelectionModel().selectFirst();
        updateStudentIdVisibility();
    }

    //the Student ID row is only needed when registering a student
    private void updateStudentIdVisibility() {
        boolean isStudent = "student".equals(typeCombo.getValue());
        studentIdLabel.setVisible(isStudent);
        studentIdLabel.setManaged(isStudent);
        studentIdField.setVisible(isStudent);
        studentIdField.setManaged(isStudent);
    }

    @FXML
    private void onRegister() {
        String type = typeCombo.getValue();
        String username = usernameField.getText().trim().toLowerCase();
        String password = passwordField.getText(); //kept exactly as typed, because login compares it exactly

        if (username.isEmpty() || password.isEmpty()) {
            showError("Username and password can't be empty");
            return;
        }

        //the accounts file stores "username,password,type" on one line, so commas are not allowed
        if (username.contains(",") || password.contains(",")) {
            showError("Username and password can't contain commas");
            return;
        }

        //a student needs a record that a teacher already added, and that has no account yet
        StudentRecord studentRecord = null;
        if (type.equals("student")) {
            String studentId = studentIdField.getText().trim();
            if (studentId.isEmpty()) {
                showError("Student ID is required. Ask your teacher for it.");
                return;
            }
            studentRecord = StudentRepository.getById(studentId);
            if (studentRecord == null) {
                showError("Student ID not found. Ask your teacher to add you first.");
                return;
            }
            if (studentRecord.hasAccount()) {
                showError("This Student ID already has an account.");
                return;
            }
        }

        AccountService.RegisterResult result = ViewManager.accountService.register(username, password, type);

        switch (result) {
            case USERNAME_TAKEN -> showError("Username already exists");
            case ERROR -> showError("Something went wrong. Try again.");
            case SUCCESS -> {
                if (studentRecord != null) {
                    StudentRepository.linkAccount(studentRecord.id, username);
                    NotificationRepository.notifyWelcome(username, studentRecord.fullName);
                }
                statusLabel.setTextFill(Color.GREEN);
                statusLabel.setText("Registered! You can now log in.");
                studentIdField.clear();
                usernameField.clear();
                passwordField.clear();
            }
        }
    }

    private void showError(String message) {
        statusLabel.setTextFill(Color.RED);
        statusLabel.setText(message);
    }

    @FXML
    private void onBack() {
        ViewManager.show(ViewManager.LANDING);
    }
}
