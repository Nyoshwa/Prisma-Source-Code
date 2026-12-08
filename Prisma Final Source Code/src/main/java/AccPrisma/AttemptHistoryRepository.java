package AccPrisma;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

//Store of every completed assessment attempt, saved to AttemptHistory.txt so
//results are still there after the app is closed.
//
//Linked lists: each student has their OWN LinkedList of attempts (their assessment
//history). Attempts are only ever added at the end and read back in order, which is
//what a linked list is good at. A hash table (username -> that student's list) finds
//the right list directly. One more LinkedList keeps every attempt in the order it
//happened, for the teacher's views.
public class AttemptHistoryRepository {

    private static final File FILE = new File("AttemptHistory.txt");
    private static final LinkedList<AttemptRecord> attempts = new LinkedList<>();
    private static final Map<String, LinkedList<AttemptRecord>> historyByStudent = new HashMap<>();

    //runs once when the class is first used: loads any previously saved attempts
    static {
        loadFromFile();
    }

    public static void addAttempt(AttemptRecord record) {
        addToLists(record);
        saveToFile();
    }

    private static void addToLists(AttemptRecord record) {
        attempts.addLast(record);
        historyByStudent.computeIfAbsent(record.studentUsername, k -> new LinkedList<>()).addLast(record);
    }

    //A student's own history, oldest first. Found through the hash table, so there is
    //no need to scan everyone's attempts. A copy is returned so callers may sort it.
    public static List<AttemptRecord> getAttemptsForStudent(String username) {
        LinkedList<AttemptRecord> history = historyByStudent.get(username);
        return history == null ? new ArrayList<>() : new ArrayList<>(history);
    }

    //Searching: scans the attempts for those of one assessment (matched by title)
    public static List<AttemptRecord> getAttemptsForAssessment(String assessmentTitle) {
        List<AttemptRecord> result = new ArrayList<>();
        for (AttemptRecord record : attempts) {
            if (record.assessmentTitle.equals(assessmentTitle)) {
                result.add(record);
            }
        }
        return result;
    }

    //removes every attempt of one student (used when the student record is deleted)
    public static void removeAttemptsForStudent(String username) {
        if (historyByStudent.remove(username) != null) {
            attempts.removeIf(a -> a.studentUsername.equals(username));
            saveToFile();
        }
    }

    public static List<AttemptRecord> getAllAttempts() {
        return attempts;
    }

    //line format: username|title|dateTime|correct|total|competencyCount|name|correct|total|...|itemResults
    private static void saveToFile() {
        try (FileWriter writer = new FileWriter(FILE, false)) {
            for (AttemptRecord a : attempts) {
                List<String> fields = new ArrayList<>();
                fields.add(a.studentUsername);
                fields.add(a.assessmentTitle);
                fields.add(a.dateTime);
                fields.add(String.valueOf(a.correctCount));
                fields.add(String.valueOf(a.totalCount));
                fields.add(String.valueOf(a.competencyBreakdown.size()));
                for (Map.Entry<String, int[]> entry : a.competencyBreakdown.entrySet()) {
                    fields.add(entry.getKey());
                    fields.add(String.valueOf(entry.getValue()[0]));
                    fields.add(String.valueOf(entry.getValue()[1]));
                }
                fields.add(a.itemResults);
                writer.write(DataStore.join(fields) + "\n");
            }
        } catch (IOException e) {
            // saving failed; the attempt stays in memory for this session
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
                    Map<String, int[]> breakdown = new HashMap<>();
                    int count = Integer.parseInt(f.get(5));
                    int pos = 6;
                    for (int i = 0; i < count; i++) {
                        //older files used other competency names; merge them into the official ones
                        String competency = ProgressCalculator.normalizeCompetency(f.get(pos));
                        int[] tally = breakdown.computeIfAbsent(competency, k -> new int[2]);
                        tally[0] += Integer.parseInt(f.get(pos + 1));
                        tally[1] += Integer.parseInt(f.get(pos + 2));
                        pos += 3;
                    }
                    //attempts saved before per-question results existed have no last field
                    String itemResults = pos < f.size() ? f.get(pos) : "";
                    addToLists(new AttemptRecord(f.get(0), f.get(1), f.get(2),
                            Integer.parseInt(f.get(3)), Integer.parseInt(f.get(4)), breakdown, itemResults));
                } catch (RuntimeException e) {
                    // skip a damaged line instead of failing to start
                }
            }
        } catch (IOException e) {
            // unreadable file: start with an empty history
        }
    }
}
