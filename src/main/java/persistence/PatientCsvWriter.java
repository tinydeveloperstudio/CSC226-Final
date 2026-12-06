package persistence;

// imports (other files)
import model.Patient;
import service.Result;

// imports (dependencies)
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

// writes patients to a CSV that PatientCsvLoader can read back. it uses the same header and the same
// 9 columns, and keeps the patients in the order it's given, so a save followed by a load brings back
// the same patients in the same order. that order is what keeps FIFO inside each triage lane.
public class PatientCsvWriter {
    public static final String HEADER =
            "patientID,name,age,chiefComplaint,triageLevel,currentStage,assignedRoom,arrivalHour,insuranceID";

    // saves every patient in the array, skipping the empty slots the registry keeps at the end
    public Result<Integer> save(Patient[] patients, String path) {
        Path target = Path.of(path);
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        int count = 0;
        for (Patient patient : patients) {
            if (patient == null) {
                continue;
            }
            lines.add(CsvUtil.joinLine(toFields(patient)));
            count++;
        }

        try {
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            // write a temp file first and then swap it in, so a crash mid-save never leaves half a file
            Path temp = target.resolveSibling(target.getFileName() + ".tmp");
            Files.write(temp, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            return new Result<>(false, null, "Couldn't save patients to " + path + ": " + e.getMessage());
        }
        return new Result<>(true, count, "Saved " + count + " patients to " + path);
    }

    // one patient as the 9 columns the loader expects. the loader splits the name at the last space,
    // so "Mary Ann Smith" comes back as first name "Mary Ann" and last name "Smith"
    private static List<String> toFields(Patient patient) {
        List<String> fields = new ArrayList<>();
        fields.add(patient.getPatientID());
        fields.add(patient.getFirstName() + " " + patient.getLastName());
        fields.add(String.valueOf(patient.getAge()));
        fields.add(patient.getChiefComplaint());
        fields.add(String.valueOf(patient.getTriageLevel()));
        fields.add(orBlank(patient.getCurrentStage()));
        fields.add(orBlank(patient.getAssignedRoom()));
        fields.add(String.valueOf(patient.getArrivalHour()));
        fields.add(orBlank(patient.getInsuranceID()));
        return fields;
    }

    private static String orBlank(String value) {
        return value == null ? "" : value;
    }
}
