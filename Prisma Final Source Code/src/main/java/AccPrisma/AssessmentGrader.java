package AccPrisma;

import java.util.HashMap;
import java.util.Map;

public class AssessmentGrader {

    public static class GradeResult {
        public final int correctCount;
        public final int totalCount;
        public final int scorePercent;
        public final Map<String, int[]> competencyBreakdown;
        public final String itemResults; // one character per question: '1' = correct, '0' = wrong or unanswered

        public GradeResult(int correctCount, int totalCount, Map<String, int[]> competencyBreakdown,
                           String itemResults) {
            this.correctCount = correctCount;
            this.totalCount = totalCount;
            this.scorePercent = totalCount == 0 ? 0 : (correctCount * 100) / totalCount;
            this.competencyBreakdown = competencyBreakdown;
            this.itemResults = itemResults;
        }
    }

    public static GradeResult grade(Question[] questions, int[] selectedAnswers) {
        int correct = 0;
        Map<String, int[]> breakdown = new HashMap<>();
        StringBuilder items = new StringBuilder();

        for (int i = 0; i < questions.length; i++) {
            Question question = questions[i];
            boolean isCorrect = selectedAnswers[i] == question.correctChoiceIndex;
            if (isCorrect) {
                correct++;
            }
            items.append(isCorrect ? '1' : '0');

            int[] tally = breakdown.computeIfAbsent(question.competency, key -> new int[2]);
            tally[1]++;
            if (isCorrect) {
                tally[0]++;
            }
        }

        return new GradeResult(correct, questions.length, breakdown, items.toString());
    }
}
