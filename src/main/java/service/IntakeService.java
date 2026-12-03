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

    public Patient registerPatient(String patientID, String firstName, String lastName, int age, 
                   String chiefComplaint, int triageLevel, String currentStage, 
                   String assignedRoom, int arrivalHour, String insuranceID) {
        intakePatient = new Patient(patientID, firstName, lastName, age, chiefComplaint, triageLevel, currentStage, assignedRoom, arrivalHour, insuranceID);
        registry.addPatient(intakePatient);
        waitingRoom.addPatient(intakePatient);
        return intakePatient;
    }
}
