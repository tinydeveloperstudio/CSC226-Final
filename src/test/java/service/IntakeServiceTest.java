package service;

import org.junit.jupiter.api.Test;
import model.Patient;

import static org.junit.jupiter.api.Assertions.*;

class IntakeServiceTest {
    
    //Tests IntakeService and its required string checks
    @Test
    void PatientWithEmptyOrNullFieldsReturnFalse() {
        IntakeService intake = new IntakeService();

        Result<Patient> noIDResult = intake.registerPatient("", "John", "Smith", 9, "Chest Pain", 1, "Waiting", "R1002", 13, "INS4001");
        Result<Patient> noFirstResult = intake.registerPatient("P002", " ", "Smith", 9, "Chest Pain", 1, "Waiting", "R1002", 13, "INS4001");
        Result<Patient> noLastResult = intake.registerPatient("P002", "John", "  ", 9, "Chest Pain", 1, "Waiting", "R1002", 13, "INS4001");
        Result<Patient> noComplaintResult = intake.registerPatient("P002", "John", "Smith", 9, "   ", 1, "Waiting", "R1002", 13, "INS4001");
        Result<Patient> nullIDResult = intake.registerPatient(null, "John", "Smith", 9, "Chest Pain", 1, "Waiting", "R1002", 13, "INS4001");
        Result<Patient> nullFirstResult = intake.registerPatient("P002", null, "Smith", 9, "Chest Pain", 1, "Waiting", "R1002", 13, "INS4001");
        Result<Patient> nullLastResult = intake.registerPatient("P002", "John", null, 9, "Chest Pain", 1, "Waiting", "R1002", 13, "INS4001");
        Result<Patient> nullComplaintResult = intake.registerPatient("P002", "John", "Smith", 9, null, 1, "Waiting", "R1002", 13, "INS4001");

        assertFalse(noIDResult.isSuccess());
        assertFalse(noFirstResult.isSuccess());
        assertFalse(noLastResult.isSuccess());
        assertFalse(noComplaintResult.isSuccess());
        assertFalse(nullIDResult.isSuccess());
        assertFalse(nullFirstResult.isSuccess());
        assertFalse(nullLastResult.isSuccess());
        assertFalse(nullComplaintResult.isSuccess());
    }


    //Tests IntakeService and its age checks
    @Test
    void PatientWithIncorrectAgeFieldReturnsFalse() {
        IntakeService intake = new IntakeService();

        Result<Patient> negativeAge = intake.registerPatient("P002", "John", "Smith", -10, "Chest Pain", 1, "Waiting", "R1002", 13, "INS4001");
        Result<Patient> ageAbove125 = intake.registerPatient("P002", "John", "Smith", 200, "Chest Pain", 1, "Waiting", "R1002", 13, "INS4001");
    
        assertFalse(negativeAge.isSuccess());
        assertFalse(ageAbove125.isSuccess());
    }

    //Tests that patient with time outside 24 hours returns false
    @Test
    void PatientWithIncorrectTimeReturnsFalse() {
        IntakeService intake = new IntakeService();

        Result<Patient> wrongTime = intake.registerPatient("P002", "John", "Smith", 10, "Chest Pain", 1, "Waiting", "R1002", 60, "INS4001");
    
        assertFalse(wrongTime.isSuccess());
    }

    //Tests that patient with wrong triage level returns false
    @Test
    void PatientWithIncorrectTriageReturnsFalse() {
        IntakeService intake = new IntakeService();

        Result<Patient> wrongTriage = intake.registerPatient("P002", "John", "Smith", 10, "Chest Pain", 10, "Waiting", "R1002", 10, "INS4001");

        assertFalse(wrongTriage.isSuccess());
    }

    //Tests that patient with duplicate ID returns false
    @Test
    void PatientWithDuplicateIDReturnsFalse() {
        IntakeService intake = new IntakeService();

        Result<Patient> firstPatient = intake.registerPatient("P001", "Candy", "Smith", 37, "Headache", 3, "Waiting", "R1003", 14, "INS4001");
        Result<Patient> duplicatePatient = intake.registerPatient("P001", "Candy", "Smith", 37, "Headache", 3, "Waiting", "R1003", 14, "INS4001");

        assertTrue(firstPatient.isSuccess());
        assertFalse(duplicatePatient.isSuccess());
    }
}