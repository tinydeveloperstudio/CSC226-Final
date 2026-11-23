package edu.carroll.csc226.hospital.persistence;

// imports (other files)
import model.Patient;
import service.Result;

// imports (dependencies)
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// tests for PatientCsvLoader. covers the real sample file, a missing file, bad rows, duplicate IDs,
// a quoted comma, a two-word first name, and an empty file
class PatientCsvLoaderTest {
    private static final String HEADER =
            "patientID,name,age,chiefComplaint,triageLevel,currentStage,assignedRoom,arrivalHour,insuranceID";

    // JUnit makes a temporary folder for each test and deletes it afterward
    @TempDir
    Path tempDir;

    private final PatientCsvLoader loader = new PatientCsvLoader();

    // writes a small CSV into the temporary folder and returns its path
    private String writeCsv(String... rows) throws IOException {
        Path file = tempDir.resolve("patients.csv");
        Files.write(file, List.of(rows), StandardCharsets.UTF_8);
        return file.toString();
    }

    // the real data/patients.csv loads all 10 patients (Maven runs tests from the project folder)
    @Test
    void loadsTheSampleFileFromTheRepo() {
        Result<List<Patient>> result = loader.load(PatientCsvLoader.DEFAULT_PATH);

        assertTrue(result.isSuccess(), () -> result.getMessage());
        List<Patient> patients = result.getData();
        assertEquals(10, patients.size());
        assertEquals("P001", patients.get(0).getPatientID());
        assertEquals("John", patients.get(0).getFirstName());
        assertEquals("Smith", patients.get(0).getLastName());
        assertEquals(1, patients.get(0).getTriageLevel());
        assertEquals(0, loader.getSkippedRows());
    }

    // a missing file comes back as an error that names the file
    @Test
    void missingFileIsAClearError() {
        String path = tempDir.resolve("nope.csv").toString();

        Result<List<Patient>> result = loader.load(path);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("nope.csv"));
    }

    // each kind of bad row gets skipped and the good rows still load
    @Test
    void skipsBadRowsAndKeepsLoadingTheGoodOnes() throws IOException {
        String path = writeCsv(HEADER,
                "P101,Ana Lopez,30,Headache,3,Waiting,WR-1,9,INS-1",
                "P102,Ben Ortiz,twenty,Cough,4,Waiting,WR-1,9,INS-2",   // age is not a number
                "P103,Cal Park,40,Rash,5,Waiting,WR-1,9,INS-3",         // triage level outside 1 to 4
                "P104,Dee Moss,50,Fever,2,Waiting,WR-1",                // missing columns
                "P105,Eli Ford,60,Chest pain,1,Waiting,WR-1,25,INS-5",  // arrival hour outside 0 to 23
                "P106,Fay Diaz,70,Dizziness,2,Waiting,WR-1,10,INS-6");

        Result<List<Patient>> result = loader.load(path);

        assertTrue(result.isSuccess());
        assertEquals(List.of("P101", "P106"), ids(result.getData()));
        assertEquals(4, loader.getSkippedRows());
    }

    // the second row with the same ID gets skipped
    @Test
    void skipsADuplicatePatientId() throws IOException {
        String path = writeCsv(HEADER,
                "P201,Ana Lopez,30,Headache,3,Waiting,WR-1,9,INS-1",
                "P201,Someone Else,31,Cough,4,Waiting,WR-1,9,INS-2");

        Result<List<Patient>> result = loader.load(path);

        assertEquals(1, result.getData().size());
        assertEquals("Ana", result.getData().get(0).getFirstName());
    }

    // a complaint with a comma inside quotes stays one field (this is what CsvUtil is for)
    @Test
    void readsAQuotedComplaintWithAComma() throws IOException {
        String path = writeCsv(HEADER, "P301,Ana Lopez,30,\"Fell, hit head\",2,Waiting,WR-1,9,INS-1");

        Patient patient = loader.load(path).getData().get(0);

        assertEquals("Fell, hit head", patient.getChiefComplaint());
    }

    // "Mary Ann Smith" keeps "Mary Ann" together as the first name
    @Test
    void keepsAMultiWordFirstNameTogether() throws IOException {
        String path = writeCsv(HEADER, "P401,Mary Ann Smith,30,Headache,3,Waiting,WR-1,9,INS-1");

        Patient patient = loader.load(path).getData().get(0);

        assertEquals("Mary Ann", patient.getFirstName());
        assertEquals("Smith", patient.getLastName());
    }

    // a file with only the header loads zero patients without an error
    @Test
    void emptyFileLoadsZeroPatients() throws IOException {
        String path = writeCsv(HEADER);

        Result<List<Patient>> result = loader.load(path);

        assertTrue(result.isSuccess());
        assertTrue(result.getData().isEmpty());
    }

    // pulls just the IDs out of a list of patients, to compare easily
    private static List<String> ids(List<Patient> patients) {
        return patients.stream().map(Patient::getPatientID).toList();
    }
}
