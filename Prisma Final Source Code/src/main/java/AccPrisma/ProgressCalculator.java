package AccPrisma;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//Pure calculation logic for the dashboards, reports and analysis screens. It has
//no GUI code, so the JavaFX screens only display what it returns.
public class ProgressCalculator {

    //the reading competencies, named exactly as in the proposal's wireframes
    //(Figures 3-7), in display order
    public static final String[] COMPETENCIES =
            {"Main Idea", "Inference", "Vocabulary in Context", "Author's Purpose", "Others"};

    //a student whose average score is below this mark is "at risk"
    public static final int PASSING_MARK = 60;

    //a competency where the percent correct is below this mark is a "competency gap"
    public static final int GAP_THRESHOLD = 70;

    //Maps any competency name to one of the official names above. This keeps data
    //saved with the older names ("Vocabulary", "Context Clues") working: both now
    //count as "Vocabulary in Context", and anything unknown becomes "Others".
    public static String normalizeCompetency(String name) {
        if (name == null) {
            return "Others";
        }
        String trimmed = name.trim();
        for (String competency : COMPETENCIES) {
            if (competency.equalsIgnoreCase(trimmed)) {
                return competency;
            }
        }
        if (trimmed.equalsIgnoreCase("Vocabulary") || trimmed.equalsIgnoreCase("Context Clues")) {
            return "Vocabulary in Context";
        }
        return "Others";
    }

    //average of the score percentages (0 when there are no attempts)
    public static int averageScore(List<AttemptRecord> attempts) {
        if (attempts.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (AttemptRecord a : attempts) {
            total += a.scorePercent;
        }
        return total / attempts.size();
    }

    //change in score from the first attempt to the latest one. The list must
    //be in the order the attempts happened (oldest first).
    public static int improvement(List<AttemptRecord> chronologicalAttempts) {
        if (chronologicalAttempts.size() < 2) {
            return 0;
        }
        int first = chronologicalAttempts.get(0).scorePercent;
        int last = chronologicalAttempts.get(chronologicalAttempts.size() - 1).scorePercent;
        return last - first;
    }

    //Hash table that adds up {correct, total} for each competency across all attempts
    private static Map<String, int[]> tallyByCompetency(List<AttemptRecord> attempts) {
        Map<String, int[]> totals = new HashMap<>();
        for (AttemptRecord attempt : attempts) {
            for (Map.Entry<String, int[]> entry : attempt.competencyBreakdown.entrySet()) {
                int[] tally = totals.computeIfAbsent(normalizeCompetency(entry.getKey()), k -> new int[2]);
                tally[0] += entry.getValue()[0];
                tally[1] += entry.getValue()[1];
            }
        }
        return totals;
    }

    //percent correct for each competency, combining every attempt in the list,
    //returned in the fixed display order. Competencies with no questions
    //answered yet are left out.
    public static Map<String, Integer> competencyPercentCorrect(List<AttemptRecord> attempts) {
        Map<String, int[]> totals = tallyByCompetency(attempts);

        Map<String, Integer> result = new LinkedHashMap<>();
        for (String competency : COMPETENCIES) {
            int[] tally = totals.get(competency);
            if (tally != null && tally[1] > 0) {
                result.put(competency, (tally[0] * 100) / tally[1]);
            }
        }
        return result;
    }

    //number of wrong answers per competency (only competencies with at least one wrong answer)
    public static Map<String, Integer> wrongAnswersByCompetency(List<AttemptRecord> attempts) {
        Map<String, int[]> totals = tallyByCompetency(attempts);

        Map<String, Integer> result = new LinkedHashMap<>();
        for (String competency : COMPETENCIES) {
            int[] tally = totals.get(competency);
            if (tally != null && tally[1] - tally[0] > 0) {
                result.put(competency, tally[1] - tally[0]);
            }
        }
        return result;
    }

    //Misconceptions: each competency's share (in percent) of ALL wrong answers, so
    //the shares add up to about 100% like the bars in Figure 6. Empty if nothing was wrong.
    public static Map<String, Integer> misconceptionShare(List<AttemptRecord> attempts) {
        Map<String, Integer> wrong = wrongAnswersByCompetency(attempts);
        int totalWrong = 0;
        for (int count : wrong.values()) {
            totalWrong += count;
        }

        Map<String, Integer> share = new LinkedHashMap<>();
        if (totalWrong == 0) {
            return share;
        }
        for (Map.Entry<String, Integer> entry : wrong.entrySet()) {
            share.put(entry.getKey(), (entry.getValue() * 100) / totalWrong);
        }
        return share;
    }

    //Competency gaps: every competency whose percent correct is below GAP_THRESHOLD
    public static List<String> gapCompetencies(Map<String, Integer> percentByCompetency) {
        List<String> gaps = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : percentByCompetency.entrySet()) {
            if (entry.getValue() < GAP_THRESHOLD) {
                gaps.add(entry.getKey());
            }
        }
        return gaps;
    }

    //the competency with the lowest percent correct, or "N/A" if there is no data
    public static String focusArea(Map<String, Integer> percentByCompetency) {
        String weakest = "N/A";
        int lowest = Integer.MAX_VALUE;
        for (Map.Entry<String, Integer> entry : percentByCompetency.entrySet()) {
            if (entry.getValue() < lowest) {
                lowest = entry.getValue();
                weakest = entry.getKey();
            }
        }
        return weakest;
    }

    //how many different students have an average score below the passing mark
    public static int countAtRiskStudents(List<AttemptRecord> allAttempts, int passingMark) {
        Map<String, int[]> perStudent = new HashMap<>(); // username -> {sum, count}
        for (AttemptRecord a : allAttempts) {
            int[] tally = perStudent.computeIfAbsent(a.studentUsername, k -> new int[2]);
            tally[0] += a.scorePercent;
            tally[1]++;
        }
        int atRisk = 0;
        for (int[] tally : perStudent.values()) {
            if (tally[0] / tally[1] < passingMark) {
                atRisk++;
            }
        }
        return atRisk;
    }
}
