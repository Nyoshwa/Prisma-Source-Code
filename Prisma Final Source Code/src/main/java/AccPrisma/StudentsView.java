package AccPrisma;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;

//Teacher > Students. Teachers add, edit and delete student records here (ID, name,
//grade level, section). Students then create their login account using their Student ID.
//Edit changes the name, grade and section (the ID stays). Delete asks for confirmation and
//also removes the student's account, assessment history and notifications.
//
//Searching: the box filters the table with a LINEAR search as you type.
//           "Find by ID" does an exact lookup with BINARY search on the IDs.
//Sorting:   the table is ordered with MERGE SORT, by Student ID or by Name.
//Unlike the old version, typing only refreshes the table rows, so the search
//box keeps its focus while you type.
public class StudentsView {

    private final TextField searchField = new TextField();
    private final ComboBox<String> sortCombo = new ComboBox<>();
    private final TableView<StudentRecord> table = new TableView<>();
    private final Label countLabel = new Label();

    public Node build() {
        VBox root = new VBox(8);
        root.setPadding(new Insets(10));

        Label header = new Label("Students");
        header.setFont(Font.font("System", FontWeight.BOLD, 24));
        header.getStyleClass().add("page-title");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        //--- add a student record ---
        TextField idField = new TextField();
        idField.setPromptText("Student ID (e.g. 2026-0001)");
        TextField nameField = new TextField();
        nameField.setPromptText("Full name");
        ComboBox<String> gradeCombo = new ComboBox<>(
                FXCollections.observableArrayList("Grade 7", "Grade 8", "Grade 9", "Grade 10"));
        gradeCombo.getSelectionModel().selectFirst();
        TextField sectionField = new TextField();
        sectionField.setPromptText("Section");
        Button addButton = new Button("Add Student");
        Label formStatus = new Label(" ");
        HBox.setHgrow(nameField, Priority.ALWAYS);
        HBox addRow = new HBox(5, idField, nameField, gradeCombo, sectionField, addButton);

        addButton.setOnAction(e -> {
            String id = idField.getText().trim();
            String name = nameField.getText().trim();
            String section = sectionField.getText().trim();
            if (id.isEmpty() || name.isEmpty()) {
                formStatus.setText("Student ID and full name are required.");
                return;
            }
            StudentRecord record = new StudentRecord(id, name, gradeCombo.getValue(),
                    section.isEmpty() ? "N/A" : section, "");
            if (!StudentRepository.addStudent(record)) { // the hash table already has this ID
                formStatus.setText("A student with ID " + id + " already exists.");
                return;
            }
            formStatus.setText("Added " + name + ". They can now create an account using this Student ID.");
            idField.clear();
            nameField.clear();
            sectionField.clear();
            refresh();
        });

        //--- live search (linear) and sort (merge sort) ---
        searchField.setPromptText("Search by ID, name, or username (linear search)");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        sortCombo.setItems(FXCollections.observableArrayList("Sort by Student ID", "Sort by Name"));
        sortCombo.getSelectionModel().selectFirst();
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refresh());
        sortCombo.valueProperty().addListener((obs, oldVal, newVal) -> refresh());
        HBox searchRow = new HBox(5, searchField, sortCombo);

        //--- exact lookup by Student ID (binary search) ---
        TextField lookupField = new TextField();
        lookupField.setPromptText("Exact Student ID");
        Button lookupButton = new Button("Find by ID (Binary Search)");
        Label lookupResult = new Label(" ");
        lookupButton.setOnAction(e -> lookupResult.setText(lookupById(lookupField.getText().trim())));
        HBox lookupRow = new HBox(5, lookupField, lookupButton, lookupResult);

        //--- table ---
        table.getColumns().add(TableUtil.<StudentRecord>column("Student ID", s -> s.id, 110));
        table.getColumns().add(TableUtil.<StudentRecord>column("Full Name", s -> s.fullName, 200));
        table.getColumns().add(TableUtil.<StudentRecord>column("Grade", s -> s.gradeLevel, 80));
        table.getColumns().add(TableUtil.<StudentRecord>column("Section", s -> s.section, 80));
        table.getColumns().add(TableUtil.<StudentRecord>column("Account",
                s -> s.hasAccount() ? s.username : "Not registered", 130));
        table.getColumns().add(TableUtil.<StudentRecord>column("Attempts",
                s -> String.valueOf(AttemptHistoryRepository.getAttemptsForStudent(s.username).size()), 80));
        table.setPlaceholder(new Label("No students yet. Add a student record above."));
        VBox.setVgrow(table, Priority.ALWAYS);

