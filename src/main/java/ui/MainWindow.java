package ui;

// imports (other files)
import model.Patient;
import service.EmergencyWaitingRoom;
import service.IntakeService;
import service.LayoutService;
import service.PatientRegistry;
import persistence.PersistenceService;
import service.Result;
import service.VisitService;

// imports (dependencies)
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

// main window laid out like our wireframes. top bar has the app name, the four tabs, and find patient by ID.
// sidebar is on the left and the status bar is on the bottom.
// the tabs are toggle buttons that switch a CardLayout (not a JTabbedPane) so the top bar and sidebar
// stay in place on every screen like the wireframes
public class MainWindow extends JFrame {
    // services the screens use
    private final IntakeService intakeService;      // patient tab
    private final PersistenceService persistence;  // saves state after every change that works
    private final PatientRegistry registry;          // find patient by ID
    private final EmergencyWaitingRoom waitingRoom;  // dashboard, patient tab, and the waiting count
    private final LayoutService layoutService;      // navigation tab
    private final VisitService visitService;        // visit tab
    private final String layoutPath;

    // screen switching and the parts of the window that change
    private final CardLayout screens = new CardLayout();
    private final JPanel screenArea = new JPanel(screens);
    private final ButtonGroup tabGroup = new ButtonGroup();
    private final JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final SelectedPatientPanel selectedPatient = new SelectedPatientPanel(); // the sidebar on the left
    private final JTextField findField = new JTextField(14);
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel countsLabel = new JLabel(" ");
    private VisitPanel visitPanel; // set once in the constructor, used by Open visit on the sidebar and dashboard

