package persistence;

// imports (other files)
import model.Patient;
import model.StaffMember;
import model.TreatmentRecord;
import service.EmergencyWaitingRoom;
import service.PatientRegistry;
import service.Result;
import service.StaffRoster;
import service.Visit;
import service.VisitService;
import service.VisitStatus;

// imports (dependencies)
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

// saves hospital state so a restart brings it back, and rebuilds it into brand-new objects at startup.
// the sample files in data/ never get overwritten. saved state goes in its own folder (data/state/, which
// git ignores), and deleting that folder resets the app to the sample data.
//
// what gets saved, all through AtomicFile so a crash never leaves half a file:
//   patients.csv        every patient, in the order they arrived
//   visits.csv          every visit, oldest first, with its status and staff ID
//   waiting_lanes.csv   everyone still waiting, in the exact order the waiting room lists them
//   care_history.csv    every care record, oldest first, so reloading rebuilds the history stack
// workloads are not saved. on reload each one is rebuilt as the staff file's starting load plus one for
// every visit that is still ASSIGNED, so the assignments and workloads always agree.
public class PersistenceService {
    public static final String DEFAULT_STATE_DIR = "data/state";
    public static final String VISITS_HEADER = "visitID,patientID,status,staffID";
    public static final String LANES_HEADER = "patientID,triageLevel";
    public static final String CARE_HISTORY_HEADER = "patientID,treatment,timestamp,performedBy,visitID";

    private static final Logger LOG = Logger.getLogger(PersistenceService.class.getName());

    private final String stateDir;
    private final PatientRegistry registry;
    private final EmergencyWaitingRoom waitingRoom;  // these three are null for the patients-only version
    private final StaffRoster roster;
    private final VisitService visitService;
    private final PatientCsvWriter patientWriter = new PatientCsvWriter();

    // patients only (part 1). tests pass a temp folder here so they never touch the real data/ folder
    public PersistenceService(String stateDir, PatientRegistry registry) {
        this(stateDir, registry, null, null, null);
    }

    // the full version App uses. it saves and rebuilds patients, visits, waiting lanes, and workloads
    public PersistenceService(String stateDir, PatientRegistry registry, EmergencyWaitingRoom waitingRoom,
            StaffRoster roster, VisitService visitService) {
        this.stateDir = stateDir;
        this.registry = registry;
        this.waitingRoom = waitingRoom;
        this.roster = roster;
        this.visitService = visitService;
    }

    public String patientsFile() {
        return Path.of(stateDir, "patients.csv").toString();
    }

    public String visitsFile() {
        return Path.of(stateDir, "visits.csv").toString();
    }

    public String lanesFile() {
        return Path.of(stateDir, "waiting_lanes.csv").toString();
    }

    public String careHistoryFile() {
        return Path.of(stateDir, "care_history.csv").toString();
    }

    // where startup should read patients from: the saved state if there is one, else the sample data
    public String patientsPathToLoad(String samplePath) {
        return Files.exists(Path.of(patientsFile())) ? patientsFile() : samplePath;
    }

    // ---------------------------------------------------------------- saving

    // saves everything we track. the app calls this after every change that works. the number in the
    // result is how many patients were saved
    public Result<Integer> saveAll() {
        Result<Integer> patients = patientWriter.save(registry.getPatientRegistry(), patientsFile());
        if (!patients.isSuccess() || visitService == null) {
            return patients;
        }
        List<Visit> visits = visitService.getAllVisits();
        List<Patient> waiting = waitingRoom.getWaitingOrder();
        List<TreatmentRecord> careHistory = roster.getTreatmentHistory().getRecordsNewestFirst();
        try {
            AtomicFile.write(Path.of(visitsFile()), visitLines(visits));
            AtomicFile.write(Path.of(lanesFile()), laneLines(waiting));
            AtomicFile.write(Path.of(careHistoryFile()), careHistoryLines(careHistory));
        } catch (IOException e) {
            return new Result<>(false, null, "Couldn't save visits, waiting lanes, and care history to "
                    + stateDir + ": " + e.getMessage());
        }
        return new Result<>(true, patients.getData(), "Saved " + patients.getData() + " patients, " + visits.size()
                + " visits, " + waiting.size() + " waiting patients, and " + careHistory.size()
                + " care records to " + stateDir);
    }

    // one row per visit, oldest first. a waiting visit has no staff yet, so its staffID is blank
    private static List<String> visitLines(List<Visit> visits) {
        List<String> lines = new ArrayList<>();
        lines.add(VISITS_HEADER);
        for (Visit visit : visits) {
            StaffMember staff = visit.getAssignedStaff();
            lines.add(CsvUtil.joinLine(List.of(visit.getVisitID(), visit.getPatient().getPatientID(),
                    visit.getStatus().name(), staff == null ? "" : staff.getStaffId())));
        }
        return lines;
    }

