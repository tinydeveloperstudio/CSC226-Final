package persistence;

// imports (other files)
import service.PatientRegistry;
import service.Result;

// imports (dependencies)
import java.nio.file.Files;
import java.nio.file.Path;

// saves hospital state so a restart brings it back. the sample files in data/ never get overwritten:
// saved state goes in its own folder (data/state/, which git ignores), and startup reads from there when
// it exists, otherwise from the sample file. deleting data/state/ resets the app to the sample data.
// part 1 saves patients. visits, staff, and care history get added here once the Visit class is merged.
public class PersistenceService {
    public static final String DEFAULT_STATE_DIR = "data/state";

    private final String stateDir;
    private final PatientRegistry registry;
    private final PatientCsvWriter patientWriter = new PatientCsvWriter();

    // tests pass a temp folder here so they never touch the real data/ folder
    public PersistenceService(String stateDir, PatientRegistry registry) {
        this.stateDir = stateDir;
        this.registry = registry;
    }

    // where saved patients live
    public String patientsFile() {
        return Path.of(stateDir, "patients.csv").toString();
    }

    // where startup should read patients from: the saved state if there is one, else the sample data
    public String patientsPathToLoad(String samplePath) {
        return Files.exists(Path.of(patientsFile())) ? patientsFile() : samplePath;
    }

    // saves everything we track so far. the app calls this after every change that works
    public Result<Integer> saveAll() {
        return patientWriter.save(registry.getPatientRegistry(), patientsFile());
    }
}
