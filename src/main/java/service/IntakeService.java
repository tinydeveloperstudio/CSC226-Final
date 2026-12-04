/**
 * Author: Beck Bledsoe
 * Version: 11/23/2026
 * 
 */

package service;

import model.Patient;

/**
 * Summary: This class contains the main functionality for entering patients into the intake.
 *          It registers a patient in the in the PatientRegistry and returns that patient.
 * IntakeService
 */
public class IntakeService {
    PatientRegistry registry;
    Patient intakePatient;
    EmergencyWaitingRoom waitingRoom;

    public IntakeService() {
        registry = new PatientRegistry();
        waitingRoom = new EmergencyWaitingRoom();
    }

    public IntakeService(PatientRegistry existingRegistry) {
        registry = existingRegistry;
        waitingRoom = new EmergencyWaitingRoom();
    }
   
    public IntakeService(PatientRegistry existingRegistry, EmergencyWaitingRoom existingWaitingRoom) {
        registry = existingRegistry;
        waitingRoom = existingWaitingRoom;
    }

    public Result<Patient> registerPatient(String patientID, String firstName, String lastName, int age, 
                   String chiefComplaint, int triageLevel, String currentStage, 
                   String assignedRoom, int arrivalHour, String insuranceID) {

        //Checks for null or empty patient ids, names, or complaints and rejects
        if (patientID == null || patientID.trim().isEmpty() || firstName == null || firstName.trim().isEmpty() || lastName == null 
            || lastName.trim().isEmpty() || chiefComplaint ==null || chiefComplaint.trim().isEmpty()) {
            return new Result<>(false, null, "Fill in required PatientID, First Name, Last Name, and Complaint.");
        }

        //Checks for ages that are not acceptable: negative or above 125 (oldest ever recorded person was 122)
        if (age < 0 || age > 125) {
            return new Result<>(false, null, "Age Cannot Be Below 0 Or Above 125.");
        }

        //Checks for arrival times outside of the acceptable 24 hour timeframe
        if (arrivalHour < 0 || arrivalHour > 24) {
            return new Result<>(false, null, "Arrival Hour Cannot Be Below 0 Or Above 24.");
        }

        //Checks for a triage level outside of 1-4 and rejects those cases
        if (triageLevel < 1 || triageLevel > 4) {
            return new Result<>(false, null, "Triage Level Cannot Be Outside 1-4.");
        }

        //Checks for duplicate patientIDs and rejects duplicates
        if (registry.getPatientByID(patientID) != null) {
            return new Result<>(false, null, "Patient by ID " + patientID.trim() + " is already in the registry.");
        }

        intakePatient = new Patient(patientID, firstName, lastName, age, chiefComplaint, triageLevel, currentStage, assignedRoom, arrivalHour, insuranceID);
        
        //Checks for if the patient cannot be added to the waiting room and rejects registration if so
        if (!waitingRoom.addPatient(intakePatient)) {
            return new Result<>(false, null, "Patient by ID " + patientID.trim() + " could not be added to the waiting room.");
        }
        
        registry.addPatient(intakePatient);
        return new Result<>(true, intakePatient, "Patient registered successfully.");
    }
}