    // everyone still waiting, lane 1 first and arrival order inside each lane, exactly as the waiting room
    // lists them. the triage level is only there so a person can read the file
    private static List<String> laneLines(List<Patient> waiting) {
        List<String> lines = new ArrayList<>();
        lines.add(LANES_HEADER);
        for (Patient patient : waiting) {
            lines.add(CsvUtil.joinLine(List.of(patient.getPatientID(), String.valueOf(patient.getTriageLevel()))));
        }
        return lines;
    }

    // The stack is newest-first in memory; save oldest-first so loading by pushing rows restores that order.
    private static List<String> careHistoryLines(List<TreatmentRecord> recordsNewestFirst) {
        List<String> lines = new ArrayList<>();
        lines.add(CARE_HISTORY_HEADER);
        for (int i = recordsNewestFirst.size() - 1; i >= 0; i--) {
            TreatmentRecord record = recordsNewestFirst.get(i);
            lines.add(CsvUtil.joinLine(Arrays.asList(record.getPatientID(), record.getTreatmentName(),
                    record.getTimestamp(), record.getPerformedBy(), record.getVisitId())));
        }
        return lines;
    }

    // ---------------------------------------------------------------- loading

    // rebuilds everything into this service's objects, which should be brand new and empty. App runs this
    // once at startup, and the tests run it on a second set of objects to prove a restart works.
    // order matters: staff and patients first, then the visits that point at them, then the lanes
    public Result<String> loadAll(String samplePatientsPath, String staffPath) {
        if (visitService == null) {
            throw new IllegalStateException("loadAll needs the full PersistenceService constructor.");
        }
        List<String> notes = new ArrayList<>();

        // 1. staff, with their starting workloads and availability from the staff file
        StaffCsvLoader staffLoader = new StaffCsvLoader();
        Result<Integer> staff = staffLoader.load(staffPath, roster);
        if (!staff.isSuccess()) {
            notes.add("no staff loaded (" + staff.getMessage() + ")");
        }

        // 2. patients, from the saved state if there is one, else the sample file
        PatientCsvLoader patientLoader = new PatientCsvLoader();
        String patientsPath = patientsPathToLoad(samplePatientsPath);
        Result<List<Patient>> patients = patientLoader.load(patientsPath);
        if (!patients.isSuccess()) {
            return new Result<>(false, null, patients.getMessage()); // for example when the file is missing
        }
        for (Patient patient : patients.getData()) {
            registry.addPatient(patient);
        }
        if (patientLoader.getSkippedRows() > 0) {
            notes.add(patientLoader.getSkippedRows() + " bad patient rows skipped");
        }

        // 3. visits, reconnected to the same patient and staff objects, with workloads rebuilt
        int[] visits = restoreVisits(); // {loaded, skipped}
        if (visits[1] > 0) {
            notes.add(visits[1] + " bad visit rows skipped");
        }

        int[] careRecords = restoreCareHistory(); // {loaded, skipped}
        if (careRecords[1] > 0) {
            notes.add(careRecords[1] + " bad care history rows skipped");
        }

        // 4. the waiting lanes in their exact saved order (the status bar already shows the count)
        restoreLanes();

        StringBuilder message = new StringBuilder("Loaded " + patients.getData().size() + " patients from " + patientsPath);
        if (staff.isSuccess()) {
            message.append(", ").append(staff.getData()).append(" staff");
        }
        if (visits[0] > 0) {
            message.append(", ").append(visits[0]).append(visits[0] == 1 ? " visit" : " visits");
        }
        message.append(".");
        if (!notes.isEmpty()) {
            message.append(" Note: ").append(String.join(", ", notes)).append(", see the console.");
        }
        return new Result<>(true, message.toString(), message.toString());
    }

