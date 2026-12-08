package AccPrisma;

//one student's record, added by a teacher. The student ID is the unique key
//used by StudentRepository's hash table. "username" stays empty until the
//student creates a login account using this ID.
public class StudentRecord {
    public final String id;
    public final String fullName;
    public final String gradeLevel;
    public final String section;
    public String username;

    public StudentRecord(String id, String fullName, String gradeLevel, String section, String username) {
        this.id = id;
        this.fullName = fullName;
        this.gradeLevel = gradeLevel;
        this.section = section;
        this.username = username == null ? "" : username;
    }

    public boolean hasAccount() {
        return !username.isEmpty();
    }

    @Override
    public String toString() {
        return id + " - " + fullName; // shown in dropdowns
    }
}
