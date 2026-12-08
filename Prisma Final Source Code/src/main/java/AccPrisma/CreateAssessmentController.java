package AccPrisma;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

//Create Assessment screen controller - mirrors CreateAssessmentPanel: same
//validation order (title, passage, questions), same fallback to 60 minutes on
//a bad time-limit value, and the same "copy the list so clearing the form
//afterward doesn't affect the saved assessment" precaution.
public class CreateAssessmentController {

    @FXML private TextField titleField;
    @FXML private TextArea descriptionArea;
    @FXML private TextArea passageArea;
    @FXML private ComboBox<String> competencyCombo;
    @FXML private ComboBox<String> gradeLevelCombo;
    @FXML private TextField timeLimitField;
    @FXML private Label questionCountLabel;
    @FXML private ListView<String> questionList;

    private final List<Question> questions = new ArrayList<>();

    @FXML
    public void initialize() {
        competencyCombo.setItems(FXCollections.observableArrayList(ProgressCalculator.COMPETENCIES));
        competencyCombo.getSelectionModel().selectFirst();

        gradeLevelCombo.setItems(FXCollections.observableArrayList(
                "Grade 7", "Grade 8", "Grade 9", "Grade 10"));
        gradeLevelCombo.getSelectionModel().selectFirst();
    }

    @FXML
    private void onAddQuestion() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("AddQuestionDialog.fxml"));
            Parent root = loader.load();
            AddQuestionDialogController controller = loader.getController();

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.setTitle("Add Question");
            dialogStage.setScene(new Scene(root));
            controller.setDialogStage(dialogStage);
            dialogStage.showAndWait();

            Question newQuestion = controller.getResult();
            if (newQuestion != null) {
                questions.add(newQuestion);
                questionList.getItems().add(questions.size() + ". " + newQuestion.questionText
                        + " [" + newQuestion.competency + "]");
                questionCountLabel.setText("Questions added: " + questions.size() + " (stored in a resizable list)");
            }
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Could not open Add Question dialog: " + e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void onCancel() {
        clearForm();
    }

    @FXML
    private void onSave() {
        String title = titleField.getText().trim();
        String passage = passageArea.getText().trim();

        if (title.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Title is required.").showAndWait();
            return;
        }
        if (passage.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "A reading passage is required.").showAndWait();
            return;
        }
        if (questions.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Add at least one question.").showAndWait();
            return;
        }

        int timeLimit;
        try {
            timeLimit = Integer.parseInt(timeLimitField.getText().trim());
        } catch (NumberFormatException ex) {
            timeLimit = 60;
        }

        Assessment assessment = new Assessment(
                title,
                descriptionArea.getText().trim(),
                competencyCombo.getValue(),
                gradeLevelCombo.getValue(),
                timeLimit,
                passage,
                new ArrayList<>(questions) // copy, so clearing this form doesn't affect the saved assessment
        );
        AssessmentRepository.addAssessment(assessment);
        NotificationRepository.notifyNewAssessment(assessment); // every student sees it under the bell icon

        new Alert(Alert.AlertType.INFORMATION,
                "\"" + title + "\" saved with " + questions.size() + " question(s). Students can now take it.")
                .showAndWait();
        clearForm();
    }

    private void clearForm() {
        titleField.clear();
        descriptionArea.clear();
        passageArea.clear();
        timeLimitField.setText("60");
        competencyCombo.getSelectionModel().selectFirst();
        gradeLevelCombo.getSelectionModel().selectFirst();
        questions.clear();
        questionList.getItems().clear();
        questionCountLabel.setText("Questions added: 0 (stored in a resizable list)");
    }
}
