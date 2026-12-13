// imports (other files)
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
        // one staff roster and one visit service for the whole app
        TreatmentHistory history = new TreatmentHistory();
        StaffRoster roster = new StaffRoster(history);
        VisitService visitService = new VisitService(registry, waitingRoom, roster);

        // rebuilds staff, patients, visits, workloads, and the waiting lanes. it reads data/state/ when there's
        // a saved run, otherwise the sample files in data/. the tests run this same method on brand-new objects
        PersistenceService persistence = new PersistenceService(PersistenceService.DEFAULT_STATE_DIR, registry,
                waitingRoom, roster, visitService);
        Result<String> loaded = persistence.loadAll(PATIENTS_PATH, StaffCsvLoader.DEFAULT_PATH);
        final String status = loaded.getMessage();
        System.out.println(status);

        // creates a new MainWindow and sets its status message, then makes it visible
        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow(intakeService, registry, waitingRoom, layoutService, MAP_PATH, persistence,
                    visitService);
            window.setStatus(status, loaded.isSuccess());
            window.setVisible(true);
        });
    }

}
