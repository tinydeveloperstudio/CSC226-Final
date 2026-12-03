package persistence;

// imports (dependencies)
import java.util.ArrayList;
import java.util.List;

// small CSV helper from our Phase 1 persistence plan. splits one line into fields and quotes values
// on the way out, so a comma inside a field (like "Fell, hit head") doesn't break the columns.
// we chose to build this ourselves instead of using a library (see the research log)
public final class CsvUtil {

    // only static helpers, so nobody needs to create a CsvUtil
    private CsvUtil() {
    }

    // splits one CSV line into its fields. commas inside double quotes stay part of the field,
    // and "" inside quotes turns into one ". throws an error if a quoted field never closes
    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder(); // the field being built right now
        boolean inQuotes = false;                  // true while we're between a pair of quotes

        // goes through the line one character at a time
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (inQuotes) {
                if (c == '"') {
                    // two quotes in a row means a real quote character, one quote means the quotes end
                    boolean doubledQuote = i + 1 < line.length() && line.charAt(i + 1) == '"';
                    if (doubledQuote) {
                        field.append('"');
                        i++; // skips the second quote
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c); // anything inside quotes is part of the field, even commas
                }
            } else if (c == '"') {
                inQuotes = true; // a quote starts a quoted section
            } else if (c == ',') {
                // a comma outside quotes ends the field, so save it and start a new one
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }

        // if we're still inside quotes at the end, the line is broken
        if (inQuotes) {
            throw new IllegalArgumentException("a quoted field is missing its closing quote");
        }
        fields.add(field.toString()); // saves the last field (there's no comma after it)
        return fields;
    }

    // gets one value ready to write. only adds quotes when it has a comma, quote, or line break
    public static String quote(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        // doubles any quotes inside, then wraps the whole thing in quotes
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    // joins values into one CSV line, quoting each one only if it needs it
    public static String joinLine(List<String> values) {
        List<String> quoted = new ArrayList<>();
        for (String value : values) {
            quoted.add(quote(value));
        }
        return String.join(",", quoted);
    }
}
