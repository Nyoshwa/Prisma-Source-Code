package AccPrisma;

public class Question {
    public String questionText;
    public String[] choices;
    public int correctChoiceIndex;
    public String competency;

    public Question(String questionText, String[] choices, int correctChoiceIndex, String competency) {
        this.questionText = questionText;
        this.choices = choices;
        this.correctChoiceIndex = correctChoiceIndex;
        this.competency = ProgressCalculator.normalizeCompetency(competency); // old saved names map to the official ones
    }
}
