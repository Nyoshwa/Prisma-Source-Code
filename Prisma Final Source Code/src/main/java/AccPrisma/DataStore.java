package AccPrisma;

import java.util.ArrayList;
import java.util.List;

//Helper for saving records to plain text files, one record per line.
//Fields are joined with "|". Because a passage or question may itself contain
//a "|", a backslash, or a line break, those are escaped when saving and
//restored when loading, so one record always stays on exactly one line.
public class DataStore {

    public static String escape(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c == '\\') {
                sb.append("\\\\");
            } else if (c == '|') {
                sb.append("\\p");
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c != '\r') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String unescape(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                if (next == 'p') {
                    sb.append('|');
                } else if (next == 'n') {
                    sb.append('\n');
                } else {
                    sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    //turns a list of fields into one escaped, "|"-separated line
    public static String join(List<String> fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(escape(fields.get(i)));
        }
        return sb.toString();
    }

    //reverse of join: splits on the raw "|" separators, then restores each field
    public static List<String> split(String line) {
        List<String> fields = new ArrayList<>();
        for (String part : line.split("\\|", -1)) {
            fields.add(unescape(part));
        }
        return fields;
    }
}
