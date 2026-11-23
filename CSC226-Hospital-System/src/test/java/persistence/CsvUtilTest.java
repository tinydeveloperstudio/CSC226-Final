package edu.carroll.csc226.hospital.persistence;

// imports (dependencies)
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

// tests for CsvUtil. covers normal lines, quoted commas, doubled quotes, empty fields,
// broken quotes, and writing then reading back the same values
class CsvUtilTest {

    // a plain line splits on every comma
    @Test
    void splitsPlainFields() {
        assertEquals(List.of("P001", "John Smith", "45"), CsvUtil.parseLine("P001,John Smith,45"));
    }

    // a comma inside quotes stays part of the field instead of splitting it
    @Test
    void keepsCommaInsideQuotedField() {
        assertEquals(List.of("P011", "Fell, hit head", "3"), CsvUtil.parseLine("P011,\"Fell, hit head\",3"));
    }

    // "" inside a quoted field turns into one quote character
    @Test
    void turnsDoubledQuoteIntoOneQuote() {
        assertEquals(List.of("He said \"ouch\"", "x"), CsvUtil.parseLine("\"He said \"\"ouch\"\"\",x"));
    }

    // empty fields count, including one at the very end (String.split(",") would drop that one)
    @Test
    void keepsEmptyFields() {
        assertEquals(List.of("a", "", "c", ""), CsvUtil.parseLine("a,,c,"));
    }

    // a quote that never closes is a broken line, so it should throw instead of guessing
    @Test
    void rejectsUnclosedQuote() {
        assertThrows(IllegalArgumentException.class, () -> CsvUtil.parseLine("P012,\"Chest pain,1"));
    }

    // quote() only adds quotes when the value needs them, and null becomes empty
    @Test
    void quoteOnlyWhenNeeded() {
        assertEquals("Headache", CsvUtil.quote("Headache"));
        assertEquals("\"Fell, hit head\"", CsvUtil.quote("Fell, hit head"));
        assertEquals("", CsvUtil.quote(null));
    }

    // writing values out and reading them back in gives the exact same values
    @Test
    void writingThenReadingGivesBackTheSameValues() {
        List<String> values = List.of("P013", "Ortiz, Daniel", "Said \"it hurts\"", "");
        assertEquals(values, CsvUtil.parseLine(CsvUtil.joinLine(values)));
    }
}
