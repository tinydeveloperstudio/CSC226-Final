/**
* Author: Beck Bledsoe
* Version: 10/09/2026
* Summary: This script contains the main functionality for adding patients to the waiting room queue
*          based on triage level.
*/

package service;
import structures.LinkedQueue;
import java.util.ArrayList;
import java.util.List;
import model.Patient;

public class EmergencyWaitingRoom {
    private LinkedQueue<Patient> level1;
    private LinkedQueue<Patient> level2;
    private LinkedQueue<Patient> level3;
    private LinkedQueue<Patient> level4;

    public EmergencyWaitingRoom() {
        //Creates one empty FIFO queue for each triage level.
        level1 = new LinkedQueue<Patient>();
        level2 = new LinkedQueue<Patient>();
        level3 = new LinkedQueue<Patient>();
        level4 = new LinkedQueue<Patient>();
    }

    //Constructor for emergency waiting room with a set maxCapacity
    public EmergencyWaitingRoom(int maxCapacity) {
        level1 = new LinkedQueue<Patient>(maxCapacity);
        level2 = new LinkedQueue<Patient>(maxCapacity);
        level3 = new LinkedQueue<Patient>(maxCapacity);
        level4 = new LinkedQueue<Patient>(maxCapacity);
    }

    /**
     *Adds a patient to the FIFO lane matching their triage level.
     *
     * @return true if added; false for null patients or levels outside 1-4
     */
    public boolean addPatient(Patient patient) {
        //Validates the patient and place them in the matching lane.
        if (patient != null) {
            if (patient.getTriageLevel() == 1) {
                level1.enqueue(patient);
            }
            else if (patient.getTriageLevel() == 2) {
                level2.enqueue(patient);
            }
            else if (patient.getTriageLevel() == 3) {
                level3.enqueue(patient);
            }
            else if (patient.getTriageLevel() == 4) {
                level4.enqueue(patient);
            }
            else {
                System.out.println("Patient has a triage level outside the accepted values of 1 and 4.");
                return false;
            }
            return true;
        }
        else {
            System.out.println("Patient is null. Please ensure the patient has been created/stored correctly.");
            return false;
        }
    }

    //Adds patients to a bounded queue with a fixed size
    public boolean addPatientBounded(Patient patient) {
        //Validates the patient and place them in the matching lane.
        if (patient != null) {
            if (patient.getTriageLevel() == 1) {
                if (!level1.isFull()) {
                    level1.enqueue(patient);
                }
                else {
                    return false;
                }
            }
            else if (patient.getTriageLevel() == 2) {
                if (!level2.isFull()) {
                    level2.enqueue(patient);
                }
                else {
                    return false;
                }
            }
            else if (patient.getTriageLevel() == 3) {
                if (!level3.isFull()) {
                    level3.enqueue(patient);
                }
                else {
                    return false;
                }
            }
            else if (patient.getTriageLevel() == 4) {
                if (!level4.isFull()) {
                    level4.enqueue(patient);
                }
                else {
                    return false;
                }
            }
            else {
                System.out.println("Patient has a triage level outside the accepted values of 1 and 4.");
                return false;
            }
            return true;
        }
        else {
            System.out.println("Patient is null. Please ensure the patient has been created/stored correctly.");
            return false;
        }
    }

    /**
     * Removes the next patient, checking triage level 1 before level 2, and so on.
     */
    public Patient nextPatient() {
        //Dequeues from the first non-empty lane, or returns null if all are empty.
        Patient returnPatient;
        if (level1.peekFront() != null) {
            returnPatient = level1.peekFront();
            level1.dequeue();
            return returnPatient;
        }
        else if (level2.peekFront() != null) {
            returnPatient = level2.peekFront();
            level2.dequeue();
            return returnPatient;
        }
        else if (level3.peekFront() != null) {
            returnPatient = level3.peekFront();
            level3.dequeue();
            return returnPatient;
        }
        else if (level4.peekFront() != null) {
            returnPatient = level4.peekFront();
            level4.dequeue();
            return returnPatient;
        }
        else {
            return null;
        }
    }

    public boolean isEmpty() {
        //Returns true only when all four lanes are empty.
        if (size() == 0) {
            return true;
        }
        else {
            return false;
        }
    }

    public int size() {
        //Returns the total number of patients across all four lanes.
        int totalSize = level1.size() + level2.size() + level3.size() + level4.size();
        return totalSize;
    }

    /**
     * Takes one patient out of their lane, for example when they get assigned staff,
     * and keeps everyone else in the same FIFO order.
     *
     * @return true if they were waiting and got removed; false if they weren't waiting
     */
    public boolean removePatient(String patientID) {
        if (patientID == null) {
            return false;
        }
        List<LinkedQueue<Patient>> lanes = List.of(level1, level2, level3, level4);
        for (LinkedQueue<Patient> lane : lanes) {
            if (removeFromLane(lane, patientID)) {
                return true;
            }
        }
        return false;
    }

    //Cycles through one lane once: everyone goes back in the same order except the patient being removed. O(n)
    private boolean removeFromLane(LinkedQueue<Patient> lane, String patientID) {
        int count = lane.size();
        boolean removed = false;
        for (int i = 0; i < count; i++) {
            Patient patient = lane.dequeue();
            if (!removed && patient.getPatientID().equals(patientID)) {
                removed = true;
            } else {
                lane.enqueue(patient);
            }
        }
        return removed;
    }

    public List<Patient> getWaitingOrder() {
        List<Patient> waitingOrder = new ArrayList<>();

        waitingOrder.addAll(level1.toList());
        waitingOrder.addAll(level2.toList());
        waitingOrder.addAll(level3.toList());
        waitingOrder.addAll(level4.toList());
        
        return waitingOrder;
    }
}
