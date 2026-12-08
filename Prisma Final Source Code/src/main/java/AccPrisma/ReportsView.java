package AccPrisma;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

//Teacher > Reports. Generates the assessment reports from the proposal: scores,
//competency gaps and learning progress, either for ONE STUDENT or for ONE ASSESSMENT
//(or all of them). The text comes from ReportGenerator, can be read on screen, and
//can be saved as a .txt file. The search box narrows the list of students or
//assessments with a LINEAR search; students are listed with MERGE SORT by ID.
public class ReportsView {

    private static final String STUDENT_REPORT = "Student Report";
    private static final String ASSESSMENT_REPORT = "Assessment Report";
    private static final String ALL = "All Assessments";

    private final ComboBox<String> typeCombo = new ComboBox<>();
    private final TextField filterField = new TextField();
    private final ComboBox<Object> targetCombo = new ComboBox<>(); // holds StudentRecord or Assessment objects (or the "All" text)
    private final TextArea reportArea = new TextArea();

    private List<Object> allTargets = new ArrayList<>();
    private String suggestedFileName = "report.txt";

    public Node build() {
        VBox root = new VBox(8);
        root.setPadding(new Insets(10));

        Label header = new Label("Reports");
        header.setFont(Font.font("System", FontWeight.BOLD, 24));
        header.getStyleClass().add("page-title");

        typeCombo.setItems(FXCollections.observableArrayList(STUDENT_REPORT, ASSESSMENT_REPORT));
        typeCombo.getSelectionModel().selectFirst();
        typeCombo.valueProperty().addListener((obs, oldVal, newVal) -> loadTargets());

        filterField.setPromptText("Search (linear search)");
        filterField.textProperty().addListener((obs, oldVal, newVal) -> applyFilter());

        targetCombo.setPrefWidth(280);

        Button generateButton = new Button("Generate Report");
        generateButton.setOnAction(e -> generate());
        Button exportButton = new Button("Save as .txt");
        exportButton.setOnAction(e -> export());

        HBox controls = new HBox(5, typeCombo, filterField, targetCombo, generateButton, exportButton);

        reportArea.setEditable(false);
        reportArea.setStyle("-fx-font-family: monospace;");
        reportArea.setText("Choose a student or an assessment, then click Generate Report.");
        VBox.setVgrow(reportArea, Priority.ALWAYS);

        root.getChildren().addAll(header, controls, reportArea);
        loadTargets();
        return root;
    }

    //fills the list of things a report can be about
    private void loadTargets() {
        allTargets = new ArrayList<>();
        if (STUDENT_REPORT.equals(typeCombo.getValue())) {
            List<StudentRecord> students = StudentRepository.getAllStudents();
            SortUtils.sortStudentsById(students);
            allTargets.addAll(students);
        } else {
            allTargets.add(ALL);
            allTargets.addAll(AssessmentRepository.getAllAssessments());
        }
        applyFilter();
    }

    //narrows the list with a linear search on the text each item shows
    private void applyFilter() {
        String query = filterField.getText().trim();
        List<Object> shown = query.isEmpty() ? allTargets
                : SearchUtils.linearSearch(allTargets, Object::toString, query);
        targetCombo.setItems(FXCollections.observableArrayList(shown));
        if (!shown.isEmpty()) {
            targetCombo.getSelectionModel().selectFirst();
        }
    }

    private void generate() {
        Object target = targetCombo.getValue();
        if (target == null) {
            reportArea.setText("Nothing to report on yet. Add a student or create an assessment first.");
            return;
        }

        String name;
        if (target instanceof StudentRecord) {
            StudentRecord student = (StudentRecord) target;
            List<AttemptRecord> attempts = AttemptHistoryRepository.getAttemptsForStudent(student.username);
            reportArea.setText(ReportGenerator.studentReport(student, attempts));
            name = "student_" + student.id;
        } else {
            String title = target.toString();
            List<AttemptRecord> attempts = ALL.equals(title)
                    ? new ArrayList<>(AttemptHistoryRepository.getAllAttempts())
                    : AttemptHistoryRepository.getAttemptsForAssessment(title);
            reportArea.setText(ReportGenerator.assessmentReport(title, attempts));
            name = "assessment_" + title;
        }
        suggestedFileName = name.replaceAll("[^A-Za-z0-9._-]", "_") + "_report.txt";
    }

    private void export() {
        String text = reportArea.getText();
        if (text == null || !text.startsWith("=")) { // a generated report always starts with a line of "="
            new Alert(Alert.AlertType.INFORMATION, "Generate a report first.").showAndWait();
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Report");
        chooser.setInitialFileName(suggestedFileName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text files", "*.txt"));
        File file = chooser.showSaveDialog(reportArea.getScene().getWindow());
        if (file == null) {
            return; // cancelled
        }

        try {
            Files.writeString(file.toPath(), text);
            new Alert(Alert.AlertType.INFORMATION, "Report saved to:\n" + file.getAbsolutePath()).showAndWait();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not save the report: " + e.getMessage()).showAndWait();
        }
    }
}
