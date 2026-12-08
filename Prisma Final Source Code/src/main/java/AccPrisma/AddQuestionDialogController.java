package AccPrisma;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

//Controller for the "Add Question" popup - mirrors AddQuestionDialog: text
//and all 4 choices must be filled before returning a Question, the first
//choice defaults to correct, and result stays null if the dialog is cancelled.
//CreateAssessmentController opens this in its own Stage (JavaFX has no
//built-in JDialog equivalent - a plain Stage with Modality.APPLICATION_MODAL
//is the standard substitute).
public class AddQuestionDialogController {

    @FXML private TextField questionField;
    @FXML private TextField choiceFieldA, choiceFieldB, choiceFieldC, choiceFieldD;
    @FXML private RadioButton correctA, correctB, correctC, correctD;
    @FXML private ComboBox<String> competencyCombo;

    private final ToggleGroup correctGroup = new ToggleGroup();
    private Question result;
    private Stage dialogStage;

    @FXML
    public void initialize() {
        correctA.setToggleGroup(correctGroup);
        correctB.setToggleGroup(correctGroup);
        correctC.setToggleGroup(correctGroup);
        correctD.setToggleGroup(correctGroup);
        correctA.setSelected(true);

        competencyCombo.setItems(FXCollections.observableArrayList(ProgressCalculator.COMPETENCIES));
        competencyCombo.getSelectionModel().selectFirst();
    }

    public void setDialogStage(Stage stage) {
        this.dialogStage = stage;
    }

    @FXML
    private void onAdd() {
        String question = questionField.getText().trim();
        if (question.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Question text can't be empty.").showAndWait();
            return;
        }

        TextField[] choiceFields = { choiceFieldA, choiceFieldB, choiceFieldC, choiceFieldD };
        String[] choices = new String[4];
        for (int i = 0; i < 4; i++) {
            choices[i] = choiceFields[i].getText().trim();
            if (choices[i].isEmpty()) {
                new Alert(Alert.AlertType.WARNING, "All 4 choices must be filled in.").showAndWait();
                return;
            }
        }

        RadioButton[] correctButtons = { correctA, correctB, correctC, correctD };
        int correctIndex = 0;
        for (int i = 0; i < 4; i++) {
            if (correctButtons[i].isSelected()) {
                correctIndex = i;
                break;
            }
        }

        result = new Question(question, choices, correctIndex, competencyCombo.getValue());
        dialogStage.close();
    }

    @FXML
    private void onCancel() {
        dialogStage.close();
    }

    //null if the dialog was cancelled
    public Question getResult() {
        return result;
    }
}
