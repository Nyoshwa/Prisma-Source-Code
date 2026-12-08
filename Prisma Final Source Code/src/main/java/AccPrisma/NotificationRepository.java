package AccPrisma;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

//Store of every notification shown under a student's bell icon, saved to
//Notifications.txt so unread messages are still there after the app is closed.
//
//Hash table + linked lists: each student has their OWN LinkedList of notifications
//(new ones are only ever added at the end), and a HashMap (username -> that student's
//list) finds the right list directly, the same design as AttemptHistoryRepository.
//The bell shows them newest first by walking the list backwards.
//
//Notifications are created by the app itself when something happens:
//  - a student creates their account            (WELCOME)
//  - a teacher saves a new assessment           (NEW_ASSESSMENT, sent to every student)
//  - a student finishes an assessment           (RESULT: score, gaps, change since last time)
public class NotificationRepository {

    public static final String WELCOME = "WELCOME";
    public static final String NEW_ASSESSMENT = "NEW_ASSESSMENT";
    public static final String RESULT = "RESULT";

    //only the newest notifications are kept for each student, so the file cannot grow forever
    private static final int MAX_PER_STUDENT = 50;

    private static final File FILE = new File("Notifications.txt");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a");
    private static final Map<String, LinkedList<NotificationRecord>> byStudent = new HashMap<>();

    //runs once when the class is first used
    static {
        loadFromFile();
    }

    //usernames are compared ignoring capital letters and surrounding spaces
    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase();
    }

    private static String now() {
        return LocalDateTime.now().format(FORMAT);
    }

    //--- creating notifications ---

    //one notification for one student
    public static void notifyStudent(String username, String type, String title, String message) {
        if (key(username).isEmpty()) {
            return;
        }
        addToList(new NotificationRecord(UUID.randomUUID().toString(), key(username), type, title, message, now(), false));
        saveToFile();
    }

    //the same notification for every registered student (saved to the file only once)
    public static void notifyAllStudents(String type, String title, String message) {
        String time = now();
        boolean added = false;
        for (AccountService.Account account : new AccountService().listAccountsByType("student")) {
            addToList(new NotificationRecord(UUID.randomUUID().toString(), key(account.username),
                    type, title, message, time, false));
            added = true;
        }
        if (added) {
            saveToFile();
        }
    }

    public static void notifyWelcome(String username, String fullName) {
        notifyStudent(username, WELCOME, "Welcome to PRISMA, " + fullName + "!",
                "Your account is ready. Open Take Assessment to start a reading assessment. "
                        + "Your results and competency gaps will appear here.");
    }

    public static void notifyNewAssessment(Assessment assessment) {
        notifyAllStudents(NEW_ASSESSMENT, "New assessment: " + assessment.title,
                assessment.questions.size() + " question(s), " + assessment.timeLimitMinutes
                        + " minute(s). Open Take Assessment to start it.");
    }

    //Tells a student how an attempt went: the score, the competency gaps found in THIS
    //attempt (below the gap mark), and how the score changed from the attempt before it.
    //"previous" is null when this was the student's first attempt.
    public static void notifyResult(AttemptRecord latest, AttemptRecord previous) {
        notifyStudent(latest.studentUsername, RESULT, "Result: " + latest.assessmentTitle,
                resultMessage(latest, previous));
    }

    //the text of a result notification (kept separate so it can be tested without any files)
    static String resultMessage(AttemptRecord latest, AttemptRecord previous) {
        StringBuilder sb = new StringBuilder();
        sb.append("You scored ").append(latest.correctCount).append("/").append(latest.totalCount)
                .append(" (").append(latest.scorePercent).append("%). ");

        List<AttemptRecord> thisAttemptOnly = new ArrayList<>();
        thisAttemptOnly.add(latest);
        List<String> gaps = ProgressCalculator.gapCompetencies(
                ProgressCalculator.competencyPercentCorrect(thisAttemptOnly));
        if (gaps.isEmpty()) {
            sb.append("No competency gaps found.");
        } else {
            sb.append("Competency gaps (below ").append(ProgressCalculator.GAP_THRESHOLD).append("%): ")
                    .append(String.join(", ", gaps)).append(".");
        }

        if (previous != null) {
            int change = latest.scorePercent - previous.scorePercent;
            sb.append(" Compared with your previous attempt: ");
            if (change > 0) {
                sb.append("+").append(change).append("%.");
            } else if (change < 0) {
                sb.append(change).append("%.");
            } else {
                sb.append("no change.");
            }
        }
        return sb.toString();
    }

    //--- reading notifications ---

    //the student's notifications, NEWEST FIRST. A fresh list each time (the notification
    //objects themselves are shared, so marking one as read is seen everywhere).
    public static List<NotificationRecord> getForStudent(String username) {
        List<NotificationRecord> result = new ArrayList<>();
        LinkedList<NotificationRecord> list = byStudent.get(key(username));
        if (list != null) {
            Iterator<NotificationRecord> newestFirst = list.descendingIterator();
            while (newestFirst.hasNext()) {
                result.add(newestFirst.next());
            }
        }
        return result;
    }

    public static int unreadCount(String username) {
        int count = 0;
        LinkedList<NotificationRecord> list = byStudent.get(key(username));
        if (list != null) {
            for (NotificationRecord n : list) {
                if (!n.read) count++;
            }
        }
        return count;
    }

    public static void markAllRead(String username) {
        LinkedList<NotificationRecord> list = byStudent.get(key(username));
        if (list == null) {
            return;
        }
        boolean changed = false;
        for (NotificationRecord n : list) {
            if (!n.read) {
                n.read = true;
                changed = true;
            }
        }
        if (changed) {
            saveToFile();
        }
    }

    //removes all of a student's notifications (used when the student record is deleted)
    public static void removeForStudent(String username) {
        if (!key(username).isEmpty() && byStudent.remove(key(username)) != null) {
            saveToFile();
        }
    }

    public static void clearAll(String username) {
        LinkedList<NotificationRecord> list = byStudent.get(key(username));
        if (list != null && !list.isEmpty()) {
            list.clear();
            saveToFile();
        }
    }

    //--- storage ---

    private static void addToList(NotificationRecord record) {
        LinkedList<NotificationRecord> list = byStudent.computeIfAbsent(key(record.recipient), k -> new LinkedList<>());
        list.addLast(record);
        while (list.size() > MAX_PER_STUDENT) {
            list.removeFirst(); // drop the oldest
        }
    }

    //line format: id|recipient|type|title|message|dateTime|read(1 or 0)
    private static void saveToFile() {
        try (FileWriter writer = new FileWriter(FILE, false)) {
            for (LinkedList<NotificationRecord> list : byStudent.values()) {
                for (NotificationRecord n : list) {
                    List<String> fields = new ArrayList<>();
                    fields.add(n.id);
                    fields.add(n.recipient);
                    fields.add(n.type);
                    fields.add(n.title);
                    fields.add(n.message);
                    fields.add(n.dateTime);
                    fields.add(n.read ? "1" : "0");
                    writer.write(DataStore.join(fields) + "\n");
                }
            }
        } catch (IOException e) {
            // saving failed; the notifications stay in memory for this session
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
                    addToList(new NotificationRecord(f.get(0), f.get(1), f.get(2), f.get(3),
                            f.get(4), f.get(5), "1".equals(f.get(6))));
                } catch (RuntimeException e) {
                    // skip a damaged line instead of failing to start
                }
            }
        } catch (IOException e) {
            // unreadable file: start with no notifications
        }
    }
}
