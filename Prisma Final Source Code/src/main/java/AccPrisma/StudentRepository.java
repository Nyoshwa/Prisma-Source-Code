package AccPrisma;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//Store of every student record a teacher has added.
//
//Hash tables: records are kept in a HashMap keyed by the unique student ID, so a
//record can be found directly from its ID without scanning the whole list. A
//second HashMap goes from a login username to its student ID, so attempts (which
//are saved under the username) can be matched back to the student's record.
//Records are saved to Students.txt so they are still there after the app is closed.
public class StudentRepository {

    private static final File FILE = new File("Students.txt");

    private static final Map<String, StudentRecord> byId = new HashMap<>();   // student ID -> record
    private static final Map<String, String> idByUsername = new HashMap<>();  // username -> student ID

    //runs once when the class is first used
    static {
        loadFromFile();
        addRecordsForOldAccounts();
    }

    //IDs are compared ignoring capital letters and surrounding spaces
    private static String key(String text) {
        return text.trim().toLowerCase();
    }

    //Hash-table lookup by student ID. Returns null if there is no such student.
    public static StudentRecord getById(String id) {
        return byId.get(key(id));
    }

    //Hash-table lookup by login username. Returns null if the account has no record.
    public static StudentRecord getByUsername(String username) {
        String id = idByUsername.get(key(username));
        return id == null ? null : byId.get(id);
    }

    //false (and nothing saved) if a student with this ID already exists
    public static boolean addStudent(StudentRecord record) {
        String k = key(record.id);
        if (byId.containsKey(k)) {
            return false;
        }
        byId.put(k, record);
        if (record.hasAccount()) {
            idByUsername.put(key(record.username), k);
        }
        saveToFile();
        return true;
    }

    //called when a student registers: ties the new login account to the student's record
    public static void linkAccount(String studentId, String username) {
        StudentRecord record = getById(studentId);
        if (record == null) {
            return;
        }
        record.username = username;
        idByUsername.put(key(username), key(record.id));
        saveToFile();
    }

    //The ID is the hash-table key and what the student registered with, so it stays the same.
    //The old record is replaced by a new one under the same key.
    //Returns false if there is no student with this ID.
    public static boolean updateStudent(String id, String fullName, String gradeLevel, String section) {
        StudentRecord old = getById(id);
        if (old == null) {
            return false;
        }
        byId.put(key(old.id), new StudentRecord(old.id, fullName, gradeLevel, section, old.username));
        saveToFile();
        return true;
    }

    //Delete (FR-02): removes the student and everything tied to them - the login account,
    //the assessment history and the notifications. Without this, an orphaned account would be
    //turned back into a student record the next time the app starts.
    //Returns false if there is no student with this ID.
    public static boolean deleteStudent(String id) {
        StudentRecord record = getById(id);
        if (record == null) {
            return false;
        }
        byId.remove(key(record.id));
        if (record.hasAccount()) {
            idByUsername.remove(key(record.username));
            new AccountService().deleteAccount(record.username);
            AttemptHistoryRepository.removeAttemptsForStudent(record.username);
            NotificationRepository.removeForStudent(record.username);
        }
        saveToFile();
        return true;
    }

    //a fresh list each time (in no particular order), so callers can sort or filter it freely
    public static List<StudentRecord> getAllStudents() {
        return new ArrayList<>(byId.values());
    }

    public static int count() {
        return byId.size();
    }

    //what to show for a username: the student's full name, or the username if there is no record
    public static String displayName(String username) {
        StudentRecord record = getByUsername(username);
        return record == null ? username : record.fullName;
    }

    //Student accounts created before student records existed have no record yet,
    //so give each one a basic record (ID = username) and nothing is lost.
    private static void addRecordsForOldAccounts() {
        boolean changed = false;
        for (AccountService.Account account : new AccountService().listAccountsByType("student")) {
            if (idByUsername.containsKey(key(account.username))) {
                continue;
            }
            StudentRecord existing = byId.get(key(account.username));
            if (existing == null) {
                StudentRecord record = new StudentRecord(account.username, account.username, "N/A", "N/A", account.username);
                byId.put(key(record.id), record);
                idByUsername.put(key(account.username), key(record.id));
                changed = true;
            } else if (!existing.hasAccount()) {
                existing.username = account.username;
                idByUsername.put(key(account.username), key(existing.id));
                changed = true;
            }
        }
        if (changed) {
            saveToFile();
        }
    }

    //line format: id|fullName|gradeLevel|section|username
    private static void saveToFile() {
        try (FileWriter writer = new FileWriter(FILE, false)) {
            for (StudentRecord s : byId.values()) {
                List<String> fields = new ArrayList<>();
                fields.add(s.id);
                fields.add(s.fullName);
                fields.add(s.gradeLevel);
                fields.add(s.section);
                fields.add(s.username);
                writer.write(DataStore.join(fields) + "\n");
            }
        } catch (IOException e) {
            // saving failed; the records stay in memory for this session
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
                    StudentRecord record = new StudentRecord(f.get(0), f.get(1), f.get(2), f.get(3), f.get(4));
                    byId.put(key(record.id), record);
                    if (record.hasAccount()) {
                        idByUsername.put(key(record.username), key(record.id));
                    }
                } catch (RuntimeException e) {
                    // skip a damaged line instead of failing to start
                }
            }
        } catch (IOException e) {
            // unreadable file: start with no records
        }
    }
}