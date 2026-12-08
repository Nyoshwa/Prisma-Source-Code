package AccPrisma;

//one message shown to a student under the bell icon
public class NotificationRecord {
    public final String id;          // unique, so a single notification can be found again
    public final String recipient;   // the student's username
    public final String type;        // WELCOME, NEW_ASSESSMENT or RESULT
    public final String title;
    public final String message;
    public final String dateTime;
    public boolean read;

    public NotificationRecord(String id, String recipient, String type, String title,
                              String message, String dateTime, boolean read) {
        this.id = id;
        this.recipient = recipient;
        this.type = type;
        this.title = title;
        this.message = message;
        this.dateTime = dateTime;
        this.read = read;
    }
}
