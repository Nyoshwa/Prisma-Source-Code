package AccPrisma;

import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.Map;

//one student's completed attempt at one assessment
public class AttemptRecord {
    public final String studentUsername;
    public final String assessmentTitle;
    public final String dateTime;
    public final int correctCount;
    public final int totalCount;
    public final int scorePercent;
    public final Map<String, int[]> competencyBreakdown; // competency -> {correct, total}
    public final String itemResults; // per-question results, '1' correct / '0' wrong ("" for attempts saved before this existed)

    //used when a student finishes an assessment: stamps the current time
    public AttemptRecord(String studentUsername, String assessmentTitle,
                         int correctCount, int totalCount, Map<String, int[]> competencyBreakdown,
                         String itemResults) {
        this(studentUsername, assessmentTitle,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a")),
                correctCount, totalCount, competencyBreakdown, itemResults);
    }

    //used when loading a saved attempt from file: keeps the original time
    public AttemptRecord(String studentUsername, String assessmentTitle, String dateTime,
                         int correctCount, int totalCount, Map<String, int[]> competencyBreakdown,
                         String itemResults) {
        this.studentUsername = studentUsername;
        this.assessmentTitle = assessmentTitle;
        this.dateTime = dateTime;
        this.correctCount = correctCount;
        this.totalCount = totalCount;
        this.scorePercent = totalCount == 0 ? 0 : (correctCount * 100) / totalCount;
        this.competencyBreakdown = competencyBreakdown;
        this.itemResults = itemResults == null ? "" : itemResults;
    }
}