        //--- edit / delete the selected row (FR-02) ---
        Button editButton = new Button("Edit Selected");
        Button deleteButton = new Button("Delete Selected");
        editButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        editButton.setOnAction(e -> editSelected(formStatus));
        deleteButton.setOnAction(e -> deleteSelected(formStatus));
        HBox actionRow = new HBox(5, editButton, deleteButton);

        root.getChildren().addAll(header, addRow, formStatus, searchRow, lookupRow, countLabel, actionRow, table);
        refresh();
        return root;
    }

    //Update: a small dialog for the name, grade and section of the selected student.
    //The Student ID is not editable - it is the key the student registers with.
    private void editSelected(Label status) {
        StudentRecord student = table.getSelectionModel().getSelectedItem();
        if (student == null) {
            return;
        }

        TextField nameField = new TextField(student.fullName);
        ComboBox<String> gradeCombo = new ComboBox<>(
                FXCollections.observableArrayList("Grade 7", "Grade 8", "Grade 9", "Grade 10"));
        if (!gradeCombo.getItems().contains(student.gradeLevel)) {
            gradeCombo.getItems().add(0, student.gradeLevel); // keep an unusual saved value selectable
        }
        gradeCombo.setValue(student.gradeLevel);
        TextField sectionField = new TextField("N/A".equals(student.section) ? "" : student.section);

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        grid.add(new Label("Full name"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Grade level"), 0, 1);
        grid.add(gradeCombo, 1, 1);
        grid.add(new Label("Section"), 0, 2);
        grid.add(sectionField, 1, 2);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Student");
        dialog.setHeaderText("Student ID " + student.id + " (the ID can't be changed)");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        String name = nameField.getText().trim();
        String section = sectionField.getText().trim();
        if (name.isEmpty()) {
            status.setText("Full name is required, so nothing was changed.");
            return;
        }
        StudentRepository.updateStudent(student.id, name, gradeCombo.getValue(),
                section.isEmpty() ? "N/A" : section);
        status.setText("Updated " + name + ".");
        refresh();
    }

    //Delete: asks first, because this also removes the student's account, attempts and notifications
    private void deleteSelected(Label status) {
        StudentRecord student = table.getSelectionModel().getSelectedItem();
        if (student == null) {
            return;
        }

        int attempts = AttemptHistoryRepository.getAttemptsForStudent(student.username).size();
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Student");
        confirm.setHeaderText("Delete " + student.fullName + " (" + student.id + ")?");
        confirm.setContentText(student.hasAccount()
                ? "This also deletes the account \"" + student.username + "\", " + attempts
                + " assessment attempt(s) and their notifications. This can't be undone."
                : "This can't be undone.");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        StudentRepository.deleteStudent(student.id);
        status.setText("Deleted " + student.fullName + ".");
        refresh();
    }

    //reloads the rows: sort first (merge sort), then filter (linear search)
    private void refresh() {
        List<StudentRecord> students = StudentRepository.getAllStudents();
        if ("Sort by Name".equals(sortCombo.getValue())) {
            SortUtils.sortStudentsByName(students);
        } else {
            SortUtils.sortStudentsById(students);
        }

        String query = searchField.getText().trim();
        List<StudentRecord> shown = query.isEmpty() ? students
                : SearchUtils.linearSearch(students, s -> s.id + " " + s.fullName + " " + s.username, query);

        table.getItems().setAll(shown);
        countLabel.setText(shown.size() + " of " + students.size() + " student(s)");
    }

    //Binary search needs the list sorted by the same key it searches, so sort by ID first.
    private String lookupById(String id) {
        if (id.isEmpty()) {
            return "Enter a Student ID.";
        }
        List<StudentRecord> sortedById = StudentRepository.getAllStudents();
        SortUtils.sortStudentsById(sortedById);

        int index = SearchUtils.binarySearch(sortedById, s -> s.id, id);
        if (index == -1) {
            return "Not found.";
        }
        StudentRecord s = sortedById.get(index);
        List<AttemptRecord> attempts = AttemptHistoryRepository.getAttemptsForStudent(s.username);
        return "Found: " + s.fullName + " (" + s.gradeLevel + ", " + s.section + ") - "
                + attempts.size() + " attempt(s), average " + ProgressCalculator.averageScore(attempts) + "%";
    }
}