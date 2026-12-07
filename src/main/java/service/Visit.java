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
import service.Result;

public class Visit {
    private Patient patient;
    private VisitStatus status = VisitStatus.WAITING;
    private StaffMember assignedStaff;
    private String visitID;

    //Constructor with patient assigned to visit
    public Visit(String visitID, Patient patient) {
        this.patient = patient;
        this.visitID = visitID;
        this.status = VisitStatus.WAITING;
        this.assignedStaff = null;
    }

    //Overloaded constructor for test cases
    public Visit (String visitID, Patient patient, VisitStatus status, StaffMember assignedStaff) {
        if (visitID == null || patient == null || status == null) {
            throw new IllegalArgumentException("VisitID, patient, and status are required.");
        }

        if ((status == VisitStatus.ASSIGNED || status == VisitStatus.COMPLETE)) {
            if (assignedStaff == null) {
                throw new IllegalArgumentException("Assigned or complete visits need an assigned staff member.");
            }
        }
        
        this.visitID = visitID;
        this.patient = patient;
        this.status = status;
        this.assignedStaff = assignedStaff;
    }

    //Returns the patient assigned with the visit
    public Patient getPatient() {
        return patient;
    }

    //Returns the visitID
    public String getVisitID() {
        return visitID;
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
            return null;
        }
        Result<StaffMember> result = roster.assign(required);
        if (!result.isSuccess()) {
            return null;
        }
        assignedStaff = result.getData();
        status = VisitStatus.ASSIGNED;
        return assignedStaff;
    }

    //Completes a visit
    public boolean complete(StaffRoster roster) {
        if (status == VisitStatus.COMPLETE) {
            return false;
        }
        if (status != VisitStatus.ASSIGNED) {
            return false;
        }

        roster.release(assignedStaff);
        status = VisitStatus.COMPLETE;
        return true;
    }
}