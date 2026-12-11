// imports (other files)
import model.Patient;
import persistence.PatientCsvLoader;
import persistence.StaffCsvLoader;
import persistence.PersistenceService;
import service.EmergencyWaitingRoom;
import service.IntakeService;
import service.LayoutService;
import service.PatientRegistry;
import service.Result;
import service.StaffRoster;
import service.VisitService;
import ui.MainWindow;
import structures.Graph;
import service.TreatmentHistory;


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
        // one staff roster and one visit service for the whole app. staff loading (Eliseo's part)
        // fills this roster from data/staff.csv instead of making a second one
        TreatmentHistory history = new TreatmentHistory();
        StaffRoster roster = new StaffRoster(history);
        StaffCsvLoader staffLoader = new StaffCsvLoader();
        Result<Integer> staffResult = staffLoader.load(StaffCsvLoader.DEFAULT_PATH, roster);
        System.out.println(staffResult.getMessage());
        VisitService visitService = new VisitService(registry, waitingRoom, roster);

        // loads the fictional sample patients. until waiting_lanes.csv exists, every one of them
        // starts in the waiting room in file order
        PatientCsvLoader loader = new PatientCsvLoader();
        // saved state from the last run if there is one, otherwise the sample patients
        PersistenceService persistence = new PersistenceService(PersistenceService.DEFAULT_STATE_DIR, registry);
        String patientsPath = persistence.patientsPathToLoad(PATIENTS_PATH);
        Result<List<Patient>> loaded = loader.load(patientsPath);
        final String status;
        if (loaded.isSuccess()) {
            for (Patient patient : loaded.getData()) {
                registry.addPatient(patient);
                waitingRoom.addPatient(patient);
            }
            // mentions skipped rows if there were any
            String skipped = loader.getSkippedRows() == 0 ? ""
                    : " (" + loader.getSkippedRows() + " bad rows skipped, see the console)";
            status = "Loaded " + loaded.getData().size() + " patients from " + patientsPath + skipped;
        } else {
            status = loaded.getMessage(); // for example when the file is missing
        }

        // creates a new MainWindow and sets its status message, then makes it visible
        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow(intakeService, registry, waitingRoom, layoutService, MAP_PATH, persistence,
                    visitService);
            window.setStatus(status, loaded.isSuccess());
            window.setVisible(true);
        });
    }

}