    public MainWindow(IntakeService intakeService, PatientRegistry registry, EmergencyWaitingRoom waitingRoom,
                      LayoutService layoutService, String layoutPath, PersistenceService persistence,
                      VisitService visitService) {
        super("Hospital Operations and Navigation");
        this.intakeService = intakeService;
        this.persistence = persistence;
        this.registry = registry;
        this.waitingRoom = waitingRoom;
        this.layoutService = layoutService;
        this.layoutPath = layoutPath;
        this.visitService = visitService;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // closing the window quits the app

        // the dashboard. clicking a patient there shows them in the sidebar, and Open visit on the next
        // patient card jumps to their visit on the Visit tab
        DashboardPanel dashboard = new DashboardPanel(waitingRoom, visitService, this::showInSidebar, this::openVisitFor);

        // the patient tab. after a new patient gets saved, the dashboard refreshes,
        // the sidebar shows them (like the wireframe says), and the waiting count updates
        PatientPanel patientPanel = new PatientPanel(intakeService, registry, waitingRoom, patient -> {
            dashboard.refresh();
            showInSidebar(patient);
            updateCounts();
            saveState();
        });

        // the visit tab. after an assign or complete works, the dashboard and counts refresh and it saves
        VisitPanel visitPanel = new VisitPanel(visitService, () -> {
            dashboard.refresh();
            updateCounts();
            if (selectedPatient.getShownPatient() != null) {
                showInSidebar(selectedPatient.getShownPatient()); // the sidebar shows the new status and staff
            }
            saveState();
        });
        // Open visit in the sidebar jumps to the Visit tab with that patient's visit
        this.visitPanel = visitPanel;
        selectedPatient.setOnOpenVisit(this::openVisitFor);

        // adds the four screens as tabs
        addScreen("Dashboard", dashboard);
        addScreen("Patient", patientPanel);
        addScreen("Visit", visitPanel);
        addScreen("Navigation", new NavigationPanel(layoutService, layoutPath));
        showScreen("Dashboard");

        // puts the sidebar and the screens side by side
        JPanel body = new JPanel(new BorderLayout());
        body.add(selectedPatient, BorderLayout.WEST);
        body.add(screenArea, BorderLayout.CENTER);

        // adds the top bar, the middle, and the status bar to the window
        add(buildTopBar(), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
        updateCounts();

        // window size, then centers it on the screen
        setMinimumSize(new Dimension(1100, 640));
        setSize(1280, 760);
        setLocationRelativeTo(null);
    }

    // shows a patient in the sidebar, with their visit's status and staff if they have a visit
    private void showInSidebar(Patient patient) {
        selectedPatient.showPatient(patient);
        selectedPatient.showVisit(visitService.findVisit(patient.getPatientID()));
        selectedPatient.showCare(visitService.getCare(patient.getPatientID()));
    }

    // switches to a screen by its tab name (like "Patient") and highlights that tab
    public void showScreen(String name) {
        screens.show(screenArea, name);
        for (Component c : tabRow.getComponents()) {
            if (c instanceof JToggleButton && name.equals(((JToggleButton) c).getText())) {
                ((JToggleButton) c).setSelected(true);
            }
        }
    }

    // shows a message on the left of the status bar. turns red when something went wrong
    // saves right after every change that works, so closing (or crashing) never loses anything.
    // a failed save only shows a red status, since the patient is still registered for this run
    private void saveState() {
        Result<Integer> saved = persistence.saveAll();
        if (!saved.isSuccess()) {
            setStatus(saved.getMessage(), false);
        }
    }

    public void setStatus(String message, boolean ok) {
        statusLabel.setForeground(ok ? UIManager.getColor("Label.foreground") : UiKit.ERROR);
        statusLabel.setText(message);
    }

    // adds one tab button to the top bar and the screen it shows
    private void addScreen(String name, JPanel screen) {
        JToggleButton tab = new JToggleButton(name);
        tab.setName("tab-" + name);
        tab.putClientProperty("JButton.buttonType", "tab"); // FlatLaf draws this as an underlined tab
        tab.setFocusable(false);
        tab.addActionListener(e -> screens.show(screenArea, name));
        tabGroup.add(tab); // only one tab can be selected at a time
        tabRow.add(tab);
        screenArea.add(screen, name);
    }

    // builds the top bar (logo, app name, tabs on the left, find box on the right)
    // shows the patient in the sidebar and jumps to their visit on the Visit tab
    private void openVisitFor(Patient patient) {
        showInSidebar(patient);
        visitPanel.showVisit(patient.getPatientID());
        showScreen("Visit");
    }

    private JPanel buildTopBar() {
        // app name and the red cross logo
        JLabel appName = new JLabel("Hospital Operations");
        appName.setFont(appName.getFont().deriveFont(Font.BOLD, 14f));
        JLabel cross = new JLabel("+", SwingConstants.CENTER);
        cross.setOpaque(true);
        cross.setBackground(new Color(0xD32F2F));
        cross.setForeground(Color.WHITE);
        cross.setFont(cross.getFont().deriveFont(Font.BOLD, 15f));
        cross.setPreferredSize(new Dimension(20, 20));

        // left side: logo, name, then the tabs
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(cross);
        left.add(appName);
        left.add(Box.createHorizontalStrut(24));
        tabRow.setOpaque(false);
        left.add(tabRow);

        // right side: find patient by ID box and button
        findField.setName("findField");
        findField.putClientProperty("JTextField.placeholderText", "Find patient by ID"); // FlatLaf hint text
        JButton findButton = new JButton("Find");
        findButton.setName("findButton");
        findButton.addActionListener(e -> findPatient());
        findField.addActionListener(e -> findPatient()); // pressing Enter works too

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(findField);
        right.add(findButton);

        // white bar with a thin line under it
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // builds the status bar (message and waiting count on the left, today's date on the right)
    private JPanel buildStatusBar() {
        statusLabel.setName("statusLabel");
        countsLabel.setForeground(UiKit.MUTED);
        JLabel date = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")));
        date.setForeground(UiKit.MUTED);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);
        left.add(statusLabel);
        left.add(countsLabel);

        // white bar with a thin line above it
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiKit.BORDER),
                BorderFactory.createEmptyBorder(5, 0, 5, 12)));
        bar.add(left, BorderLayout.WEST);
        bar.add(date, BorderLayout.EAST);
        return bar;
    }

    // looks up the typed ID. a match shows up in the sidebar, and no match says so there
    private void findPatient() {
        String id = findField.getText().trim();
        if (id.isEmpty()) {
            return; // nothing typed, so nothing to do
        }
        Patient match = registry.getPatientByID(id);
        if (match != null) {
            showInSidebar(match);
        } else {
            selectedPatient.showNotFound(id);
        }
    }

    // updates how many patients are waiting in the status bar
    private void updateCounts() {
        countsLabel.setText(waitingRoom.size() + " waiting");
    }
}
