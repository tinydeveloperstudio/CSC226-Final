package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import model.Seniority;
import model.StaffMember;
import model.TreatmentRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// reading care back out of the shared history: only the patient's own visit, newest first, nothing popped
public class VisitCareTest {
    private VisitService visits;
    private StaffRoster roster;

    @BeforeEach
    void setUp() {
        PatientRegistry registry = new PatientRegistry();
        EmergencyWaitingRoom waitingRoom = new EmergencyWaitingRoom();
        IntakeService intake = new IntakeService(registry, waitingRoom);
        intake.registerPatient("P011", "Jordan", "Vale", 30, "Sprained ankle", 2, "Waiting", "Waiting Room", 9, "");
        intake.registerPatient("P012", "Casey", "Lin", 41, "Chest pain", 1, "Waiting", "Waiting Room", 9, "");
        intake.registerPatient("P013", "Riley", "Moss", 22, "Migraine", 2, "Waiting", "Waiting Room", 10, "");
        roster = new StaffRoster(new TreatmentHistory());
        roster.addStaff(new StaffMember("S04", "Nurse Four", Seniority.NURSE));
        roster.addStaff(new StaffMember("S05", "Nurse Five", Seniority.NURSE));
        visits = new VisitService(registry, waitingRoom, roster);
        visits.assignStaff("P012", Seniority.NURSE); // S04
        visits.assignStaff("P011", Seniority.NURSE); // S05
    }

    private static List<String> names(List<TreatmentRecord> care) {
        List<String> names = new ArrayList<>();
        for (TreatmentRecord record : care) {
            names.add(record.getTreatmentName());
        }
        return names;
    }

    @Test
    void careShowsOnlyThisVisitNewestFirst() {
        assertTrue(visits.recordCare("P012", "Vitals check").isSuccess());
        assertTrue(visits.recordCare("P011", "Ice pack").isSuccess());
        assertTrue(visits.recordCare("P012", "ECG").isSuccess());

        List<TreatmentRecord> care = visits.getCare("P012");
        assertEquals(List.of("ECG", "Vitals check"), names(care));
        String visitId = visits.findVisit("P012").getVisitID();
        for (TreatmentRecord record : care) {
            assertEquals(visitId, record.getVisitId());
            assertEquals("S04", record.getPerformedBy());
            assertNotNull(record.getTimestamp());
        }
        assertEquals(List.of("Ice pack"), names(visits.getCare("P011")));
        assertTrue(visits.getCare("P013").isEmpty()); // never opened, so no visit and no care
    }

    @Test
    void readingCareDoesNotPopAnything() {
        visits.recordCare("P012", "Vitals check");
        visits.recordCare("P012", "ECG");
        visits.getCare("P012");
        visits.getCare("P012");
        assertEquals(2, roster.getTreatmentHistory().getRecordsNewestFirst().size());
        assertEquals(List.of("ECG", "Vitals check"), names(visits.getCare("P012")));
    }

    @Test
    void careStaysWithTheVisitAfterItsComplete() {
        visits.recordCare("P012", "ECG");
        assertTrue(visits.completeVisit("P012").isSuccess());
        assertEquals(List.of("ECG"), names(visits.getCare("P012")));
    }

    @Test
    void dashboardStaffListHasEveryoneSortedByIdIncludingOffShift() {
        StaffMember offShift = new StaffMember("S03", "Off Shift", Seniority.NURSE);
        offShift.setAvailable(false);
        roster.addStaff(offShift);
        List<String> ids = new ArrayList<>();
        for (StaffMember staff : visits.getStaff()) {
            ids.add(staff.getStaffId());
        }
        assertEquals(List.of("S03", "S04", "S05"), ids);
        assertEquals(1, visits.getStaff().get(1).getCaseLoad()); // S04 has P012
    }

    @Test
    void dashboardRecentCareIsHospitalWideNewestFirstAndCapped() {
        visits.recordCare("P012", "Vitals check");
        visits.recordCare("P011", "Ice pack");
        visits.recordCare("P012", "ECG");
        assertEquals(List.of("ECG", "Ice pack", "Vitals check"), names(visits.getRecentCare(5)));
        assertEquals(List.of("ECG", "Ice pack"), names(visits.getRecentCare(2)));
        assertEquals(3, roster.getTreatmentHistory().getRecordsNewestFirst().size()); // nothing popped
    }
}
