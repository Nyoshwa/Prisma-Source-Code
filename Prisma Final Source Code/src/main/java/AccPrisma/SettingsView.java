package AccPrisma;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;

//Settings screen shared by the teacher and the student dashboards (opened from the
//"Settings" sidebar button). It has two tabs:
//  Profile - who is logged in (name, ID, grade and section for a student; account
//            details and totals for a teacher) and a Change Password form.
//  About   - what PRISMA is, who made it, and which data structures and algorithms
//            it uses.
//The Profile tab is rebuilt from the saved data every time Settings is opened.
public class SettingsView {

    private final String username;
    private final boolean isStudent;

    //role is "student" or "instructor", the same names the accounts file uses
    public SettingsView(String username, String role) {
        this.username = username;
        this.isStudent = "student".equals(role);
    }

    public Node build() {
        VBox root = new VBox(8);
        root.setPadding(new Insets(10));

        Tab profileTab = new Tab("Profile", scrollable(buildProfile()));
        Tab aboutTab = new Tab("About", scrollable(buildAbout()));
        profileTab.setClosable(false);
        aboutTab.setClosable(false);
        TabPane tabs = new TabPane(profileTab, aboutTab);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        Label settingsTitle = bold("Settings", 24);
        settingsTitle.getStyleClass().add("page-title");
        root.getChildren().addAll(settingsTitle, tabs);
        return root;
    }

    //--- Profile ---

