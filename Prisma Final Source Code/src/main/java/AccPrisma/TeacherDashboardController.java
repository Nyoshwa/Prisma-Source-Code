package AccPrisma;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;
import java.util.Map;

//Teacher dashboard controller: a sidebar that swaps the center content area.
//The heavier screens live in their own classes (StudentsView, AssessmentResultsView,
//ReportsView) and are rebuilt fresh from the repositories every time they're opened,
//so they always show the latest data. This class builds the Dashboard overview
//(Figure 3): four stat cards, Recent Assessments, a Misconceptions pie chart, and
//System Announcements.
public class TeacherDashboardController {

    @FXML private StackPane contentPane;
    @FXML private VBox sidebar;
    @FXML private Label brandLabel, userNameLabel, userRoleLabel;
    @FXML private HBox userCard;
    @FXML private VBox userText;
    @FXML private StackPane avatarHolder;
    @FXML private Button menuButton, dashboardButton, assessmentButton, studentsButton,
            researchButton, reportsButton, settingsButton, logoutButton;

    private boolean compact = false;
    private List<Button> navButtons;

    private Node assessmentCard;
    private String currentUsername = "teacher";

    @FXML
    public void initialize() {
        SidebarUtil.setMenuIcon(menuButton);
        SidebarUtil.setIcon(dashboardButton, Icons.HOME);
        SidebarUtil.setIcon(assessmentButton, Icons.ASSESSMENT);
        SidebarUtil.setIcon(studentsButton, Icons.STUDENTS);
        SidebarUtil.setIcon(researchButton, Icons.ANALYSIS);
        SidebarUtil.setIcon(reportsButton, Icons.RESULTS);
        SidebarUtil.setIcon(settingsButton, Icons.SETTINGS);
        SidebarUtil.setIcon(logoutButton, Icons.LOGOUT);
        SidebarUtil.fillAvatar(avatarHolder);
        navButtons = List.of(dashboardButton, assessmentButton, studentsButton, researchButton,
                reportsButton, settingsButton);
        assessmentCard = buildAssessmentCard();
        SidebarUtil.setActive(navButtons, dashboardButton);
        showNode(buildOverviewCard());
    }

