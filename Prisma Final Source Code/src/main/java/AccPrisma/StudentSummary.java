package AccPrisma;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//One row per student, summarizing that student's attempts: average and latest
//score, weakest competency, competency gaps, and whether they are at risk.
//Used by the Student List tab and by the assessment report.
public class StudentSummary {
    public final String username;
    public final String studentId;
    public final String fullName;
    public final int attemptCount;
    public final int averageScore;
    public final int latestScore;
    public final String weakestCompetency;
    public final List<String> gaps;
    public final boolean atRisk;

    private StudentSummary(String username, StudentRecord record, List<AttemptRecord> attempts) {
        Map<String, Integer> percentByCompetency = ProgressCalculator.competencyPercentCorrect(attempts);

        this.username = username;
        this.studentId = record == null ? username : record.id;
        this.fullName = record == null ? username : record.fullName;
        this.attemptCount = attempts.size();
        this.averageScore = ProgressCalculator.averageScore(attempts);
        this.latestScore = attempts.get(attempts.size() - 1).scorePercent;
        this.weakestCompetency = ProgressCalculator.focusArea(percentByCompetency);
        this.gaps = ProgressCalculator.gapCompetencies(percentByCompetency);
        this.atRisk = averageScore < ProgressCalculator.PASSING_MARK;
    }

    //Groups the attempts by student with a hash table (username -> that student's
    //attempts, in the order they happened) and builds one summary per student.
    public static List<StudentSummary> build(List<AttemptRecord> attempts) {
        Map<String, List<AttemptRecord>> byStudent = new LinkedHashMap<>();
        for (AttemptRecord attempt : attempts) {
            byStudent.computeIfAbsent(attempt.studentUsername, k -> new ArrayList<>()).add(attempt);
        }

        List<StudentSummary> summaries = new ArrayList<>();
        for (Map.Entry<String, List<AttemptRecord>> entry : byStudent.entrySet()) {
            summaries.add(new StudentSummary(entry.getKey(),
                    StudentRepository.getByUsername(entry.getKey()), entry.getValue()));
        }
        return summaries;
    }
}
