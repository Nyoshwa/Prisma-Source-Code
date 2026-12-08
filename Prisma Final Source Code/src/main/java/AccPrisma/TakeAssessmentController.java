package AccPrisma;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.List;
import java.util.Map;

//Take Assessment screen controller - mirrors TakeAssessmentPanel closely,
//including the internal start/quiz screen switch, per-second countdown, and
//answer persistence across Previous/Next navigation. JavaFX's Timeline plays
//the same role here that javax.swing.Timer played in the Swing version.
public class TakeAssessmentController {

    @FXML private VBox startScreen;
    @FXML private BorderPane quizScreen;
    @FXML private ComboBox<Assessment> assessmentCombo;
    @FXML private Label detailsLabel;
    @FXML private Label titleLabel;
    @FXML private Label timeLabel;
    @FXML private ProgressBar progressBar;
    @FXML private Label progressLabel;
    @FXML private TextArea passageArea;
    @FXML private Label questionLabel;
    @FXML private RadioButton choiceA, choiceB, choiceC, choiceD;
    @FXML private Button previousButton, nextButton;

    private final ToggleGroup choiceGroup = new ToggleGroup();
    private RadioButton[] choiceButtons;

    //called when the student actually starts the assessment / when it ends,
    //so the surrounding dashboard can lock/unlock its sidebar
    private Runnable onAssessmentStart;
    private Runnable onAssessmentEnd;

    private String currentUsername = "unknown";
    private Assessment currentAssessment;
    private Question[] currentQuestions;
    private int[] selectedAnswers;
    private int currentIndex = 0;
    private int secondsLeft;
    private Timeline countdownTimeline;

