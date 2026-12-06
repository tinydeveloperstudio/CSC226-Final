package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import model.Patient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import service.EmergencyWaitingRoom;
import service.IntakeService;
import service.PatientRegistry;
import service.Result;

// save and reload, part 1: patients. every test saves into a temp folder and rebuilds a brand new
// registry and waiting room from the saved file, the same way App does on startup. none of them touch data/
public class PersistenceServiceTest {
    @TempDir
    Path tempDir;

    // the same steps App runs at startup, into fresh objects
    private static List<Patient> reloadInto(PersistenceService persistence, String samplePath,
            PatientRegistry registry, EmergencyWaitingRoom waitingRoom) {
        Result<List<Patient>> loaded = new PatientCsvLoader().load(persistence.patientsPathToLoad(samplePath));
        assertTrue(loaded.isSuccess(), loaded.getMessage());
        for (Patient patient : loaded.getData()) {
            registry.addPatient(patient);
            waitingRoom.addPatient(patient);
        }
        return loaded.getData();
    }

    private static List<String> ids(List<Patient> patients) {
        List<String> ids = new ArrayList<>();
        for (Patient patient : patients) {
            ids.add(patient.getPatientID());
        }
        return ids;
    }

    @Test
    void savedPatientsComeBackWithEveryField() {
        PatientRegistry registry = new PatientRegistry();
        IntakeService intake = new IntakeService(registry, new EmergencyWaitingRoom());
        // a comma in the complaint, a two-word first name, no insurance, and the oldest allowed age
        assertTrue(intake.registerPatient("P011", "Mary Ann", "Vale", 125, "Cough, fever", 2,
                "Waiting", "Waiting Room", 9, "").isSuccess());
        PersistenceService persistence = new PersistenceService(tempDir.toString(), registry);
        Result<Integer> saved = persistence.saveAll();
        assertTrue(saved.isSuccess(), saved.getMessage());
        assertEquals(1, saved.getData());

        List<Patient> reloaded = reloadInto(persistence, "unused.csv", new PatientRegistry(), new EmergencyWaitingRoom());
        assertEquals(1, reloaded.size());
        Patient p = reloaded.get(0);
        assertEquals("P011", p.getPatientID());
        assertEquals("Mary Ann", p.getFirstName());
        assertEquals("Vale", p.getLastName());
        assertEquals(125, p.getAge());
        assertEquals("Cough, fever", p.getChiefComplaint());
        assertEquals(2, p.getTriageLevel());
        assertEquals("Waiting", p.getCurrentStage());
        assertEquals("Waiting Room", p.getAssignedRoom());
        assertEquals(9, p.getArrivalHour());
        assertEquals("", p.getInsuranceID());
    }

    @Test
    void reloadKeepsTriageOrderAndFifoInEachLane() {
        PatientRegistry registry = new PatientRegistry();
        EmergencyWaitingRoom waitingRoom = new EmergencyWaitingRoom();
        IntakeService intake = new IntakeService(registry, waitingRoom);
        intake.registerPatient("P011", "Jordan", "Vale", 30, "Sprained ankle", 2, "Waiting", "Waiting Room", 9, "");
        intake.registerPatient("P012", "Casey", "Lin", 41, "Chest pain", 1, "Waiting", "Waiting Room", 9, "");
        intake.registerPatient("P013", "Riley", "Moss", 22, "Migraine", 2, "Waiting", "Waiting Room", 10, "");
        List<String> before = ids(waitingRoom.getWaitingOrder());
        assertEquals(List.of("P012", "P011", "P013"), before);

        PersistenceService persistence = new PersistenceService(tempDir.toString(), registry);
        assertTrue(persistence.saveAll().isSuccess());

        EmergencyWaitingRoom reloadedRoom = new EmergencyWaitingRoom();
        reloadInto(persistence, "unused.csv", new PatientRegistry(), reloadedRoom);
        assertEquals(before, ids(reloadedRoom.getWaitingOrder()));
    }

    @Test
    void startupUsesSampleDataUntilSomethingIsSaved() throws Exception {
        Path sample = tempDir.resolve("sample.csv");
        Files.writeString(sample, PatientCsvWriter.HEADER + "\nP001,John Smith,45,Chest Pain,1,Admission,ER-101,8,INS-12345\n");
        PatientRegistry registry = new PatientRegistry();
        PersistenceService persistence = new PersistenceService(tempDir.resolve("state").toString(), registry);

        // nothing saved yet, so startup reads the sample file
        assertEquals(sample.toString(), persistence.patientsPathToLoad(sample.toString()));
        reloadInto(persistence, sample.toString(), registry, new EmergencyWaitingRoom());

        // after a save, startup reads the saved state instead, and the sample file is left alone
        assertTrue(persistence.saveAll().isSuccess());
        assertEquals(persistence.patientsFile(), persistence.patientsPathToLoad(sample.toString()));
        assertTrue(Files.readString(sample).contains("P001,John Smith"));
    }

    @Test
    void saveLeavesNoTempFileBehind() throws Exception {
        PatientRegistry registry = new PatientRegistry();
        new IntakeService(registry, new EmergencyWaitingRoom())
                .registerPatient("P011", "Jordan", "Vale", 30, "Sprained ankle", 2, "Waiting", "Waiting Room", 9, "");
        PersistenceService persistence = new PersistenceService(tempDir.toString(), registry);
        assertTrue(persistence.saveAll().isSuccess());
        assertTrue(Files.exists(Path.of(persistence.patientsFile())));
        assertTrue(Files.notExists(Path.of(persistence.patientsFile() + ".tmp")));
    }
}
