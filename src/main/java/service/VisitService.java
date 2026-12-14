package service;

// imports (other files)
import model.Patient;
import model.Seniority;
import model.StaffMember;
import model.TreatmentRecord;

// imports (dependencies)
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.time.LocalDateTime;

// ties visits to the rest of the hospital, and the Visit tab only talks to this class.
//  - every waiting patient gets one open visit, made the first time someone looks it up
//  - assigning staff goes through Beck's Visit.assign, then takes the patient out of their waiting lane
//  - completing goes through Visit.complete, which lowers the staff member's workload exactly once
// every method returns a Result, so a failure shows a message and never leaves half-finished state
public class VisitService {
    private final PatientRegistry registry;
    private final EmergencyWaitingRoom waitingRoom;
    private final StaffRoster roster;

    private final Map<String, Visit> visitsById = new LinkedHashMap<>();        // every visit by its ID, oldest first
    private final Map<String, String> latestVisitByPatient = new HashMap<>();  // patient ID to their newest visit ID
    private int nextVisitNumber = 1;

    public VisitService(PatientRegistry registry, EmergencyWaitingRoom waitingRoom, StaffRoster roster) {
        this.registry = registry;
        this.waitingRoom = waitingRoom;
        this.roster = roster;
    }

    // the patient's current visit. a waiting patient with no open visit gets a new WAITING one, and a
    // patient whose visit is done gets their completed visit back so the tab can still show it
    public Result<Visit> getVisit(String patientID) {
        if (patientID == null || patientID.isBlank()) {
            return new Result<>(false, null, "Enter a patient ID.");
        }
        String id = patientID.trim();
        if (registry.getPatientByID(id) == null) {
            return new Result<>(false, null, "No patient has the ID " + id + ".");
        }
        Visit latest = latestVisit(id);
        if (latest != null && latest.getStatus() != VisitStatus.COMPLETE) {
            return new Result<>(true, latest, "Visit " + latest.getVisitID() + " is " + describe(latest) + ".");
        }
        if (isWaiting(id)) {
            Visit opened = openVisit(registry.getPatientByID(id));
            return new Result<>(true, opened, "Opened visit " + opened.getVisitID() + ". It's waiting for staff.");
        }
        if (latest != null) {
            return new Result<>(true, latest, "Visit " + latest.getVisitID() + " is complete.");
        }
        return new Result<>(false, null, id + " isn't in the waiting list and has no visit.");
    }

    // assigns the best qualified staff member using the roster's rule (lowest workload, then lower
    // seniority, then staff ID) and takes the patient out of their waiting lane
    public Result<StaffMember> assignStaff(String patientID, Seniority needed) {
        if (needed == null) {
            return new Result<>(false, null, "Pick the seniority this visit needs.");
        }
        Result<Visit> found = getVisit(patientID);
        if (!found.isSuccess()) {
            return new Result<>(false, null, found.getMessage());
        }
        Visit visit = found.getData();
        String visitId = visit.getVisitID();
        if (visit.getStatus() == VisitStatus.ASSIGNED) {
            StaffMember current = visit.getAssignedStaff();
            return new Result<>(false, null, "Visit " + visitId + " already has " + current.getName()
                    + " (" + current.getStaffId() + "). Nothing changed.");
        }
        if (visit.getStatus() == VisitStatus.COMPLETE) {
            return new Result<>(false, null, "Visit " + visitId + " is already complete. Nothing changed.");
        }

        StaffMember staff;
        try {
            // Visit.assign only changes the visit after the roster finds someone, so a failure here changes nothing
            staff = visit.assign(roster, needed);
        } catch (NoSuchElementException e) {
            return new Result<>(false, null, "No available staff at " + needed + " level or above. "
                    + visit.getPatient().getPatientID() + " stays in the waiting list.");
        }
        if (staff == null) {
            return new Result<>(false, null, "Couldn't assign staff to visit " + visitId + ". Nothing changed.");
        }
        waitingRoom.removePatient(visit.getPatient().getPatientID());
        return new Result<>(true, staff, staff.getName() + " (" + staff.getStaffId() + ") was assigned to visit "
                + visitId + ". Their workload is now " + staff.getCaseLoad() + ".");
    }

    public Result<String> recordCare(String patientID, String treatment) {
        if (patientID == null || patientID.isBlank()
                || treatment == null || treatment.isBlank()) {
            return new Result<>(false, null, "Enter a patient ID and care action.");
        }

        Visit visit = latestVisit(patientID.trim());

        if (visit == null || visit.getStatus() != VisitStatus.ASSIGNED) {
            return new Result<>(false, null, "A visit with assigned staff is required.");
        }

        StaffMember staff = visit.getAssignedStaff();

        String timestamp = LocalDateTime.now().toString();

        roster.recordTreatment(
            visit.getPatient().getPatientID(),
            treatment.trim(),
            timestamp,
            staff.getStaffId(),
            visit.getVisitID()
        );

        return new Result<>(true, treatment.trim(),
                "Care action recorded for visit " + visit.getVisitID() + ".");
    }

