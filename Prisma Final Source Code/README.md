# PRISMA

**Progress Review and Insight System for Identifying Reading Competency Gaps**

PRISMA is a Java desktop application (JavaFX) that helps teachers manage English reading comprehension assessments, score them automatically, and find the specific reading skills each student needs to improve. It was built for selected high school reading teachers and students of the University of Negros Occidental-Recoletos (UNO-R) Integrated School.

Developed for **CIT10333P: Data Structures and Algorithms**, College of Information Technology, UNO-R.

---

## Why PRISMA?

A total score does not show which reading skills a student struggles with, and checking answers by hand takes time. PRISMA scores each assessment, breaks the result down by competency, tracks progress across attempts, and generates reports, so teachers can see the gaps quickly.

The project supports **UN Sustainable Development Goal 4: Quality Education**.

---

## Features

**Teachers**
- Log in with a role-based account
- Add, view, search, and sort student records
- Create assessments with a reading passage, time limit, and multiple-choice questions, each tagged with a competency
- View a dashboard: total students, assessments, average score, and at-risk students
- Analyze results in four tabs: Overview, Misconceptions, Item Analysis, and Student List
- Generate student and assessment reports and save them as `.txt` files
- Receive notifications and adjust account settings

**Students**
- Register using a Student ID that a teacher has already added
- Take timed assessments with a countdown, progress bar, and Previous/Next navigation
- See the score and a competency breakdown right after submitting
- View past results and a progress chart across attempts

### The five reading competencies

Main Idea, Inference, Vocabulary, Context Clues, and Author's Purpose.

A competency below **70%** is marked as a **gap**. A student averaging below **60%** is flagged **at risk**.

---

## Data Structures and Algorithms

| Concept | Where it is used |
|---|---|
| **Arrays** | Answer choices, questions per assessment, the five competencies, selected answers during grading |
| **Resizable arrays (`ArrayList`)** | Student records, assessments, and assessment results |
| **Linked lists** | Each student's attempt history, kept oldest to newest |
| **Hash tables (`HashMap`)** | Student lookup by ID, username to student and history, competency tallies |
| **Linear search** | Search boxes that filter as the user types |
| **Binary search** | Find a student by exact Student ID on a sorted copy of the list |
| **Recursive merge sort** | Sorting students, results, summaries, and competencies (stable, O(n log n)) |

| Operation | Time | Auxiliary space |
|---|---|---|
| Array index access | O(1) | O(1) |
| Linear search | O(n) | O(1) |
| Binary search | O(log n) | O(1) |
| Merge sort | O(n log n) | O(n) |
| Linked-list traversal | O(n) | O(1) |
| HashMap lookup | O(1) expected, O(n) worst case | O(1) per lookup |
| ArrayList append | O(1) amortized | O(1) amortized |

The implementations are in `SortUtils.java` (merge sort), `SearchUtils.java` (linear and binary search), `AttemptHistoryRepository.java` (linked lists), `StudentRepository.java` (hash tables), and `AssessmentGrader.java` (arrays and tallies).

---

## Project Structure

```
Prisma Final Source Code/
├── pom.xml
├── README.md
├── RegisteredAccount.txt      (sample accounts)
├── Students.txt               (sample students)
├── Assessments.txt            (sample assessments)
├── AttemptHistory.txt         (sample attempts)
├── Notifications.txt          (sample notifications)
└── src/main/
    ├── java/AccPrisma/        (all Java source files)
    └── resources/AccPrisma/   (FXML screens, CSS styles, Prisma.png logo)
```

### Architecture

| Layer | Main classes |
|---|---|
| User interface (JavaFX) | `MainApp`, `Launcher`, `ViewManager`, `LandingController`, `LoginController`, `RegisterController`, `TeacherDashboardController`, `StudentDashboardController`, `CreateAssessmentController`, `TakeAssessmentController`, `StudentsView`, `AssessmentResultsView`, `ReportsView`, `SettingsView` |
| Application logic | `AccountService`, `AssessmentGrader`, `ProgressCalculator`, `ReportGenerator` |
| Data model | `StudentRecord`, `Assessment`, `Question`, `AttemptRecord`, `StudentSummary`, `NotificationRecord` |
| Storage | `DataStore`, `StudentRepository`, `AssessmentRepository`, `AttemptHistoryRepository`, `NotificationRepository` |
| Algorithms and utilities | `SearchUtils`, `SortUtils`, `TableUtil`, `SidebarUtil`, `Icons` |

---

## Requirements

- **JDK 25** (the project is compiled for Java 25)
- **Maven**, which downloads JavaFX 25 (`javafx-controls` and `javafx-fxml`) automatically
- An IDE such as IntelliJ IDEA is recommended

## How to Run

1. Clone or download this repository.
2. Open the project folder (the one containing `pom.xml`) in IntelliJ IDEA as a Maven project. Wait for Maven to finish downloading the dependencies.
3. Set the project SDK to JDK 25.
4. Open `src/main/java/AccPrisma/Launcher.java` and run its `main` method.
5. Make sure the working directory is the project folder, so the app can find the `.txt` data files.

Run `Launcher` instead of `MainApp`. `Launcher` starts the app without the "JavaFX runtime components are missing" error that can appear when running a JavaFX class directly.

To compile from the command line, run `mvn compile` in the project folder.

---

## Demo Accounts

The included data files contain sample accounts you can use to try the system. On the landing screen, choose the matching role first.

| Role | Username | Password |
|---|---|---|
| Teacher (Faculty) | `maxil` | `12345` |
| Student | `esmi` | `12345` |

Other sample accounts are in `RegisteredAccount.txt` (format: `username,password,role`). New students must register with a Student ID that a teacher has already added in the Students screen.

---

## Data Storage

PRISMA stores data in plain-text files in the project folder, with fields separated by delimiters. `DataStore` handles special characters.

| File | Contents |
|---|---|
| `RegisteredAccount.txt` | User accounts |
| `Students.txt` | Student records |
| `Assessments.txt` | Assessments and their questions |
| `AttemptHistory.txt` | Students' assessment attempts |
| `Notifications.txt` | Notifications |

---

## Testing

The test cases and results (TC-01 to TC-05, 126 checks, all passed) are documented in the project manuscript, Tables 4 and 4A.

| Test case | Area | Checks |
|---|---|---|
| TC-01 | Saving and retrieving records | 31 |
| TC-02 | Scoring and competency gaps | 36 |
| TC-03 | Searching and sorting | 25 |
| TC-04 | Progress calculations | 15 |
| TC-05 | Reports | 19 |

---

## Scope and Limitations

- Desktop only: no online access, mobile version, cloud storage, real-time collaboration, or LMS integration
- English reading comprehension only, using the five predefined competencies
- Assessment content is limited to the questions and scoring rules that authorized users configure
- Passwords are stored as plain text in a local file. This is acceptable for a classroom prototype but not for real deployment
- Identified gaps guide instructional planning only. They are **not** used to diagnose learning disabilities or replace professional assessments
- Intended for selected participants at UNO-R Integrated School

---

## Acknowledgments

Submitted to Mr. Maxil S. Urocay and the Faculty of the College of Information Technology, University of Negros Occidental-Recoletos, Inc.
