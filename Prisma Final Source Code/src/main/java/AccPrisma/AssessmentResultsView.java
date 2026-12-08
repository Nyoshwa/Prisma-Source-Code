package AccPrisma;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

//Teacher > Research & Analysis: the "Assessment Results" screen from Figure 6.
//A teacher picks an assessment (or all of them) and sees four tabs:
//  Overview        - totals, average, and performance per competency
//  Misconceptions  - bar chart of the most common misconceptions, plus interventions
//  Item Analysis   - how many students got each question right
//  Student List    - one row per student with scores, weakest competency and gaps
//Competencies and students are ordered with MERGE SORT, and the student list has a
//LINEAR search box.
public class AssessmentResultsView {

    private static final String ALL = "All Assessments";

    private final ComboBox<String> assessmentCombo = new ComboBox<>();
    private final Tab overviewTab = new Tab("Overview");
    private final Tab misconceptionsTab = new Tab("Misconceptions");
    private final Tab itemTab = new Tab("Item Analysis");
    private final Tab studentTab = new Tab("Student List");

    public Node build() {
        VBox root = new VBox(8);
        root.setPadding(new Insets(10));

        Label header = bold("Assessment Results", 24);
        header.getStyleClass().add("page-title");
        Label breadcrumb = new Label("Research and Analysis > Assessment Results");
        breadcrumb.getStyleClass().add("page-subtitle");

        List<String> titles = new ArrayList<>();
        titles.add(ALL);
        for (Assessment assessment : AssessmentRepository.getAllAssessments()) {
            titles.add(assessment.title);
        }
        assessmentCombo.setItems(FXCollections.observableArrayList(titles));
        assessmentCombo.getSelectionModel().selectFirst();
        assessmentCombo.valueProperty().addListener((obs, oldVal, newVal) -> loadTabs());

        TabPane tabs = new TabPane(overviewTab, misconceptionsTab, itemTab, studentTab);
        for (Tab tab : tabs.getTabs()) {
            tab.setClosable(false);
        }
        VBox.setVgrow(tabs, Priority.ALWAYS);

        root.getChildren().addAll(header, breadcrumb, assessmentCombo, tabs);
        loadTabs();
        return root;
    }

    //rebuilds all four tabs for whatever assessment is selected
    private void loadTabs() {
        String selected = assessmentCombo.getValue();
        boolean all = selected == null || ALL.equals(selected);
        List<AttemptRecord> attempts = all
                ? new ArrayList<>(AttemptHistoryRepository.getAllAttempts())
                : AttemptHistoryRepository.getAttemptsForAssessment(selected);

        overviewTab.setContent(scrollable(buildOverview(attempts)));
        misconceptionsTab.setContent(scrollable(buildMisconceptions(attempts)));
        itemTab.setContent(scrollable(buildItemAnalysis(all ? null : selected, attempts)));
        studentTab.setContent(buildStudentList(attempts));
    }