    // completes the patient's visit and lowers the staff member's workload. a second try is turned away
    public Result<Visit> completeVisit(String patientID) {
        if (patientID == null || patientID.isBlank()) {
            return new Result<>(false, null, "Enter a patient ID.");
        }
        String id = patientID.trim();
        Visit visit = latestVisit(id);
        if (visit == null || visit.getStatus() == VisitStatus.WAITING) {
            return new Result<>(false, null, "Assign staff to " + id + "'s visit before completing it.");
        }
        String visitId = visit.getVisitID();
        if (visit.getStatus() == VisitStatus.COMPLETE) {
            return new Result<>(false, null, "Visit " + visitId + " is already complete. Nothing changed.");
        }
        StaffMember staff = visit.getAssignedStaff();
        if (!visit.complete(roster)) {
            return new Result<>(false, null, "Couldn't complete visit " + visitId + ". Nothing changed.");
        }
        return new Result<>(true, visit, "Visit " + visitId + " is complete. " + staff.getName()
                + "'s workload is back to " + staff.getCaseLoad() + ".");
    }

    // the patient's newest visit, or null. unlike getVisit this never opens one, so the sidebar can use it
    public Visit findVisit(String patientID) {
        return patientID == null ? null : latestVisit(patientID.trim());
    }

    // the care recorded on this patient's current visit, newest first. empty if there's no visit or no care
    // yet. it reads the shared history without popping anything
    public List<TreatmentRecord> getCare(String patientID) {
        List<TreatmentRecord> care = new ArrayList<>();
        Visit visit = patientID == null ? null : latestVisit(patientID.trim());
        if (visit == null) {
            return care;
        }
        for (TreatmentRecord record : roster.getTreatmentHistory().getRecordsNewestFirst()) {
            if (visit.getVisitID().equals(record.getVisitId())) {
                care.add(record);
            }
        }
        return care;
    }

    // the whole staff roster for the Dashboard, sorted by staff ID, including anyone off shift
    public List<StaffMember> getStaff() {
        return roster.getAllStaff();
    }

    // the newest care actions across the whole hospital, newest first, at most max of them
    public List<TreatmentRecord> getRecentCare(int max) {
        List<TreatmentRecord> all = roster.getTreatmentHistory().getRecordsNewestFirst();
        return new ArrayList<>(all.subList(0, Math.min(Math.max(max, 0), all.size())));
    }

    // every visit, oldest first. PersistenceService writes these out
    public List<Visit> getAllVisits() {
        return new ArrayList<>(visitsById.values());
    }

    // save and reload: takes back a visit that was saved last run. it keeps the saved visit ID and makes
    // sure new visits keep counting up from there, so a restart never hands out a duplicate ID
    public void restoreVisit(Visit visit) {
        if (visit == null) {
            throw new IllegalArgumentException("Can't restore a missing visit.");
        }
        String visitId = visit.getVisitID();
        if (visitsById.containsKey(visitId)) {
            throw new IllegalArgumentException("Visit " + visitId + " was already loaded.");
        }
        visitsById.put(visitId, visit);
        latestVisitByPatient.put(visit.getPatient().getPatientID(), visitId); // rows are oldest first, so the last one wins
        if (visitId.matches("V\\d+")) {
            nextVisitNumber = Math.max(nextVisitNumber, Integer.parseInt(visitId.substring(1)) + 1);
        }
    }

    private Visit openVisit(Patient patient) {
        String visitId = String.format("V%03d", nextVisitNumber++);
        Visit visit = new Visit(visitId, patient);
        visitsById.put(visitId, visit);
        latestVisitByPatient.put(patient.getPatientID(), visitId);
        return visit;
    }

    private Visit latestVisit(String patientID) {
        String visitId = latestVisitByPatient.get(patientID);
        return visitId == null ? null : visitsById.get(visitId);
    }

    private boolean isWaiting(String patientID) {
        for (Patient waiting : waitingRoom.getWaitingOrder()) {
            if (waiting.getPatientID().equals(patientID)) {
                return true;
            }
        }
        return false;
    }

    private static String describe(Visit visit) {
        if (visit.getStatus() == VisitStatus.ASSIGNED) {
            StaffMember staff = visit.getAssignedStaff();
            return "assigned to " + staff.getName() + " (" + staff.getStaffId() + ")";
        }
        return "waiting for staff";
    }
}