    private int[] restoreCareHistory() {
        List<String> lines = readLines(careHistoryFile());
        int loaded = 0;
        int skipped = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || (i == 0 && line.startsWith("patientID"))) {
                continue;
            }
            try {
                List<String> fields = CsvUtil.parseLine(line);
                if (fields.size() != 5) {
                    throw new IllegalArgumentException("Expected 5 columns but found " + fields.size());
                }
                String patientId = fields.get(0);
                String treatment = fields.get(1);
                String timestamp = fields.get(2);
                String performedBy = fields.get(3);
                String visitId = fields.get(4);
                if (performedBy.isEmpty() && visitId.isEmpty()) {
                    roster.getTreatmentHistory().addTreatment(patientId, treatment, timestamp);
                } else if (visitId.isEmpty()) {
                    roster.getTreatmentHistory().addTreatment(patientId, treatment, timestamp, performedBy);
                } else {
                    roster.getTreatmentHistory().addTreatment(patientId, treatment, timestamp, performedBy, visitId);
                }
                loaded++;
            } catch (IllegalArgumentException badRow) {
                skipped++;
                LOG.warning(careHistoryFile() + " line " + (i + 1) + " skipped: " + badRow.getMessage());
            }
        }
        return new int[] { loaded, skipped };
    }

    // reads visits.csv if there is one. each row has to point at a patient and staff member that loaded,
    // or it gets skipped and logged, the same way bad patient rows do. returns {loaded, skipped}
    private int[] restoreVisits() {
        List<String> lines = readLines(visitsFile());
        int loaded = 0;
        int skipped = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || (i == 0 && line.startsWith("visitID"))) {
                continue;
            }
            try {
                restoreVisit(CsvUtil.parseLine(line));
                loaded++;
            } catch (IllegalArgumentException badRow) {
                skipped++;
                LOG.warning(visitsFile() + " line " + (i + 1) + " skipped: " + badRow.getMessage());
            }
        }
        return new int[] { loaded, skipped };
    }

    private void restoreVisit(List<String> fields) {
        if (fields.size() != 4) {
            throw new IllegalArgumentException("Expected 4 columns but found " + fields.size());
        }
        String visitId = fields.get(0).trim();
        String patientId = fields.get(1).trim();
        String statusText = fields.get(2).trim();
        String staffId = fields.get(3).trim();

        Patient patient = registry.getPatientByID(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("No patient has the ID " + patientId);
        }
        VisitStatus status;
        try {
            status = VisitStatus.valueOf(statusText);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown visit status " + statusText);
        }
        StaffMember staff = null;
        if (status == VisitStatus.WAITING) {
            if (!staffId.isEmpty()) {
                throw new IllegalArgumentException("A waiting visit can't have staff");
            }
        } else {
            staff = roster.findById(staffId);
            if (staff == null) {
                throw new IllegalArgumentException("No staff member has the ID " + staffId);
            }
        }
        Visit visit = new Visit(visitId, patient, status, staff); // the same object the registry and roster hold
        visitService.restoreVisit(visit);                          // rejects a duplicate visit ID
        if (status == VisitStatus.ASSIGNED) {
            roster.restoreAssignment(staff);                       // the derived workload goes up by one
        }
    }

    // puts everyone still waiting back in their lane. the saved file decides the order. anyone still waiting
    // who isn't in it (the first run, or a save that stopped partway) joins the end of their lane in the
    // order they arrived. nobody with an ASSIGNED or COMPLETE visit goes back in. returns how many are waiting
    private int restoreLanes() {
        Set<String> placed = new HashSet<>();
        List<String> lines = readLines(lanesFile());
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || (i == 0 && line.startsWith("patientID"))) {
                continue;
            }
            String patientId;
            try {
                patientId = CsvUtil.parseLine(line).get(0).trim();
            } catch (IllegalArgumentException badRow) {
                LOG.warning(lanesFile() + " line " + (i + 1) + " skipped: " + badRow.getMessage());
                continue;
            }
            Patient patient = registry.getPatientByID(patientId);
            if (patient == null || !stillWaiting(patient) || !placed.add(patientId)) {
                LOG.warning(lanesFile() + " line " + (i + 1) + " skipped: " + patientId + " isn't waiting");
                continue;
            }
            waitingRoom.addPatient(patient);
        }
        for (Patient patient : registry.getPatientRegistry()) {
            if (patient != null && stillWaiting(patient) && placed.add(patient.getPatientID())) {
                waitingRoom.addPatient(patient);
            }
        }
        return placed.size();
    }

    private boolean stillWaiting(Patient patient) {
        Visit visit = visitService.findVisit(patient.getPatientID());
        return visit == null || visit.getStatus() == VisitStatus.WAITING;
    }

    // a state file's lines, or none if it doesn't exist yet. a file we can't read counts as missing, and
    // the console says why
    private static List<String> readLines(String path) {
        Path file = Path.of(path);
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        try {
            List<String> lines = new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
            if (!lines.isEmpty() && !lines.get(0).isEmpty() && lines.get(0).charAt(0) == '﻿') {
                lines.set(0, lines.get(0).substring(1)); // byte order mark some editors add
            }
            return lines;
        } catch (IOException e) {
            LOG.warning("Couldn't read " + path + ": " + e.getMessage());
            return List.of();
        }
    }
}
