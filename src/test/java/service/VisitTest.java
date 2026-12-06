/**
 * Author: Beck Bledsoe
 * Version: 12/05/2026
 * 
 * Summary: The VisitTest class handles test cases for visits including attempting to
 *          assign a visit to one already assigned, already completed, and returns correct staff
 *          values once assigned.
 */

package service;

import model.Patient;
import model.StaffMember;
import model.Seniority;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;
import java.lang.IllegalArgumentException;

class VisitTest {
    private StaffRoster roster;
    private StaffMember attending, resident, nurse, tech;
    private Patient patient;
    private Visit visit;

    @BeforeEach
    void SetUp() {
        roster = new StaffRoster();
        attending = new StaffMember("S01", "Attending", Seniority.ATTENDING);
        resident = new StaffMember("S02", "Resident", Seniority.RESIDENT);
        nurse = new StaffMember("S03", "Nurse1", Seniority.NURSE);
        tech = new StaffMember("S04", "Tech", Seniority.TECH);
        for (StaffMember m : new StaffMember[]{attending, resident, nurse, tech}) {
            roster.addStaff(m);
        }
        patient = new Patient("P002", "John", "Smith", 9, "Broken Arm", 1, "Waiting", "R1002", 13, "INS4001");
        visit = new Visit("V001", patient);
    }

    //Tests that the visit can only be assigned once and returns correctly when completed
    @Test
    void VisitCanOnlyBeAssignedOnceAndCanBeCompleted() {
        assertSame(VisitStatus.WAITING, visit.getStatus());
        assertSame(nurse, visit.assign(roster, Seniority.NURSE));
        assertSame("V001", visit.getVisitID()); 
        assertEquals(1, nurse.getCaseLoad());
        assertNull(visit.assign(roster, Seniority.NURSE));
        assertTrue(visit.complete(roster));
        assertEquals(0, nurse.getCaseLoad());
    }

    //Tests that the visit cannot be assigned to someone not waiting
    @Test
    void VisitCannotBeAssignedToPatientNotWaiting() {
        visit = new Visit("V002", patient, VisitStatus.ASSIGNED, nurse);
        assertSame(VisitStatus.ASSIGNED, visit.getStatus());
        assertSame(nurse, visit.getAssignedStaff());
        assertSame("V002", visit.getVisitID());
        assertNull(visit.assign(roster, Seniority.TECH));
    }

    //Tests that null values throw an exception, and null staff member values with assigned or complete visits, throws an exception
    @Test
    void NullValuesThrowException() {
        assertThrows(IllegalArgumentException.class, () -> new Visit("V003", patient, VisitStatus.ASSIGNED, null));
        assertThrows(IllegalArgumentException.class, () -> new Visit("V004", patient, VisitStatus.COMPLETE, null));
        assertThrows(IllegalArgumentException.class, () -> new Visit(null, patient, VisitStatus.ASSIGNED, tech));
        assertThrows(IllegalArgumentException.class, () -> new Visit("V005", null, VisitStatus.COMPLETE, attending));
        assertThrows(IllegalArgumentException.class, () -> new Visit("V006", patient, VisitStatus.ASSIGNED, null));
        assertThrows(IllegalArgumentException.class, () -> new Visit("V007", patient, null, resident));
    }

    //Tests that the visit cannot be completed if the patient is still waiting
    @Test
    void VisitCannotBeCompletedIfPatientIsWaiting() {
        assertFalse(visit.complete(roster));
    }

    //Tests that a completed visit cannot be completed again
    @Test
    void VisitCannotBeCompletedIfAlreadyCompleted() {
        assertSame(attending, visit.assign(roster, Seniority.ATTENDING));
        assertTrue(visit.complete(roster));
        assertFalse(visit.complete(roster));
    }
}