    //called by LoginController right after a successful instructor login
    public void setCurrentUsername(String username) {
        this.currentUsername = username;
        userNameLabel.setText(username.isEmpty() ? "Teacher"
                : username.substring(0, 1).toUpperCase() + username.substring(1));
        SidebarUtil.setActive(navButtons, dashboardButton);
        showNode(buildOverviewCard()); // start on a fresh dashboard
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
                List.of(dashboardButton, assessmentButton, studentsButton, researchButton,
                        reportsButton, settingsButton, logoutButton),
                List.of(brandLabel, userText), compact);
    }

    @FXML
    private void onDashboard() { // recalculated from the latest data
        SidebarUtil.setActive(navButtons, dashboardButton);
        showNode(buildOverviewCard());
    }
    @FXML
    private void onAssessment() {
        SidebarUtil.setActive(navButtons, assessmentButton);
        showNode(assessmentCard);
    }
    @FXML
    private void onStudents() {
        SidebarUtil.setActive(navButtons, studentsButton);
        showNode(new StudentsView().build());
    }
    @FXML
    private void onResearch() {
        SidebarUtil.setActive(navButtons, researchButton);
        showNode(new AssessmentResultsView().build());
    }
    @FXML
    private void onReports() {
        SidebarUtil.setActive(navButtons, reportsButton);
        showNode(new ReportsView().build());
    }
    @FXML
    private void onSettings() {
        SidebarUtil.setActive(navButtons, settingsButton);
        showNode(new SettingsView(currentUsername, "instructor").build());
    }

    @FXML
    private void onLogout() {
        ViewManager.show(ViewManager.LANDING);
    }

    //--- Assessment section: embeds the CreateAssessment form ---
    private Node buildAssessmentCard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("CreateAssessment.fxml"));
            return loader.load();
        } catch (Exception e) {
            return new Label("Could not load Create Assessment: " + e.getMessage());
        }
    }

    //--- Overview: rebuilt from real data every time the Dashboard is opened ---
    //Totals come from the student records and the two repositories, and the averages
    //come from ProgressCalculator, so nothing here is hardcoded.
    //"At risk" means a student whose average score is below the passing mark (60%).
    private VBox buildOverviewCard() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(10));

        List<AttemptRecord> allAttempts = AttemptHistoryRepository.getAllAttempts();

        Label title = boldLabel("Welcome back, Teacher!", 24);
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Here is an overview of your class.");
        subtitle.getStyleClass().add("page-subtitle");

        HBox statsPanel = new HBox(14,
                statCard("Total Students", String.valueOf(StudentRepository.count()), Icons.STUDENTS),
                statCard("Assessments", String.valueOf(AssessmentRepository.getAllAssessments().size()), Icons.ASSESSMENT),
                statCard("Average Score", ProgressCalculator.averageScore(allAttempts) + "%", Icons.PROGRESS),
                statCard("At Risk Students", String.valueOf(
                        ProgressCalculator.countAtRiskStudents(allAttempts, ProgressCalculator.PASSING_MARK)), Icons.WARNING));

        HBox lowerPanel = new HBox(10, buildRecentAssessmentsPanel(allAttempts), buildMisconceptionsPanel(allAttempts));
        HBox.setHgrow(lowerPanel.getChildren().get(1), Priority.ALWAYS);
        lowerPanel.setSpacing(14);
        lowerPanel.setPrefHeight(340);
        lowerPanel.setMaxHeight(340);

        root.getChildren().addAll(title, subtitle, statsPanel, lowerPanel, buildAnnouncementsPanel());
        return root;
    }

    //Recent Assessments: the last 3 attempts by any student, newest first.
    private VBox buildRecentAssessmentsPanel(List<AttemptRecord> allAttempts) {
        VBox panel = new VBox(4);
        panel.setPadding(new Insets(8));
        panel.getStyleClass().add("card");
        panel.setPrefWidth(340);
        panel.setMinWidth(340);

        Button viewAll = new Button("View All");
        viewAll.setOnAction(e -> onReports());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        panel.getChildren().add(new HBox(10, boldLabel("Recent Assessments", 13), spacer, viewAll));

        int shown = 0;
        for (int i = allAttempts.size() - 1; i >= 0 && shown < 3; i--) {
            AttemptRecord a = allAttempts.get(i);
            panel.getChildren().add(assessmentRow(
                    StudentRepository.displayName(a.studentUsername) + " - " + a.assessmentTitle, a.dateTime));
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

    //Misconceptions Overview (pie chart): each competency's share of all the wrong
    //answers students have given, so the biggest slice is the area the class struggles with most.
    private VBox buildMisconceptionsPanel(List<AttemptRecord> allAttempts) {
        VBox panel = new VBox(4);
        panel.setPadding(new Insets(8));
        panel.getStyleClass().add("card");
        panel.getChildren().add(boldLabel("Misconceptions Overview", 13));

        Map<String, Integer> wrongCounts = ProgressCalculator.wrongAnswersByCompetency(allAttempts);
        Map<String, Integer> share = ProgressCalculator.misconceptionShare(allAttempts);

        if (wrongCounts.isEmpty()) {
            panel.getChildren().add(new Label("No results yet."));
            return panel;
        }

        PieChart chart = new PieChart();
        chart.setLabelsVisible(false);
        chart.setLegendSide(Side.RIGHT);
        chart.setPrefHeight(220);
        for (Map.Entry<String, Integer> entry : wrongCounts.entrySet()) {
            chart.getData().add(new PieChart.Data(
                    entry.getKey() + " (" + share.get(entry.getKey()) + "%)", entry.getValue()));
        }
        panel.getChildren().add(chart);
        return panel;
    }

    //System Announcements box from Figure 3
    private VBox buildAnnouncementsPanel() {
        VBox panel = new VBox(4);
        panel.setPadding(new Insets(8));
        panel.getStyleClass().add("card");
        panel.getChildren().addAll(boldLabel("System Announcements", 13),
                new Label("No announcements at this time."));
        return panel;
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
