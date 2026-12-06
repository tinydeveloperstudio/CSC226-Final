package persistence;

// imports (other files)
import model.Patient;
import service.Result;

// imports (dependencies)
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

// reads the fictional patients from a CSV file (data/patients.csv by default) using a path relative to
// where the app starts. follows our Phase 1 failure rules: a missing file is a clear error, and a bad row
// gets skipped and logged with its line number while the rest keep loading.
// columns: patientID,name,age,chiefComplaint,triageLevel,currentStage,assignedRoom,arrivalHour,insuranceID
public class PatientCsvLoader {
    public static final String DEFAULT_PATH = "data/patients.csv";

    private static final Logger LOG = Logger.getLogger(PatientCsvLoader.class.getName()); // java.util.logging from the research log
    private static final int COLUMN_COUNT = 9;
    private static final String HEADER_START = "patientID";
    private static final char BYTE_ORDER_MARK = '﻿'; // invisible character some editors add to the start of a file

    private int skippedRows; // how many bad rows the last load skipped

    // loads every valid patient in the file, in file order
    public Result<List<Patient>> load(String path) {
        Path file = Path.of(path);
        if (!Files.isRegularFile(file)) {
            return new Result<>(false, null, "Couldn't find " + path + ". Start the app from the project folder.");
        }

        List<Patient> patients = new ArrayList<>();
        Set<String> seenIds = new HashSet<>(); // catches the same patient ID showing up twice
        skippedRows = 0;

        // reads the file one line at a time (UTF-8 so names with accents come through right)
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && !line.isEmpty() && line.charAt(0) == BYTE_ORDER_MARK) {
                    line = line.substring(1);
                }
                // skips blank lines and the header row
                if (line.isBlank() || (lineNumber == 1 && line.startsWith(HEADER_START))) {
                    continue;
                }
                // turns the row into a Patient. a bad row throws, gets logged, and loading keeps going
                try {
                    Patient patient = parseRow(CsvUtil.parseLine(line));
                    if (!seenIds.add(patient.getPatientID())) {
                        throw new IllegalArgumentException("duplicate patient ID " + patient.getPatientID());
                    }
                    patients.add(patient);
                } catch (IllegalArgumentException badRow) {
                    skippedRows++;
                    LOG.warning(path + " line " + lineNumber + " skipped: " + badRow.getMessage());
                }
            }
        } catch (IOException e) {
            return new Result<>(false, null, "Couldn't read " + path + ": " + e.getMessage());
        }
        return new Result<>(true, patients, "Loaded " + patients.size() + " patients");
    }

    // how many rows the last load() skipped, so the status bar can mention them
    public int getSkippedRows() {
        return skippedRows;
    }

    // checks every column and builds the Patient. throws with a clear reason if anything is wrong
    private static Patient parseRow(List<String> fields) {
        if (fields.size() != COLUMN_COUNT) {
            throw new IllegalArgumentException("expected " + COLUMN_COUNT + " columns but found " + fields.size());
        }
        String id = required(fields.get(0), "patient ID");
        String[] name = splitName(required(fields.get(1), "name"));
        int age = wholeNumber(fields.get(2), "age", 0, 125); // same limit IntakeService uses
        String complaint = required(fields.get(3), "chief complaint");
        int triageLevel = wholeNumber(fields.get(4), "triage level", 1, 4);
        String stage = fields.get(5).trim();
        String room = fields.get(6).trim();
        int arrivalHour = wholeNumber(fields.get(7), "arrival hour", 0, 23);
        String insuranceId = fields.get(8).trim(); // insurance is optional, so blank is fine

        return new Patient(id, name[0], name[1], age, complaint, triageLevel, stage, room, arrivalHour, insuranceId);
    }

    // makes sure a column isn't blank
    private static String required(String value, String fieldName) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is blank");
        }
        return trimmed;
    }

    // splits at the last space, so "Mary Ann Smith" becomes first "Mary Ann" and last "Smith"
    private static String[] splitName(String fullName) {
        int lastSpace = fullName.lastIndexOf(' ');
        if (lastSpace < 0) {
            throw new IllegalArgumentException("name \"" + fullName + "\" needs a first and last name");
        }
        return new String[] { fullName.substring(0, lastSpace).trim(), fullName.substring(lastSpace + 1).trim() };
    }

    // reads a whole number and makes sure it's in range (like triage level 1 to 4)
    private static int wholeNumber(String value, String fieldName, int min, int max) {
        int number;
        try {
            number = Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " \"" + value.trim() + "\" is not a whole number");
        }
        if (number < min || number > max) {
            throw new IllegalArgumentException(fieldName + " " + number + " is outside " + min + " to " + max);
        }
        return number;
    }
}
