package AccPrisma;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

//Store of every assessment a teacher has created. Uses a resizable array
//(ArrayList) since the number of assessments keeps growing, and saves them to
//Assessments.txt so they are still there after the app is closed.
public class AssessmentRepository {

    private static final File FILE = new File("Assessments.txt");
    private static final List<Assessment> assessments = new ArrayList<>();

    //runs once when the class is first used: loads saved assessments, and only
    //if there are none yet, adds the sample assessment so students have
    //something to try before a teacher creates one
    static {
        loadFromFile();
        if (assessments.isEmpty()) {
            assessments.add(buildSampleAssessment());
            saveToFile();
        }
    }

    public static void addAssessment(Assessment assessment) {
        assessments.add(assessment);
        saveToFile();
    }

    public static List<Assessment> getAllAssessments() {
        return assessments;
    }

    private static Assessment buildSampleAssessment() {
        String samplePassage =
                "The rainforest are often called the 'lungs of the Earth' because "
                        + "they produce a large amount of oxygen. They are home to millions "
                        + "of plants and animals. However, deforestation threatens their survival.";

        List<Question> sampleQuestions = new ArrayList<>(Arrays.asList(
                new Question("What is the main idea of the passage?",
                        new String[]{
                                "Rainforests are the lungs of the Earth.",
                                "Deforestation is a major problem.",
                                "Rainforests are home to many animals.",
                                "The Earth produces a large amount of oxygen."
                        }, 0, "Main Idea"),
                new Question("Why are rainforests called the 'lungs of the Earth'?",
                        new String[]{
                                "They are large and green.",
                                "They produce a large amount of oxygen.",
                                "They are found near the equator.",
                                "They are home to millions of species."
                        }, 1, "Inference"),
                new Question("What threatens the survival of rainforests?",
                        new String[]{
                                "Oxygen production",
                                "Plant growth",
                                "Deforestation",
                                "Animal migration"
                        }, 2, "Main Idea")
        ));

        return new Assessment("Reading Comprehension 3", "Sample assessment",
                "Main Idea", "Grade 9", 30, samplePassage, sampleQuestions);
    }

    //line format: title|description|competency|gradeLevel|timeLimit|passage|questionCount|
    //then for each question: text|choiceA|choiceB|choiceC|choiceD|correctIndex|competency
    private static void saveToFile() {
        try (FileWriter writer = new FileWriter(FILE, false)) {
            for (Assessment a : assessments) {
                List<String> fields = new ArrayList<>();
                fields.add(a.title);
                fields.add(a.description);
                fields.add(a.competency);
                fields.add(a.gradeLevel);
                fields.add(String.valueOf(a.timeLimitMinutes));
                fields.add(a.passage);
                fields.add(String.valueOf(a.questions.size()));
                for (Question q : a.questions) {
                    fields.add(q.questionText);
                    fields.addAll(Arrays.asList(q.choices));
                    fields.add(String.valueOf(q.correctChoiceIndex));
                    fields.add(q.competency);
                }
                writer.write(DataStore.join(fields) + "\n");
            }
        } catch (IOException e) {
            // saving failed; the assessments stay in memory for this session
        }
    }

    private static void loadFromFile() {
        if (!FILE.exists()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    List<String> f = DataStore.split(line);
                    int questionCount = Integer.parseInt(f.get(6));
                    List<Question> questions = new ArrayList<>();
                    int pos = 7;
                    for (int i = 0; i < questionCount; i++) {
                        String text = f.get(pos);
                        String[] choices = {f.get(pos + 1), f.get(pos + 2), f.get(pos + 3), f.get(pos + 4)};
                        int correct = Integer.parseInt(f.get(pos + 5));
                        String competency = f.get(pos + 6);
                        questions.add(new Question(text, choices, correct, competency));
                        pos += 7;
                    }
                    assessments.add(new Assessment(f.get(0), f.get(1), ProgressCalculator.normalizeCompetency(f.get(2)), f.get(3),
                            Integer.parseInt(f.get(4)), f.get(5), questions));
                } catch (RuntimeException e) {
                    // skip a damaged line instead of failing to start
                }
            }
        } catch (IOException e) {
            // unreadable file: fall back to the sample assessment
        }
    }
}
