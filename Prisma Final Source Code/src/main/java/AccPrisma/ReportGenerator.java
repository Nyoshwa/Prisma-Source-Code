package AccPrisma;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

//Builds the text of the assessment reports (scores, competency gaps and learning
//progress) so they can be shown on screen and saved to a .txt file. It has no
//GUI code, so it can be tested on its own.
public class ReportGenerator {

    private static final String DOUBLE_LINE = "=".repeat(70);
    private static final String LINE = "-".repeat(70);

    //what a teacher can do about a weak competency (shown in the reports and in
    //"View Recommendation Interventions")
    public static String recommendationFor(String competency) {
        switch (competency) {
            case "Main Idea":
                return "Practice finding the topic sentence and summarizing each paragraph in one sentence.";
            case "Inference":
                return "Use guided questions that ask students to support a conclusion with clues from the text.";
            case "Vocabulary in Context":
                return "Teach students to use the words and sentences around an unfamiliar term to work out its meaning.";
            case "Author's Purpose":
                return "Compare texts written to inform, persuade, and entertain, and have students explain which is which.";
            default:
                return "Review the missed questions one by one and discuss why the correct answer is correct.";
        }
    }

    //Report for ONE student: every attempt with its score, the average, the change
    //from the first to the latest attempt, performance per competency, and gaps.
    //The attempts must be in the order they happened (oldest first).
    public static String studentReport(StudentRecord student, List<AttemptRecord> attempts) {
        StringBuilder sb = new StringBuilder();
        header(sb, "STUDENT READING REPORT");
        sb.append("Student ID : ").append(student.id).append("\n");
        sb.append("Name       : ").append(student.fullName).append("\n");
        sb.append("Grade      : ").append(student.gradeLevel).append(", Section ").append(student.section).append("\n");
        sb.append("Account    : ").append(student.hasAccount() ? student.username : "not registered yet").append("\n");

        if (attempts.isEmpty()) {
            sb.append("\nThis student has not taken any assessment yet.\n");
            return sb.toString();
        }

        sb.append("\nSCORES\n").append(LINE).append("\n");
        int number = 1;
        for (AttemptRecord a : attempts) {
            sb.append(String.format("%2d. %-26s %-20s %2d/%-2d (%d%%)%n", number++,
                    fit(a.assessmentTitle, 26), a.dateTime, a.correctCount, a.totalCount, a.scorePercent));
        }
        int improvement = ProgressCalculator.improvement(attempts);
        sb.append(LINE).append("\n");
        sb.append("Assessments taken : ").append(attempts.size()).append("\n");
        sb.append("Average score     : ").append(ProgressCalculator.averageScore(attempts)).append("%\n");
        sb.append("Progress          : ").append(improvement > 0 ? "+" : "").append(improvement)
                .append("% from first to latest attempt\n");

        Map<String, Integer> percentByCompetency = ProgressCalculator.competencyPercentCorrect(attempts);
        competencySection(sb, percentByCompetency);
        return sb.toString();
    }

    //Report for ONE assessment (or all of them if title is "All Assessments"): class
    //totals, competency performance and gaps, and one line per student.
    public static String assessmentReport(String title, List<AttemptRecord> attempts) {
        StringBuilder sb = new StringBuilder();
        header(sb, "ASSESSMENT REPORT");
        sb.append("Assessment : ").append(title).append("\n");

        if (attempts.isEmpty()) {
            sb.append("\nNo student has taken this assessment yet.\n");
            return sb.toString();
        }

        int highest = 0;
        int lowest = 100;
        for (AttemptRecord a : attempts) {
            highest = Math.max(highest, a.scorePercent);
            lowest = Math.min(lowest, a.scorePercent);
        }
        List<StudentSummary> summaries = StudentSummary.build(attempts);

        sb.append("Attempts   : ").append(attempts.size()).append("\n");
        sb.append("Students   : ").append(summaries.size()).append("\n");
        sb.append("Average    : ").append(ProgressCalculator.averageScore(attempts)).append("%\n");
        sb.append("Highest    : ").append(highest).append("%\n");
        sb.append("Lowest     : ").append(lowest).append("%\n");
        sb.append("At risk    : ").append(ProgressCalculator.countAtRiskStudents(attempts, ProgressCalculator.PASSING_MARK))
                .append(" student(s) with an average below ").append(ProgressCalculator.PASSING_MARK).append("%\n");

        competencySection(sb, ProgressCalculator.competencyPercentCorrect(attempts));

        //best average first, using the same merge sort as the rest of the app
        SortUtils.mergeSort(summaries, (a, b) -> Integer.compare(b.averageScore, a.averageScore));
        sb.append("\nSTUDENTS (highest average first)\n").append(LINE).append("\n");
        sb.append(String.format("%-14s %-22s %4s %5s %6s  %s%n", "ID", "Name", "Tries", "Avg", "Latest", "Weakest competency"));
        for (StudentSummary s : summaries) {
            sb.append(String.format("%-14s %-22s %4d %4d%% %5d%%  %s%s%n", fit(s.studentId, 14), fit(s.fullName, 22),
                    s.attemptCount, s.averageScore, s.latestScore, s.weakestCompetency, s.atRisk ? "  [AT RISK]" : ""));
        }
        return sb.toString();
    }

    //"COMPETENCY PERFORMANCE" with a bar per competency, then the gaps with advice
    private static void competencySection(StringBuilder sb, Map<String, Integer> percentByCompetency) {
        sb.append("\nCOMPETENCY PERFORMANCE (percent correct)\n").append(LINE).append("\n");
        if (percentByCompetency.isEmpty()) {
            sb.append("No answers recorded yet.\n");
            return;
        }
        for (Map.Entry<String, Integer> entry : percentByCompetency.entrySet()) {
            int percent = entry.getValue();
            sb.append(String.format("%-24s %3d%%  %s%n", entry.getKey(), percent, "#".repeat(percent / 5)));
        }

        List<String> gaps = ProgressCalculator.gapCompetencies(percentByCompetency);
        sb.append("\nCOMPETENCY GAPS (below ").append(ProgressCalculator.GAP_THRESHOLD).append("%)\n").append(LINE).append("\n");
        if (gaps.isEmpty()) {
            sb.append("No competency gaps found.\n");
        } else {
            for (String gap : gaps) {
                sb.append("* ").append(gap).append(" (").append(percentByCompetency.get(gap)).append("% correct)\n");
                sb.append("  Suggested action: ").append(recommendationFor(gap)).append("\n");
            }
        }
    }

    private static void header(StringBuilder sb, String title) {
        sb.append(DOUBLE_LINE).append("\n");
        sb.append("PRISMA - ").append(title).append("\n");
        sb.append("Generated: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a"))).append("\n");
        sb.append(DOUBLE_LINE).append("\n");
    }

    //shortens text so the columns stay lined up
    private static String fit(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width - 1) + "~";
    }
}
