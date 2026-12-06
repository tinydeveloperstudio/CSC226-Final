/**
 * Author: Beck Bledsoe
 * Version: 12/05/2026
 * 
 * Summary: The Visit class handles the backend of patient visits.
 */

package service;

import model.Patient;
import model.StaffMember;
import model.Seniority;

public class Visit {
    private Patient patient;
    private VisitStatus status = VisitStatus.WAITING;
    private StaffMember assignedStaff;

    //Constructor with patient assigned to visit
    public Visit(Patient patient) {
        this.patient = patient;
    }

    //Overloaded constructor for test cases
    public Visit (Patient patient, VisitStatus status) {
        this.patient = patient;
        this.status = status;
    }

    //Returns the patient assigned with the visit
    public Patient getPatient() {
        return patient;
    }
    
    //Returns the status of the patient in the visit
    public VisitStatus getStatus() {
        return status;
    }

    //Returns the staff with the visit
    public StaffMember getAssignedStaff() {
        return assignedStaff;
    }

    //Assigns staff to a visit
    public StaffMember assign(StaffRoster roster, Seniority required) {
        if (status == VisitStatus.ASSIGNED) {
            return null;
        }
        if (status != VisitStatus.WAITING) {
            System.out.println("Cannot assign a visit to a patient that is not waiting.");
            return null;
        }

        StaffMember staff = roster.assign(required);
        assignedStaff = staff;
        status = VisitStatus.ASSIGNED;
        return assignedStaff;
    }

    //Completes a visit
    public boolean complete(StaffRoster roster) {
        if (status == VisitStatus.COMPLETE) {
            return false;
        }
        if (status != VisitStatus.ASSIGNED) {
            System.out.println("Cannot complete a visit that has not been assigned.");
            return false;
        }

        roster.release(assignedStaff);
        status = VisitStatus.COMPLETE;
        return true;
    }
}