    private Node buildProfile() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(12));

        AccountService.Account account = ViewManager.accountService.getAccount(username);
        String accountType = account == null ? (isStudent ? "student" : "instructor") : account.type;

        GridPane info = new GridPane();
        info.setHgap(16);
        info.setVgap(8);
        int row = 0;

        if (isStudent) {
            StudentRecord record = StudentRepository.getByUsername(username);
            List<AttemptRecord> attempts = AttemptHistoryRepository.getAttemptsForStudent(username);

            row = addRow(info, row, "Full Name", record == null ? username : record.fullName);
            row = addRow(info, row, "Student ID", record == null ? "N/A" : record.id);
            row = addRow(info, row, "Grade Level", record == null ? "N/A" : record.gradeLevel);
            row = addRow(info, row, "Section", record == null ? "N/A" : record.section);
            row = addRow(info, row, "Username", username);
            row = addRow(info, row, "Account Type", capitalize(accountType));
            row = addRow(info, row, "Assessments Taken", String.valueOf(attempts.size()));
            addRow(info, row, "Average Score", ProgressCalculator.averageScore(attempts) + "%");
        } else {
            row = addRow(info, row, "Username", username);
            row = addRow(info, row, "Account Type", capitalize(accountType));
            row = addRow(info, row, "Student Records", String.valueOf(StudentRepository.count()));
            row = addRow(info, row, "Assessments", String.valueOf(AssessmentRepository.getAllAssessments().size()));
            addRow(info, row, "Assessment Attempts", String.valueOf(AttemptHistoryRepository.getAllAttempts().size()));
        }

        VBox infoPanel = new VBox(8, bold("Account Information", 14), info);
        infoPanel.setPadding(new Insets(10));
        infoPanel.getStyleClass().add("card");

        box.getChildren().addAll(infoPanel, buildChangePassword());
        return box;
    }

    private int addRow(GridPane grid, int row, String label, String value) {
        Label name = new Label(label);
        name.getStyleClass().add("muted");
        name.setMinWidth(150);
        Label content = new Label(value);
        content.setFont(Font.font("System", FontWeight.BOLD, 12));
        grid.add(name, 0, row);
        grid.add(content, 1, row);
        return row + 1;
    }

    //Change Password: needs the current password, and the new one typed twice
    private Node buildChangePassword() {
        PasswordField currentField = new PasswordField();
        PasswordField newField = new PasswordField();
        PasswordField confirmField = new PasswordField();
        Label status = new Label(" ");
        status.setWrapText(true);
        Button changeButton = new Button("Change Password");

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(8);
        form.add(new Label("Current Password"), 0, 0);
        form.add(currentField, 1, 0);
        form.add(new Label("New Password"), 0, 1);
        form.add(newField, 1, 1);
        form.add(new Label("Confirm New Password"), 0, 2);
        form.add(confirmField, 1, 2);

        changeButton.setOnAction(e -> {
            String current = currentField.getText();
            String newPassword = newField.getText();

            if (current.isEmpty() || newPassword.isEmpty() || confirmField.getText().isEmpty()) {
                showStatus(status, "Fill in all three password fields.", false);
                return;
            }
            if (!newPassword.equals(confirmField.getText())) {
                showStatus(status, "The new passwords do not match.", false);
                return;
            }

            AccountService.ChangePasswordResult result =
                    ViewManager.accountService.changePassword(username, current, newPassword);
            switch (result) {
                case WRONG_CURRENT -> showStatus(status, "Current password is wrong.", false);
                case INVALID_NEW -> showStatus(status, "The new password can't be empty or contain commas.", false);
                case ACCOUNT_NOT_FOUND -> showStatus(status, "Account not found.", false);
                case ERROR -> showStatus(status, "Something went wrong. Try again.", false);
                case SUCCESS -> {
                    showStatus(status, "Password changed.", true);
                    currentField.clear();
                    newField.clear();
                    confirmField.clear();
                }
            }
        });

        VBox panel = new VBox(8, bold("Change Password", 14), form, changeButton, status);
        panel.setPadding(new Insets(10));
        panel.getStyleClass().add("card");
        return panel;
    }

    private void showStatus(Label label, String message, boolean success) {
        label.setTextFill(success ? Color.GREEN : Color.RED);
        label.setText(message);
    }

    //--- About ---

    private Node buildAbout() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(12));
        box.setMaxWidth(720);

        ImageView logo = new ImageView(new Image(getClass().getResourceAsStream("Prisma.png")));
        logo.setFitWidth(90);
        logo.setFitHeight(90);
        logo.setPreserveRatio(true);

        VBox titles = new VBox(2,
                bold("PRISMA", 22),
                new Label("A Progress Review and Insight System for Identifying Reading Competency Gaps"),
                new Label("Version 1.0"));
        HBox header = new HBox(14, logo, titles);

        box.getChildren().addAll(
                header,
                section("What PRISMA does",
                        "PRISMA is a Java-based desktop application for English reading comprehension "
                                + "assessment. Teachers manage student records and create assessments. Students take "
                                + "them, and PRISMA scores the answers, identifies reading competency gaps, tracks "
                                + "progress across assessments, and generates reports."),
                section("Reading competencies",
                        String.join(", ", ProgressCalculator.COMPETENCIES) + ".\n"
                                + "A competency below " + ProgressCalculator.GAP_THRESHOLD + "% correct is shown as a gap. "
                                + "A student whose average is below " + ProgressCalculator.PASSING_MARK
                                + "% is flagged as at risk. Gaps guide instructional planning only; they do not "
                                + "diagnose learning disabilities."),
                section("Data structures and algorithms",
                        "Arrays: questions, answer choices, competencies, selected answers.\n"
                                + "Resizable arrays (ArrayList): student records, assessments, working copies for sorting.\n"
                                + "Linked lists: each student's assessment history and notifications.\n"
                                + "Hash tables (HashMap): lookup of students by ID and username, competency tallies.\n"
                                + "Linear search: live search boxes. Binary search: Find by ID.\n"
                                + "Recursive merge sort: ordering of records, results and reports."),
                section("Developers",
                        "Obrique, Jeniel N.\nSampalocia, Joshua E.\nSicangco, Jeilo Dane T."),
                section("Course information",
                        "CIT10333P - Data Structures and Algorithms\n"
                                + "Submitted to Mr. Maxil S. Urocay, MSCS candidate\n"
                                + "College of Information Technology\n"
                                + "University of Negros Occidental - Recoletos, Inc."),
                section("Sustainable Development Goal",
                        "Aligned with SDG 4: Quality Education, by helping teachers identify students' "
                                + "reading competency gaps and monitor learning progress through assessment data."));
        return box;
    }

    private VBox section(String title, String body) {
        Label text = new Label(body);
        text.setWrapText(true);
        text.setMaxWidth(680);
        VBox section = new VBox(4, bold(title, 14), text);
        section.setPadding(new Insets(8));
        section.getStyleClass().add("card");
        return section;
    }

    //--- helpers ---

    private ScrollPane scrollable(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private Label bold(String text, int size) {
        Label label = new Label(text);
        label.setFont(Font.font("System", FontWeight.BOLD, size));
        return label;
    }

    private String capitalize(String s) {
        return s == null || s.isEmpty() ? s : s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
