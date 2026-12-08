package AccPrisma;

import java.util.List;

public class Assessment {
    public final String title;
    public final String description;
    public final String competency;
    public final String gradeLevel;
    public final int timeLimitMinutes;
    public final String passage;
    public final List<Question> questions;

    public Assessment(String title, String description, String competency, String gradeLevel,
                      int timeLimitMinutes, String passage, List<Question> questions) {
        this.title = title;
        this.description = description;
        this.competency = competency;
        this.gradeLevel = gradeLevel;
        this.timeLimitMinutes = timeLimitMinutes;
        this.passage = passage;
        this.questions = questions;
    }

    @Override
    public String toString() {
        return title; // so this displays nicely in a JavaFX ComboBox, same as it did in Swing
    }
}