    //--- Overview ---
    private Node buildOverview(List<AttemptRecord> attempts) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(10));
        if (attempts.isEmpty()) {
            box.getChildren().add(new Label("No attempts recorded for this selection yet."));
            return box;
        }

        int highest = 0;
        int lowest = 100;
        for (AttemptRecord a : attempts) {
            highest = Math.max(highest, a.scorePercent);
            lowest = Math.min(lowest, a.scorePercent);
        }
        int students = StudentSummary.build(attempts).size();

        HBox stats = new HBox(10,
                statCard("Attempts", String.valueOf(attempts.size())),
                statCard("Students", String.valueOf(students)),
                statCard("Average Score", ProgressCalculator.averageScore(attempts) + "%"),
                statCard("Highest", highest + "%"),
                statCard("Lowest", lowest + "%"),
                statCard("At Risk Students", String.valueOf(
                        ProgressCalculator.countAtRiskStudents(attempts, ProgressCalculator.PASSING_MARK))));

        //competency performance, weakest first (merge sort)
        List<Map.Entry<String, Integer>> rows = new ArrayList<>(
                ProgressCalculator.competencyPercentCorrect(attempts).entrySet());
        SortUtils.mergeSort(rows, (a, b) -> Integer.compare(a.getValue(), b.getValue()));

        VBox performance = new VBox(4);
        performance.getChildren().add(bold("Performance by Competency (weakest first)", 13));
        for (Map.Entry<String, Integer> row : rows) {
            boolean gap = row.getValue() < ProgressCalculator.GAP_THRESHOLD;
            Label name = new Label(row.getKey());
            name.setPrefWidth(160);
            ProgressBar bar = new ProgressBar(row.getValue() / 100.0);
            bar.setPrefWidth(220);
            performance.getChildren().add(new HBox(5, name, bar,
                    new Label(row.getValue() + "%" + (gap ? "  - gap" : ""))));
        }

        box.getChildren().addAll(stats, performance);
        return box;
    }

    //--- Misconceptions (Figure 6) ---
    private Node buildMisconceptions(List<AttemptRecord> attempts) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(10));

        Map<String, Integer> share = ProgressCalculator.misconceptionShare(attempts);
        if (share.isEmpty()) {
            box.getChildren().add(new Label(attempts.isEmpty()
                    ? "No attempts recorded for this selection yet."
                    : "No incorrect answers recorded - no misconceptions found."));
            return box;
        }

        //biggest misconception first (merge sort)
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(share.entrySet());
        SortUtils.mergeSort(entries, (a, b) -> Integer.compare(b.getValue(), a.getValue()));

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis(0, 100, 10);
        yAxis.setLabel("% of incorrect answers");
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Most Common Misconceptions");
        chart.setLegendVisible(false);
        chart.setPrefHeight(320);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : entries) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        chart.getData().add(series);
        HBox.setHgrow(chart, Priority.ALWAYS);

        Label aboutTitle = bold("About Misconceptions", 13);
        Label aboutText = new Label("These results show the reading areas where students commonly "
                + "have difficulty. Each bar is that competency's share of all incorrect answers. "
                + "Use this information to plan targeted interventions.");
        aboutText.setWrapText(true);
        VBox about = new VBox(6, aboutTitle, aboutText);
        about.setPrefWidth(230);
        about.setMinWidth(230);
        about.setPadding(new Insets(8));
        about.getStyleClass().add("card");

        Button interventions = new Button("View Recommendation Interventions");
        interventions.setOnAction(e -> showInterventions(attempts));

        box.getChildren().addAll(new HBox(10, chart, about), interventions);
        return box;
    }

    //shows a suggested action for every competency gap
    private void showInterventions(List<AttemptRecord> attempts) {
        Map<String, Integer> percent = ProgressCalculator.competencyPercentCorrect(attempts);
        List<String> gaps = ProgressCalculator.gapCompetencies(percent);

        StringBuilder text = new StringBuilder();
        if (gaps.isEmpty()) {
            text.append("No competency gaps found. Every area is at or above ")
                    .append(ProgressCalculator.GAP_THRESHOLD).append("% correct.");
        } else {
            for (String gap : gaps) {
                text.append(gap).append(" (").append(percent.get(gap)).append("% correct)\n  ")
                        .append(ReportGenerator.recommendationFor(gap)).append("\n\n");
            }
        }
        Alert alert = new Alert(Alert.AlertType.INFORMATION, text.toString().trim());
        alert.setTitle("Recommended Interventions");
        alert.setHeaderText("Recommended Interventions");
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    //--- Item Analysis ---
    private static class ItemStat {
        final int number;
        final String text;
        final String competency;
        final int percentCorrect;

        ItemStat(int number, String text, String competency, int percentCorrect) {
            this.number = number;
            this.text = text;
            this.competency = competency;
            this.percentCorrect = percentCorrect;
        }

        String difficulty() {
            if (percentCorrect >= 80) return "Easy";
            if (percentCorrect >= 50) return "Moderate";
            return "Hard";
        }
    }

    //For one assessment: out of the attempts that saved per-question results, how many
    //students answered each question correctly. (Attempts saved by older versions of the
    //app have no per-question results, so they are skipped here.)
    private Node buildItemAnalysis(String assessmentTitle, List<AttemptRecord> attempts) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(10));

        if (assessmentTitle == null) {
            box.getChildren().add(new Label("Select a single assessment above to see its item analysis."));
            return box;
        }
        Assessment assessment = null;
        for (Assessment candidate : AssessmentRepository.getAllAssessments()) {
            if (candidate.title.equals(assessmentTitle)) {
                assessment = candidate;
                break;
            }
        }
        if (assessment == null) {
            box.getChildren().add(new Label("Assessment not found."));
            return box;
        }

        int questionCount = assessment.questions.size();
        int[] correct = new int[questionCount];
        int used = 0;
        for (AttemptRecord attempt : attempts) {
            if (attempt.itemResults.length() != questionCount) {
                continue;
            }
            used++;
            for (int i = 0; i < questionCount; i++) {
                if (attempt.itemResults.charAt(i) == '1') {
                    correct[i]++;
                }
            }
        }
        if (used == 0) {
            box.getChildren().add(new Label("No question-level results yet for this assessment."));
            return box;
        }

        List<ItemStat> items = new ArrayList<>();
        for (int i = 0; i < questionCount; i++) {
            Question q = assessment.questions.get(i);
            items.add(new ItemStat(i + 1, q.questionText, q.competency, (correct[i] * 100) / used));
        }

        ComboBox<String> sortCombo = new ComboBox<>(
                FXCollections.observableArrayList("Question order", "Hardest first"));
        sortCombo.getSelectionModel().selectFirst();

        TableView<ItemStat> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(TableUtil.<ItemStat>column("#", i -> String.valueOf(i.number), 40));
        table.getColumns().add(TableUtil.<ItemStat>column("Question", i -> i.text, 360));
        table.getColumns().add(TableUtil.<ItemStat>column("Competency", i -> i.competency, 150));
        table.getColumns().add(TableUtil.<ItemStat>column("% Correct", i -> i.percentCorrect + "%", 80));
        table.getColumns().add(TableUtil.<ItemStat>column("Difficulty", i -> i.difficulty(), 90));
        table.setPrefHeight(320);

        Runnable refresh = () -> {
            List<ItemStat> rows = new ArrayList<>(items);
            if ("Hardest first".equals(sortCombo.getValue())) {
                SortUtils.mergeSort(rows, (a, b) -> Integer.compare(a.percentCorrect, b.percentCorrect));
            }
            table.getItems().setAll(rows);
        };
        sortCombo.valueProperty().addListener((obs, oldVal, newVal) -> refresh.run());
        refresh.run();

        box.getChildren().addAll(new Label("Based on " + used + " attempt(s)."), sortCombo, table);
        return box;
    }

    //--- Student List ---
    private Node buildStudentList(List<AttemptRecord> attempts) {
        VBox box = new VBox(8);
        box.setPadding(new Insets(10));
        if (attempts.isEmpty()) {
            box.getChildren().add(new Label("No attempts recorded for this selection yet."));
            return box;
        }

        List<StudentSummary> summaries = StudentSummary.build(attempts);

        TextField searchField = new TextField();
        searchField.setPromptText("Search by ID, name, or username (linear search)");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        ComboBox<String> sortCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Student ID", "Name", "Average score (high to low)", "Weakest competency"));
        sortCombo.getSelectionModel().selectFirst();

        TableView<StudentSummary> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(TableUtil.<StudentSummary>column("Student ID", s -> s.studentId, 100));
        table.getColumns().add(TableUtil.<StudentSummary>column("Name", s -> s.fullName, 160));
        table.getColumns().add(TableUtil.<StudentSummary>column("Attempts", s -> String.valueOf(s.attemptCount), 70));
        table.getColumns().add(TableUtil.<StudentSummary>column("Average", s -> s.averageScore + "%", 70));
        table.getColumns().add(TableUtil.<StudentSummary>column("Latest", s -> s.latestScore + "%", 70));
        table.getColumns().add(TableUtil.<StudentSummary>column("Weakest Competency", s -> s.weakestCompetency, 160));
        table.getColumns().add(TableUtil.<StudentSummary>column("Competency Gaps",
                s -> s.gaps.isEmpty() ? "None" : String.join(", ", s.gaps), 240));
        table.getColumns().add(TableUtil.<StudentSummary>column("Status", s -> s.atRisk ? "At Risk" : "On Track", 80));
        VBox.setVgrow(table, Priority.ALWAYS);

        //sort with merge sort, then filter with linear search
        Runnable refresh = () -> {
            List<StudentSummary> rows = new ArrayList<>(summaries);
            SortUtils.mergeSort(rows, orderFor(sortCombo.getValue()));
            String query = searchField.getText().trim();
            if (!query.isEmpty()) {
                rows = SearchUtils.linearSearch(rows, s -> s.studentId + " " + s.fullName + " " + s.username, query);
            }
            table.getItems().setAll(rows);
        };
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refresh.run());
        sortCombo.valueProperty().addListener((obs, oldVal, newVal) -> refresh.run());
        refresh.run();

        box.getChildren().addAll(new HBox(5, searchField, sortCombo), table);
        return box;
    }

    private static Comparator<StudentSummary> orderFor(String option) {
        if ("Name".equals(option)) {
            return (a, b) -> a.fullName.compareToIgnoreCase(b.fullName);
        }
        if ("Average score (high to low)".equals(option)) {
            return (a, b) -> Integer.compare(b.averageScore, a.averageScore);
        }
        if ("Weakest competency".equals(option)) {
            return (a, b) -> a.weakestCompetency.compareToIgnoreCase(b.weakestCompetency);
        }
        return (a, b) -> a.studentId.compareToIgnoreCase(b.studentId);
    }

    //--- small helpers ---
    private ScrollPane scrollable(Node content) {
        ScrollPane pane = new ScrollPane(content);
        pane.setFitToWidth(true);
        return pane;
    }

    private VBox statCard(String label, String value) {
        VBox card = new VBox(4, new Label(label), bold(value, 22));
        card.getStyleClass().add("stat-card");
        return card;
    }

    private Label bold(String text, int size) {
        Label label = new Label(text);
        label.setFont(Font.font("System", FontWeight.BOLD, size));
        return label;
    }
}
