package AccPrisma;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

//Student dashboard controller - mirrors StudentDashboardPanel: sidebar
//buttons get tracked so they can all be locked/unlocked together while an
//assessment is active, and My Results rebuilds itself from
//AttemptHistoryRepository every time it's opened.
public class StudentDashboardController {

    @FXML private StackPane contentPane;
    @FXML private VBox sidebar;
    @FXML private Label brandLabel, userNameLabel, userRoleLabel;
    @FXML private VBox userText;
    @FXML private StackPane avatarHolder;
    @FXML private Button menuButton;
    @FXML private HBox bellHolder; // the notification bell sits here, in the sidebar header next to the menu button
    @FXML private Button dashboardButton, takeAssessmentButton, myResultsButton,
            myProgressButton, settingsButton, logoutButton;

    private final List<Button> sidebarButtons = new ArrayList<>();
    private boolean compact = false;
    private List<Button> navButtons;
    private final NotificationBell bell = new NotificationBell();
    private Node takeAssessmentView;
    private TakeAssessmentController takeAssessmentController;
    private String currentUsername = "unknown";

    @FXML
    public void initialize() {
        bellHolder.getChildren().add(bell);
        SidebarUtil.setMenuIcon(menuButton);
        SidebarUtil.setIcon(dashboardButton, Icons.HOME);
        SidebarUtil.setIcon(takeAssessmentButton, Icons.ASSESSMENT);
        SidebarUtil.setIcon(myResultsButton, Icons.RESULTS);
        SidebarUtil.setIcon(myProgressButton, Icons.PROGRESS);
        SidebarUtil.setIcon(settingsButton, Icons.SETTINGS);
        SidebarUtil.setIcon(logoutButton, Icons.LOGOUT);
        SidebarUtil.fillAvatar(avatarHolder);
        navButtons = List.of(dashboardButton, takeAssessmentButton, myResultsButton, myProgressButton, settingsButton);
        SidebarUtil.setActive(navButtons, dashboardButton);
        sidebarButtons.addAll(List.of(dashboardButton, takeAssessmentButton, myResultsButton,
                myProgressButton, settingsButton, logoutButton));

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("TakeAssessment.fxml"));
            takeAssessmentView = loader.load();
            takeAssessmentController = loader.getController();
            takeAssessmentController.setCallbacks(
                    () -> setSidebarEnabled(false),   // called when the student clicks "Start Assessment"
                    () -> setSidebarEnabled(true)      // called when the assessment is submitted or time runs out
            );
        } catch (Exception e) {
            takeAssessmentView = new Label("Could not load Take Assessment: " + e.getMessage());
        }

        showNode(buildOverviewCard());
    }

    //called by LoginController right after a successful student login
    public void setCurrentUsername(String username) {
        this.currentUsername = username;
        bell.setUsername(username); // shows this student's unread count
        userNameLabel.setText(StudentRepository.displayName(username));
        SidebarUtil.setActive(navButtons, dashboardButton);
        showNode(buildOverviewCard());
        if (takeAssessmentController != null) {
            takeAssessmentController.setCurrentUsername(username);
        }
    }

    private void setSidebarEnabled(boolean enabled) {
        for (Button button : sidebarButtons) {
            button.setDisable(!enabled);
        }
        bell.setEnabled(enabled);
        if (enabled) {
            bell.refreshBadge(); // the result of the assessment that just ended is already under the bell
        }
    }

    private void showNode(Node node) {
        if (!node.getStyleClass().contains("page")) {
            node.getStyleClass().add("page"); // gives every screen the same padding (prisma-layout.css)
        }
        contentPane.getChildren().setAll(node);
    }

    //hamburger button: shrinks the sidebar to icons only, click again to bring the text back
    @FXML
    private void onToggleMenu() {
        compact = !compact;
        SidebarUtil.setCompact(sidebar,
                List.of(dashboardButton, takeAssessmentButton, myResultsButton,
                        myProgressButton, settingsButton, logoutButton),
                List.of(brandLabel, userText), compact);
    }

    @FXML
    private void onDashboard() {
        SidebarUtil.setActive(navButtons, dashboardButton);
        showNode(buildOverviewCard());
    } // recalculated from the latest attempts

    @FXML
    private void onTakeAssessment() {
        SidebarUtil.setActive(navButtons, takeAssessmentButton);
        takeAssessmentController.refreshAvailableAssessments(); // pick up any assessments added since last visit
        showNode(takeAssessmentView);
    }

    @FXML
    private void onMyResults() {
        SidebarUtil.setActive(navButtons, myResultsButton);
        showNode(buildMyResults());
    }
    @FXML
    private void onMyProgress() {
        SidebarUtil.setActive(navButtons, myProgressButton);
        showNode(buildMyProgress());
    }
    @FXML
    private void onSettings() {
        SidebarUtil.setActive(navButtons, settingsButton);
        showNode(new SettingsView(currentUsername, "student").build());
    }

    @FXML
    private void onLogout() {
        bell.setUsername(null); // closes the list and clears the badge for the next person
        ViewManager.show(ViewManager.LANDING);
    }

    //rebuilds the My Results screen from AttemptHistoryRepository, sorted by
    //score descending - demonstrates Sorting (one of the proposal's data structures/algorithms)
    //My Results: summary cards on top, then one card per attempt (score, pass/review badge,
    //score bar and a chip for each reading competency) instead of plain lines of text.
    private VBox buildMyResults() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(10));
        Label resultsTitle = boldLabel("My Results", 24);
        resultsTitle.getStyleClass().add("page-title");
        Label resultsSub = new Label("Your scores for every assessment you have taken.");
        resultsSub.getStyleClass().add("page-subtitle");
        root.getChildren().addAll(resultsTitle, resultsSub);

        List<AttemptRecord> attempts = AttemptHistoryRepository.getAttemptsForStudent(currentUsername);
        SortUtils.mergeSortByScoreDescending(attempts); // recursive merge sort, per Chapter II's named algorithm

        if (attempts.isEmpty()) {
            Label empty = new Label("You haven't taken any assessments yet.");
            empty.getStyleClass().add("card");
            root.getChildren().add(empty);
            return root;
        }

        int best = attempts.get(0).scorePercent; // list is sorted highest first
        HBox summary = new HBox(14,
                statCard("Assessments Taken", String.valueOf(attempts.size()), Icons.ASSESSMENT),
                statCard("Average Score", ProgressCalculator.averageScore(attempts) + "%", Icons.PROGRESS),
                statCard("Best Score", best + "%", Icons.RESULTS));
        root.getChildren().add(summary);

        VBox list = new VBox(12);
        for (AttemptRecord attempt : attempts) {
            list.getChildren().add(buildResultCard(attempt));
        }
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("transparent-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getChildren().add(scroll);
        return root;
    }

    private VBox buildResultCard(AttemptRecord attempt) {
        boolean passed = attempt.scorePercent >= ProgressCalculator.PASSING_MARK;

        Label title = boldLabel(attempt.assessmentTitle, 17);
        Label date = new Label(attempt.dateTime);
        date.getStyleClass().add("stat-label");
        Label badge = new Label(passed ? "Passed" : "Needs Review");
        badge.getStyleClass().addAll("badge", passed ? "badge-pass" : "badge-review");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label percent = boldLabel(attempt.scorePercent + "%", 30);
        percent.getStyleClass().add("stat-value");
        Label raw = new Label(attempt.correctCount + " of " + attempt.totalCount + " correct");
        raw.getStyleClass().add("stat-label");
        VBox scoreBox = new VBox(0, percent, raw);
        scoreBox.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

        HBox top = new HBox(12, new VBox(2, title, date), spacer, badge, scoreBox);
        top.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        ProgressBar bar = new ProgressBar(attempt.scorePercent / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);

        FlowPane chips = new FlowPane(8, 8);
        for (Map.Entry<String, int[]> e : attempt.competencyBreakdown.entrySet()) {
            Label chip = new Label(e.getKey() + "  " + e.getValue()[0] + "/" + e.getValue()[1]);
            chip.getStyleClass().add("chip");
            chips.getChildren().add(chip);
        }

        VBox card = new VBox(10, top, bar, chips);
        card.getStyleClass().add("card");
        return card;
    }

    //Overview: rebuilt from this student's real attempts every time the Dashboard
    //is opened. The numbers come from ProgressCalculator (no GUI code), and this
    //method only lays them out on screen.
    private VBox buildOverviewCard() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(10));

        List<AttemptRecord> attempts = AttemptHistoryRepository.getAttemptsForStudent(currentUsername); // oldest first
        Map<String, Integer> byCompetency = ProgressCalculator.competencyPercentCorrect(attempts);
        int improvement = ProgressCalculator.improvement(attempts);

        Label welcomeLabel = boldLabel("Welcome back, " + StudentRepository.displayName(currentUsername) + "!", 24);
        welcomeLabel.getStyleClass().add("page-title");
        Label welcomeSub = new Label("Here's how your reading progress is going.");
        welcomeSub.getStyleClass().add("page-subtitle");

        HBox statsPanel = new HBox(14,
                statCard("Assessments Taken", String.valueOf(attempts.size()), Icons.ASSESSMENT),
                statCard("Average Score", ProgressCalculator.averageScore(attempts) + "%", Icons.PROGRESS),
                statCard("Improvement", (improvement > 0 ? "+" : "") + improvement + "%", Icons.ANALYSIS),
                statCard("Focus Area", ProgressCalculator.focusArea(byCompetency), Icons.RESULTS));

        HBox lowerPanel = new HBox(14, buildRecentAssessmentsPanel(attempts), buildAreaPerformancePanel(byCompetency));
        for (Node n : lowerPanel.getChildren()) {
            HBox.setHgrow(n, Priority.ALWAYS);
            ((Region) n).setMaxWidth(Double.MAX_VALUE);
            ((Region) n).setPrefWidth(300);
        }

        root.getChildren().addAll(welcomeLabel, welcomeSub, statsPanel, lowerPanel);
        lowerPanel.setPrefHeight(360);
        lowerPanel.setMaxHeight(360);
        return root;
    }

    //Recent Assessments: the student's last 3 attempts, newest first. The list
    //is in the order the attempts happened, so this walks it backwards.
    private VBox buildRecentAssessmentsPanel(List<AttemptRecord> attempts) {
        VBox panel = new VBox(4);
        panel.setPadding(new Insets(8));
        panel.getStyleClass().add("card");
        panel.getChildren().add(boldLabel("Recent Assessments", 13));

        int shown = 0;
        for (int i = attempts.size() - 1; i >= 0 && shown < 3; i--) {
            panel.getChildren().add(assessmentRow(attempts.get(i).assessmentTitle, attempts.get(i).dateTime));
            shown++;
        }
        if (shown == 0) {
            panel.getChildren().add(new Label("No assessments taken yet."));
        }
        return panel;
    }

    private HBox assessmentRow(String name, String date) {
        return new HBox(20, new Label(name), new Label(date));
    }

    //Area Performance: one bar per competency the student has answered
    //questions in, showing the percent they got correct.
    private VBox buildAreaPerformancePanel(Map<String, Integer> byCompetency) {
        VBox panel = new VBox(4);
        panel.setPadding(new Insets(8));
        panel.getStyleClass().add("card");
        panel.getChildren().add(boldLabel("Area Performance", 13));

        if (byCompetency.isEmpty()) {
            panel.getChildren().add(new Label("Take an assessment to see your performance."));
        }
        for (Map.Entry<String, Integer> entry : byCompetency.entrySet()) {
            panel.getChildren().add(performanceRow(entry.getKey(), entry.getValue()));
        }

        //competency gaps: the areas below the gap mark, so the student knows what to work on
        if (!byCompetency.isEmpty()) {
            List<String> gaps = ProgressCalculator.gapCompetencies(byCompetency);
            Label gapLabel = new Label(gaps.isEmpty()
                    ? "No competency gaps found."
                    : "Gaps (below " + ProgressCalculator.GAP_THRESHOLD + "%): " + String.join(", ", gaps));
            gapLabel.setWrapText(true);
            panel.getChildren().add(gapLabel);
        }
        return panel;
    }

    //My Progress (Figure 7): a summary, a LineChart of the student's scores over
    //time (oldest to newest), and the per-competency bars. JavaFX has charts
    //built in, so no custom drawing is needed here.
    private VBox buildMyProgress() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(10));

        List<AttemptRecord> attempts = AttemptHistoryRepository.getAttemptsForStudent(currentUsername); // oldest first
        Map<String, Integer> byCompetency = ProgressCalculator.competencyPercentCorrect(attempts);
        int improvement = ProgressCalculator.improvement(attempts);

        HBox summary = new HBox(14,
                statCard("Average Score", ProgressCalculator.averageScore(attempts) + "%", Icons.PROGRESS),
                statCard("Assessments Taken", String.valueOf(attempts.size()), Icons.ASSESSMENT),
                statCard("Improvement", (improvement > 0 ? "+" : "") + improvement + "%", Icons.ANALYSIS));

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Attempt");
        NumberAxis yAxis = new NumberAxis(0, 100, 25);
        yAxis.setLabel("Score (%)");
        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Score Over Time");
        chart.setLegendVisible(false);
        chart.setPrefHeight(280);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (int i = 0; i < attempts.size(); i++) {
            series.getData().add(new XYChart.Data<>("#" + (i + 1), attempts.get(i).scorePercent));
        }
        chart.getData().add(series);

        HBox lower = new HBox(10, chart, buildAreaPerformancePanel(byCompetency));
        HBox.setHgrow(chart, Priority.ALWAYS);

        Label progressTitle = boldLabel("My Progress", 24);
        progressTitle.getStyleClass().add("page-title");
        Label progressSub = new Label("Track your reading comprehension progress.");
        progressSub.getStyleClass().add("page-subtitle");
        root.getChildren().addAll(progressTitle, progressSub, summary, lower);
        return root;
    }

    private HBox performanceRow(String label, int percent) {
        Label nameLabel = new Label(label);
        nameLabel.setPrefWidth(175);
        nameLabel.setMinWidth(175);
        ProgressBar bar = new ProgressBar(percent / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);
        Label percentLabel = new Label(percent + "%");
        HBox row = new HBox(10, nameLabel, bar, percentLabel);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return row;
    }

    //stat card: label and big number on the left, icon on the right (see the .stat-card rules in the CSS)
    private HBox statCard(String label, String value, String iconPath) {
        Label name = new Label(label);
        name.getStyleClass().add("stat-label");
        Label number = boldLabel(value, 28);
        number.getStyleClass().add("stat-value");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox card = new HBox(8, new VBox(4, name, number), spacer, Icons.of(iconPath, 40));
        card.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        card.getStyleClass().add("stat-card");
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private Label boldLabel(String text, int size) {
        Label label = new Label(text);
        label.setFont(Font.font("System", FontWeight.BOLD, size));
        return label;
    }
}