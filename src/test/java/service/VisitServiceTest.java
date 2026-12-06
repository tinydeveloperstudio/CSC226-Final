package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import model.Patient;
import model.Seniority;
import model.StaffMember;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// VisitService with the demo data from our plan: P011 (triage 2), P012 (triage 1), P013 (triage 2),
// and a roster where S04 is the right pick for a NURSE-level need
public class VisitServiceTest {
    private PatientRegistry registry;
    private EmergencyWaitingRoom waitingRoom;
    private StaffRoster roster;
    private VisitService visits;
    private StaffMember s02;
    private StaffMember s04;
    private StaffMember s05;

    @BeforeEach
    void setUp() {
        registry = new PatientRegistry();
        waitingRoom = new EmergencyWaitingRoom();
        IntakeService intake = new IntakeService(registry, waitingRoom);
        intake.registerPatient("P011", "Jordan", "Vale", 30, "Sprained ankle", 2, "Waiting", "Waiting Room", 9, "");
        intake.registerPatient("P012", "Casey", "Lin", 41, "Chest pain", 1, "Waiting", "Waiting Room", 9, "");
        intake.registerPatient("P013", "Riley", "Moss", 22, "Migraine", 2, "Waiting", "Waiting Room", 10, "");

        roster = new StaffRoster();
        s02 = new StaffMember("S02", "Nurse Busy", Seniority.NURSE);
        s02.setCaseLoad(1); // already has a patient, so they shouldn't be picked
        s04 = new StaffMember("S04", "Nurse Four", Seniority.NURSE);
        s05 = new StaffMember("S05", "Nurse Five", Seniority.NURSE);
        roster.addStaff(new StaffMember("S01", "Tech One", Seniority.TECH)); // below NURSE, doesn't qualify
        roster.addStaff(s02);
        roster.addStaff(new StaffMember("S03", "Resident Three", Seniority.RESIDENT)); // more senior than needed
        roster.addStaff(s04);
        roster.addStaff(s05); // ties S04 on everything but ID
        visits = new VisitService(registry, waitingRoom, roster);
    }

    private List<String> waitingIds() {
        List<String> ids = new ArrayList<>();
        for (Patient patient : waitingRoom.getWaitingOrder()) {
            ids.add(patient.getPatientID());
        }
        return ids;
    }

    @Test
    void lookingUpAWaitingPatientOpensOneVisit() {
        Result<Visit> first = visits.getVisit("P012");
        assertTrue(first.isSuccess(), first.getMessage());
        assertEquals(VisitStatus.WAITING, first.getData().getStatus());
        assertEquals("V001", first.getData().getVisitID());
        // looking it up again gives back the same visit instead of a second one
        assertEquals("V001", visits.getVisit("P012").getData().getVisitID());
        assertNotEquals("V001", visits.getVisit("P011").getData().getVisitID());
    }

    @Test
    void assignPicksS04AndTakesThePatientOffTheWaitingList() {
        Result<StaffMember> assigned = visits.assignStaff("P012", Seniority.NURSE);
        assertTrue(assigned.isSuccess(), assigned.getMessage());
        assertEquals("S04", assigned.getData().getStaffId());
        assertEquals(1, s04.getCaseLoad());
        assertEquals(VisitStatus.ASSIGNED, visits.getVisit("P012").getData().getStatus());
        assertEquals(List.of("P011", "P013"), waitingIds()); // P012 is gone and lane 2 keeps its FIFO order
    }

    @Test
    void completingTwiceLowersWorkloadOnlyOnce() {
        visits.assignStaff("P012", Seniority.NURSE);
        Result<Visit> done = visits.completeVisit("P012");
        assertTrue(done.isSuccess(), done.getMessage());
        assertEquals(VisitStatus.COMPLETE, done.getData().getStatus());
        assertEquals(0, s04.getCaseLoad());

        Result<Visit> again = visits.completeVisit("P012");
        assertFalse(again.isSuccess());
        assertTrue(again.getMessage().contains("already complete"), again.getMessage());
        assertEquals(0, s04.getCaseLoad());
    }

    @Test
    void assigningTwiceIsTurnedAway() {
        visits.assignStaff("P012", Seniority.NURSE);
        Result<StaffMember> again = visits.assignStaff("P012", Seniority.NURSE);
        assertFalse(again.isSuccess());
        assertTrue(again.getMessage().contains("already has"), again.getMessage());
        assertEquals(1, s04.getCaseLoad());
        assertEquals(0, s05.getCaseLoad());
    }

    @Test
    void noAvailableStaffLeavesEverythingAsItWas() {
        StaffRoster techsOnly = new StaffRoster();
        StaffMember tech = new StaffMember("S09", "Tech Nine", Seniority.TECH);
        techsOnly.addStaff(tech);
        VisitService shortStaffed = new VisitService(registry, waitingRoom, techsOnly);

        Result<StaffMember> result = shortStaffed.assignStaff("P012", Seniority.NURSE);
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("No available staff"), result.getMessage());
        assertEquals(VisitStatus.WAITING, shortStaffed.getVisit("P012").getData().getStatus());
        assertEquals(List.of("P012", "P011", "P013"), waitingIds());
        assertEquals(0, tech.getCaseLoad());
    }

    @Test
    void completingBeforeAssigningIsTurnedAway() {
        visits.getVisit("P012");
        Result<Visit> result = visits.completeVisit("P012");
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Assign staff"), result.getMessage());
    }

    @Test
    void unknownPatientNamesTheId() {
        Result<Visit> result = visits.getVisit("P999");
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("P999"), result.getMessage());
    }

    @Test
    void completedVisitStillShowsUpAfterThePatientLeaves() {
        visits.assignStaff("P012", Seniority.NURSE);
        visits.completeVisit("P012");
        Result<Visit> shown = visits.getVisit("P012");
        assertTrue(shown.isSuccess(), shown.getMessage());
        assertEquals(VisitStatus.COMPLETE, shown.getData().getStatus());
        assertEquals(1, visits.getAllVisits().size());
    }

    @Test
    void findVisitNeverOpensOne() {
        assertEquals(null, visits.findVisit("P012")); // looking from the sidebar doesn't create a visit
        assertTrue(visits.getAllVisits().isEmpty());
        visits.getVisit("P012");
        assertEquals("V001", visits.findVisit("P012").getVisitID());
    }

    @Test
    void removePatientKeepsTheRestOfTheLaneInOrder() {
        assertTrue(waitingRoom.removePatient("P011"));
        assertEquals(List.of("P012", "P013"), waitingIds());
        assertFalse(waitingRoom.removePatient("P011")); // already gone
        assertFalse(waitingRoom.removePatient("P404"));
    }
}