    @FXML
    public void initialize() {
        choiceButtons = new RadioButton[]{ choiceA, choiceB, choiceC, choiceD };
        for (int i = 0; i < 4; i++) {
            choiceButtons[i].setToggleGroup(choiceGroup);
            final int choiceIndex = i;
            choiceButtons[i].setOnAction(e -> selectedAnswers[currentIndex] = choiceIndex);
        }

        assessmentCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateDetailsLabel());
    }

    public void setCallbacks(Runnable onAssessmentStart, Runnable onAssessmentEnd) {
        this.onAssessmentStart = onAssessmentStart;
        this.onAssessmentEnd = onAssessmentEnd;
    }

    //Called by StudentDashboardController right after login, so submitted
    //results get attributed to the right student.
    public void setCurrentUsername(String username) {
        this.currentUsername = username;
    }

    //refreshes the dropdown with whatever assessments currently exist -
    //called every time the student navigates to this section
    public void refreshAvailableAssessments() {
        Assessment previouslySelected = assessmentCombo.getValue();
        List<Assessment> assessments = AssessmentRepository.getAllAssessments();
        assessmentCombo.setItems(FXCollections.observableArrayList(assessments));
        if (previouslySelected != null && assessments.contains(previouslySelected)) {
            assessmentCombo.setValue(previouslySelected);
        } else if (!assessments.isEmpty()) {
            assessmentCombo.getSelectionModel().selectFirst(); // JavaFX does not pick one by itself, unlike Swing
        }
        updateDetailsLabel();
    }

    private void updateDetailsLabel() {
        Assessment selected = assessmentCombo.getValue();
        if (selected == null) {
            detailsLabel.setText("No assessments available yet.");
        } else {
            detailsLabel.setText(selected.questions.size() + " questions \u2022 " + selected.timeLimitMinutes + " minutes");
        }
    }

    //called only when the student clicks "Start Assessment" - this is when the
    //timer actually begins and the surrounding dashboard gets locked
    @FXML
    private void onStart() {
        currentAssessment = assessmentCombo.getValue();
        if (currentAssessment == null) {
            new Alert(Alert.AlertType.INFORMATION, "No assessment selected.").showAndWait();
            return;
        }

        currentQuestions = currentAssessment.questions.toArray(new Question[0]);
        selectedAnswers = new int[currentQuestions.length];
        java.util.Arrays.fill(selectedAnswers, -1);
        currentIndex = 0;
        secondsLeft = currentAssessment.timeLimitMinutes * 60;

        titleLabel.setText(currentAssessment.title);
        passageArea.setText(currentAssessment.passage);
        progressBar.setProgress(0);

        if (onAssessmentStart != null) {
            onAssessmentStart.run();
        }

        setScreenVisible(startScreen, false);
        setScreenVisible(quizScreen, true);
        loadQuestion();

        countdownTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> tickTimer()));
        countdownTimeline.setCycleCount(Timeline.INDEFINITE);
        countdownTimeline.play();
    }

    private void setScreenVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    @FXML
    private void onPrevious() {
        if (currentIndex > 0) {
            currentIndex--;
            loadQuestion();
        }
    }

    @FXML
    private void onNext() {
        if (currentIndex < currentQuestions.length - 1) {
            currentIndex++;
            loadQuestion();
        } else {
            submitAssessment();
        }
    }

    private void loadQuestion() {
        Question q = currentQuestions[currentIndex];
        progressLabel.setText("Question " + (currentIndex + 1) + " of " + currentQuestions.length);
        progressBar.setProgress((double) (currentIndex + 1) / currentQuestions.length);
        questionLabel.setText(q.questionText);

        for (int i = 0; i < 4; i++) {
            choiceButtons[i].setText((char) ('A' + i) + ". " + q.choices[i]);
            choiceButtons[i].setSelected(selectedAnswers[currentIndex] == i);
        }

        previousButton.setDisable(currentIndex == 0);
        nextButton.setText(currentIndex == currentQuestions.length - 1 ? "Submit" : "Next \u2192");
    }

    private void tickTimer() {
        secondsLeft--;
        if (secondsLeft <= 0) {
            countdownTimeline.stop();
            submitAssessment();
            return;
        }
        int minutes = secondsLeft / 60;
        int seconds = secondsLeft % 60;
        timeLabel.setText(String.format("Time Left: %02d:%02d", minutes, seconds));
    }

    //scoring logic lives in AssessmentGrader, not here - this controller only
    //displays the result
    private void submitAssessment() {
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }

        AssessmentGrader.GradeResult result = AssessmentGrader.grade(currentQuestions, selectedAnswers);

        //the attempt before this one (null on a first attempt), so the notification can say how the score changed
        List<AttemptRecord> earlierAttempts = AttemptHistoryRepository.getAttemptsForStudent(currentUsername);
        AttemptRecord previousAttempt = earlierAttempts.isEmpty() ? null : earlierAttempts.get(earlierAttempts.size() - 1);

        //record this attempt into the shared (linked-list-backed) history
        AttemptRecord newAttempt = new AttemptRecord(
                currentUsername, currentAssessment.title,
                result.correctCount, result.totalCount, result.competencyBreakdown, result.itemResults);
        AttemptHistoryRepository.addAttempt(newAttempt);

        //tell the student under the bell icon: score, competency gaps, and change since last time
        NotificationRepository.notifyResult(newAttempt, previousAttempt);

        StringBuilder message = new StringBuilder();
        message.append("You scored ").append(result.correctCount).append("/")
                .append(result.totalCount).append(" (").append(result.scorePercent).append("%)\n\n");
        message.append("Breakdown by competency:\n");
        for (Map.Entry<String, int[]> entry : result.competencyBreakdown.entrySet()) {
            int[] tally = entry.getValue();
            message.append("  ").append(entry.getKey()).append(": ")
                    .append(tally[0]).append("/").append(tally[1]).append("\n");
        }

        new Alert(Alert.AlertType.INFORMATION, message.toString()).showAndWait();

        //back to the start screen and unlock the dashboard now that it's over
        setScreenVisible(quizScreen, false);
        setScreenVisible(startScreen, true);
        if (onAssessmentEnd != null) {
            onAssessmentEnd.run();
        }
    }
}
