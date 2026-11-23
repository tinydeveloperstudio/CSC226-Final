package main.java;

// imports (other files)
import model.Patient;
import persistence.PatientCsvLoader;
import service.EmergencyWaitingRoom;
import service.IntakeService;
import service.LayoutService;
import service.PatientRegistry;
import service.Result;
import ui.MainWindow;
import structures.Graph;


// imports (dependencies)
import java.util.List;
import javax.swing.SwingUtilities;
import com.formdev.flatlaf.FlatLightLaf;

public class App {
    static final String PATIENTS_PATH = PatientCsvLoader.DEFAULT_PATH; // data/patients.csv
    static final String MAP_PATH = "data/hospital_map.csv";

    public static void main(String[] args) {
        FlatLightLaf.setup(); // flatLaf look, adopted in our research log. Delete this line for plain Swing.

        // create services PatientRegistry, EmergencyWaitingRoom, IntakeService(registry, waitingRoom), and LayoutService
        PatientRegistry registry = new PatientRegistry();
        EmergencyWaitingRoom waitingRoom = new EmergencyWaitingRoom();
        IntakeService intakeService = new IntakeService(registry, waitingRoom);
        LayoutService layoutService = new LayoutService(new Graph());

        // loads the fictional sample patients. until waiting_lanes.csv exists, every one of them
        // starts in the waiting room in file order
        PatientCsvLoader loader = new PatientCsvLoader();
        Result<List<Patient>> loaded = loader.load(PATIENTS_PATH);
        final String status;
        if (loaded.isSuccess()) {
            for (Patient patient : loaded.getData()) {
                registry.addPatient(patient);
                waitingRoom.addPatient(patient);
            }
            // mentions skipped rows if there were any
            String skipped = loader.getSkippedRows() == 0 ? ""
                    : " (" + loader.getSkippedRows() + " bad rows skipped, see the console)";
            status = "Loaded " + loaded.getData().size() + " patients from " + PATIENTS_PATH + skipped;
        } else {
            status = loaded.getMessage(); // for example when the file is missing
        }

        // creates a new MainWindow and sets its status message, then makes it visible
        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow(intakeService, registry, waitingRoom, layoutService, MAP_PATH);
            window.setStatus(status, loaded.isSuccess());
            window.setVisible(true);
        });
    }

}
