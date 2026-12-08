# PRISMA

**Progress Review and Insight System for Identifying Reading Competency Gaps**

PRISMA is a Java desktop application (JavaFX) that helps teachers manage English reading comprehension assessments, score them automatically, and find the specific reading skills each student needs to improve. It was built for selected high school reading teachers and students of the University of Negros Occidental-Recoletos (UNO-R) Integrated School.

This project was developed for **CIT10333P: Data Structures and Algorithms** at the UNO-R College of Information Technology.

---

## Why PRISMA?

A total score does not show which reading skills a student is struggling with, and checking responses by hand takes time. PRISMA scores each assessment, breaks the result down by competency, tracks progress across attempts, and generates reports, so teachers can see the gaps quickly.

The project supports **UN Sustainable Development Goal 4: Quality Education**.

---

## Features

### For teachers
- Log in with a role-based account
- Add, view, and search student records
- Create reading assessments with a passage, time limit, and multiple-choice questions, each tagged with a competency
- View a dashboard with total students, assessments, average score, and at-risk students
- Analyze results in four tabs: Overview, Misconceptions, Item Analysis, and Student List
- Generate student and assessment reports and save them as `.txt` files

### For students
- Register using a Student ID that a teacher has already added
- Take timed assessments with a countdown, progress bar, and Previous/Next navigation
- See the score and a competency breakdown right after submitting
- View past results and a progress chart across attempts

---

## The Five Reading Competencies

1. Main Idea
2. Inference
3. Vocabulary
4. Context Clues
5. Author's Purpose

A competency below **70%** is marked as a **gap**. A student averaging below **60%** is flagged **at risk**.

---

## Data Structures and Algorithms Used

| Concept | Where it is used |
|---|---|
| **Arrays** | Answer choices, questions per assessment, the five competencies, selected answers during grading |
| **Resizable arrays (`ArrayList`)** | Student records, assessments, and assessment results |
| **Linked lists** | Each student's attempt history, kept oldest to newest |
| **Hash tables (`HashMap`)** | Student lookup by ID, username to student and history, competency tallies |
| **Linear search** | Search boxes that filter as the user types |
| **Binary search** | Find a student by exact Student ID on a sorted copy of the list |
| **Recursive merge sort** | Sorting students, results, summaries, and competencies (stable, O(n log n)) |

### Complexity summary

| Operation | Time | Auxiliary space |
|---|---|---|
| Array index access | O(1) | O(1) |
| Linear search | O(n) | O(1) |
| Binary search | O(log n) | O(1) |
| Merge sort | O(n log n) | O(n) |
| Linked-list traversal | O(n) | O(1) |
| HashMap lookup | O(1) expected, O(n) worst case | O(1) per lookup |
| ArrayList append | O(1) amortized | O(1) amortized |

---

## System Architecture

PRISMA uses a layered design:

1. **Graphical User Interface (JavaFX):** landing, login, student management, assessment creation, assessment taking, reports, progress monitoring
2. **Application logic:** user management, scoring, competency analysis, gap identification, report generation
3. **Data model:** Student, Assessment, Question, Response, Competency, Assessment Result, Progress History, User Account
4. **Data structures and algorithms:** the structures and searching/sorting routines listed above
5. **Supporting components:** Java runtime, local data storage, input validation

### Main classes

`AccountService`, `StudentRecord`, `StudentRepository`, `Assessment`, `Question`, `AssessmentRepository`, `AssessmentGrader`, `AttemptRecord`, `AttemptHistoryRepository`, `ProgressCalculator`, `ReportGenerator`, `SearchUtils`, `SortUtils`, `DataStore`, and the JavaFX controllers and `ViewManager`.

---

## Data Storage

PRISMA stores data locally in plain-text files, with fields separated by delimiters. The `DataStore` utility handles special characters.

| File | Contents |
|---|---|
| `RegisteredAccount.txt` | User accounts |
| `Students.txt` | Student records |
| `Assessments.txt` | Assessments and their questions |
| `AttemptHistory.txt` | Students' assessment attempts |

---

## Requirements

- Java Development Kit (JDK) with JavaFX support
- A desktop operating system that can run Java

## Getting Started

> Update these steps to match your project setup (IDE, build tool, and JavaFX version).

1. Clone or download this repository.
2. Open the project in your Java IDE.
3. Make sure JavaFX is configured for the project.
4. Run the main application class.
5. On the landing screen, choose **Continue as Faculty**, **Continue as Student**, or **Create Account**.

**Suggested first-time flow:** register a teacher account, log in, add a student record, create an assessment, then register a student account using that Student ID and take the assessment.

---

## Testing

Test results are recorded in the Requirements Traceability Matrix in the research paper.

| Test case | Area | Checks | Passed |
|---|---|---|---|
| TC-01 | Saving and retrieving records | 31 | 31 |
| TC-02 | Scoring and competency gaps | 36 | 36 |
| TC-03 | Searching and sorting | 25 | 25 |
| TC-04 | Progress calculations | 15 | 15 |
| TC-05 | Reports | 19 | 19 |
| **Total** | | **126** | **126** |

---

## Scope and Limitations

- Desktop only: no online access, mobile version, cloud storage, real-time collaboration, or LMS integration
- English reading comprehension only, using the five predefined competencies
- Assessment content is limited to the questions and scoring rules that authorized users configure
- Identified gaps guide instructional planning only. They are **not** used to diagnose learning disabilities or replace professional assessments
- Intended for selected participants at UNO-R Integrated School

---

## Acknowledgments

Submitted to Mr. Maxil S. Urocay and the Faculty of the College of Information Technology, University of Negros Occidental-Recoletos, Inc.
