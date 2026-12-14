package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import model.Patient;
import model.Seniority;
import model.StaffMember;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import service.EmergencyWaitingRoom;
import service.IntakeService;
import service.LayoutService;
import service.LayoutSummary;
import service.PatientRegistry;
import service.Result;
import service.StaffRoster;
import service.TreatmentHistory;
import service.Visit;
import service.VisitService;
import service.VisitStatus;
import structures.Graph;

// save and reload. every test saves into a temp folder and then rebuilds a brand-new set of objects from
// what was saved, the same way App does on startup. none of them touch data/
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

    // ---------------------------------------------------------------- part 2: visits, lanes, workloads

    // starting workloads for the tests. Nina starts at 1 so we can tell "starting load" apart from
    // "rebuilt from assignments", and James is off shift so the nurse picks below are predictable
    private static final String STAFF_CSV = "staffId,name,seniority,caseLoad,available\n"
            + "S01,Aisha Patel,TECH,0,true\n"
            + "S02,Nina Rivera,NURSE,1,true\n"
            + "S03,James Kim,RESIDENT,0,false\n"
            + "S05,Omar Haddad,NURSE,0,true\n";

    // one complete set of services wired together the way App does it. a test makes one, changes things,
    // saves, then makes a second one and loads into it. that second one is the "restart"
    private final class Hospital {
        final PatientRegistry registry = new PatientRegistry();
        final EmergencyWaitingRoom waitingRoom = new EmergencyWaitingRoom();
        final TreatmentHistory history = new TreatmentHistory();
        final StaffRoster roster = new StaffRoster(history);
        final IntakeService intake = new IntakeService(registry, waitingRoom);
        final VisitService visits = new VisitService(registry, waitingRoom, roster);
        final PersistenceService persistence = new PersistenceService(tempDir.resolve("state").toString(), registry,
                waitingRoom, roster, visits);

        Result<String> start() throws Exception {
            Path sample = tempDir.resolve("sample.csv");
            if (Files.notExists(sample)) {
                Files.writeString(sample, PatientCsvWriter.HEADER + "\n"); // no sample patients, so only ours exist
            }
            Path staff = tempDir.resolve("staff.csv");
            if (Files.notExists(staff)) {
                Files.writeString(staff, STAFF_CSV);
            }
            Result<String> loaded = persistence.loadAll(sample.toString(), staff.toString());
            assertTrue(loaded.isSuccess(), loaded.getMessage());
            return loaded;
        }

        void register(String id, String first, int triage, int hour) {
            assertTrue(intake.registerPatient(id, first, "Test", 30, "Fictional complaint", triage, "Waiting",
                    "Waiting Room", hour, "").isSuccess());
        }

        void save() {
            Result<Integer> saved = persistence.saveAll();
            assertTrue(saved.isSuccess(), saved.getMessage());
        }

        List<String> waitingIds() {
            return ids(waitingRoom.getWaitingOrder());
        }
    }

    // P012 assigned to Omar, P011 assigned to Nina and then completed, P013 opened and still waiting,
    // P014 never opened. visits come out as V001 (P012), V002 (P011), V003 (P013)
    private Hospital busyHospital() throws Exception {
        Hospital before = new Hospital();
        before.start();
        before.register("P011", "Jordan", 2, 9);
        before.register("P012", "Casey", 1, 9);
        before.register("P013", "Riley", 2, 10);
        before.register("P014", "Avery", 3, 10);
        assertEquals("S05", before.visits.assignStaff("P012", Seniority.NURSE).getData().getStaffId());
        assertEquals("S02", before.visits.assignStaff("P011", Seniority.NURSE).getData().getStaffId());
        assertTrue(before.visits.recordCare("P012", "Initial exam").isSuccess());
        assertTrue(before.visits.recordCare("P012", "X-ray, left arm").isSuccess());
        assertTrue(before.visits.recordCare("P011", "Medication").isSuccess());
        assertTrue(before.visits.completeVisit("P011").isSuccess());
        assertTrue(before.visits.getVisit("P013").isSuccess());
        before.save();
        return before;
    }

    @Test
    void visitsReconnectToTheSamePatientsAndStaffAfterRestart() throws Exception {
        busyHospital();
        Hospital after = new Hospital();
        after.start();

        Visit assigned = after.visits.findVisit("P012");
        assertEquals("V001", assigned.getVisitID());
        assertEquals(VisitStatus.ASSIGNED, assigned.getStatus());
        assertSame(after.registry.getPatientByID("P012"), assigned.getPatient()); // the same object, not a copy
        assertSame(after.roster.findById("S05"), assigned.getAssignedStaff());

        Visit done = after.visits.findVisit("P011");
        assertEquals("V002", done.getVisitID());
        assertEquals(VisitStatus.COMPLETE, done.getStatus());
        assertSame(after.roster.findById("S02"), done.getAssignedStaff());

        Visit open = after.visits.findVisit("P013");
        assertEquals("V003", open.getVisitID());
        assertEquals(VisitStatus.WAITING, open.getStatus());
        assertNull(open.getAssignedStaff());

        assertNull(after.visits.findVisit("P014")); // never opened, so still no visit
        assertEquals(3, after.visits.getAllVisits().size());
    }

    @Test
    void waitingLanesComeBackInTheExactSameOrder() throws Exception {
        Hospital before = new Hospital();
        before.start();
        before.register("P011", "Jordan", 2, 9);
        before.register("P012", "Casey", 1, 9);
        before.register("P013", "Riley", 2, 10);
        before.register("P014", "Avery", 2, 10);
        before.register("P015", "Quinn", 3, 11);
        before.visits.assignStaff("P013", Seniority.NURSE); // pulls someone out of the middle of lane 2
        before.save();
        List<String> order = before.waitingIds();
        assertEquals(List.of("P012", "P011", "P014", "P015"), order);

        Hospital after = new Hospital();
        after.start();
        assertEquals(order, after.waitingIds());
        for (Patient patient : after.waitingRoom.getWaitingOrder()) {
            assertSame(after.registry.getPatientByID(patient.getPatientID()), patient);
        }
    }

    @Test
    void workloadsAgreeWithActiveAssignmentsAfterRestart() throws Exception {
        busyHospital();
        Hospital after = new Hospital();
        after.start();

        // starting load from the staff file, plus one for each visit that is still ASSIGNED
        assertEquals(1, after.roster.findById("S05").getCaseLoad()); // 0 + P012
        assertEquals(1, after.roster.findById("S02").getCaseLoad()); // 1 + nothing, P011 is complete
        assertEquals(0, after.roster.findById("S03").getCaseLoad());

        // the reloaded assignment still completes exactly once
        assertTrue(after.visits.completeVisit("P012").isSuccess());
        assertEquals(0, after.roster.findById("S05").getCaseLoad());
        assertFalse(after.visits.completeVisit("P012").isSuccess());
        assertEquals(0, after.roster.findById("S05").getCaseLoad());
    }

    @Test
    void careHistoryRestoresInNewestFirstOrderAfterRestart() throws Exception {
        Hospital before = busyHospital();
        String savedHistoryNewestFirst = before.history.displayHistory();
        Hospital restarted = new Hospital();
        restarted.start();

        assertEquals(savedHistoryNewestFirst, restarted.history.displayHistory());
    }

    @Test
    void newVisitIdsKeepCountingAfterRestart() throws Exception {
        busyHospital();
        Hospital after = new Hospital();
        after.start();
        assertEquals("V004", after.visits.getVisit("P014").getData().getVisitID()); // never a second V001
    }

    @Test
    void firstRunFromSampleFilesPutsEveryoneInTheirLanes() throws Exception {
        Path sample = tempDir.resolve("sample.csv");
        Files.writeString(sample, PatientCsvWriter.HEADER + "\n"
                + "P001,John Smith,45,Chest Pain,1,Admission,ER-101,8,INS-1\n"
                + "P002,Ava Lee,30,Sprain,3,Waiting,Waiting Room,8,INS-2\n"
                + "P003,Leo Park,52,Fever,1,Waiting,Waiting Room,9,INS-3\n");
        Hospital fresh = new Hospital();
        Result<String> loaded = fresh.start();
        assertEquals(List.of("P001", "P003", "P002"), fresh.waitingIds());
        assertEquals(0, fresh.visits.getAllVisits().size());
        assertEquals(4, fresh.roster.size());
        assertTrue(loaded.getMessage().startsWith("Loaded 3 patients from "), loaded.getMessage());
    }

    @Test
    void aBadVisitRowIsSkippedAndEverythingElseStillLoads() throws Exception {
        Hospital before = busyHospital();
        Files.writeString(Path.of(before.persistence.visitsFile()),
                "V099,P999,ASSIGNED,S05\nV098,P014,ASSIGNED,S77\nV097,P014,LOST,\n",
                java.nio.file.StandardOpenOption.APPEND);

        Hospital after = new Hospital();
        Result<String> loaded = after.start();
        assertTrue(loaded.getMessage().contains("3 bad visit rows skipped"), loaded.getMessage());
        assertEquals(VisitStatus.ASSIGNED, after.visits.findVisit("P012").getStatus());
        assertNull(after.visits.findVisit("P014"));                  // the bad rows didn't attach to anyone
        assertEquals(1, after.roster.findById("S05").getCaseLoad()); // and didn't raise anyone's workload
        assertTrue(after.waitingIds().contains("P014"));             // P014 is still waiting
    }

    @Test
    void aWaitingPatientMissingFromTheLanesFileStillGetsALane() throws Exception {
        Hospital before = busyHospital();
        // as if the save stopped after patients.csv but before waiting_lanes.csv caught up
        Files.writeString(Path.of(before.persistence.lanesFile()), PersistenceService.LANES_HEADER + "\nP013,2\n");

        Hospital after = new Hospital();
        after.start();
        assertEquals(List.of("P013", "P014"), after.waitingIds()); // P014 joins the end, nobody is lost
    }

    @Test
    void savedStateFilesAreReadableAndLeaveNoTempFiles() throws Exception {
        Hospital before = busyHospital();
        List<String> visits = Files.readAllLines(Path.of(before.persistence.visitsFile()));
        assertEquals(List.of(PersistenceService.VISITS_HEADER, "V001,P012,ASSIGNED,S05", "V002,P011,COMPLETE,S02",
                "V003,P013,WAITING,"), visits);
        List<String> lanes = Files.readAllLines(Path.of(before.persistence.lanesFile()));
        assertEquals(List.of(PersistenceService.LANES_HEADER, "P013,2", "P014,3"), lanes);
        assertTrue(Files.notExists(Path.of(before.persistence.visitsFile() + ".tmp")));
        assertTrue(Files.notExists(Path.of(before.persistence.lanesFile() + ".tmp")));
        List<String> careHistory = Files.readAllLines(Path.of(before.persistence.careHistoryFile()));
        assertEquals(PersistenceService.CARE_HISTORY_HEADER, careHistory.get(0));
        assertEquals(List.of("Initial exam", "X-ray, left arm", "Medication"),
                careHistory.subList(1, careHistory.size()).stream()
                        .map(row -> CsvUtil.parseLine(row).get(1)).toList());
        assertTrue(Files.notExists(Path.of(before.persistence.careHistoryFile() + ".tmp")));
    }

    @Test
    void graphLoadsIntoABrandNewInstanceFromATempMap() throws Exception {
        Path mapFile = tempDir.resolve("hospital_map.csv");
        Files.writeString(mapFile, "StartingNode,DestinationNode,Distance\n"
                + "Emergency Room,Waiting Room,2\n"
                + "Waiting Room,Pharmacy,1\n"
                + "Emergency Room,Pharmacy,5\n");

        LayoutService first = new LayoutService(new Graph());
        Result<LayoutSummary> firstLoad = first.loadLayout(mapFile.toString());
        assertTrue(firstLoad.isSuccess(), firstLoad.getMessage());

        LayoutService restarted = new LayoutService(new Graph());
        Result<LayoutSummary> restartedLoad = restarted.loadLayout(mapFile.toString());
        assertTrue(restartedLoad.isSuccess(), restartedLoad.getMessage());
        assertEquals(3, restartedLoad.getData().getLocationCount());
        assertEquals(3, restartedLoad.getData().getConnectionCount());
        assertEquals(List.of("Emergency Room", "Waiting Room", "Pharmacy"),
                restarted.getGraph().findShortestPath("Emergency Room", "Pharmacy"));
        assertEquals(3, restarted.getGraph().getShortestDistance("Emergency Room", "Pharmacy"));
    }
}