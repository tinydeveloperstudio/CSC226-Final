package ui;

// imports (other files)
import model.Patient;
import model.StaffMember;
import model.TreatmentRecord;
import service.Visit;
import service.VisitStatus;

// imports (dependencies)
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.util.function.Consumer;
import java.util.List;

// the at-a-glance sidebar from our research brief (left side of every wireframe screen).
// shows one patient's key info on every tab. the dashboard, patient tab, and find patient by ID
// decide which patient it shows. it only displays a patient and never changes one
public class SelectedPatientPanel extends JPanel {
    private static final int TEXT_WIDTH = 198; // how wide wrapped text can get inside the sidebar

    // the parts that change when a different patient is shown
    private final JLabel heading = UiKit.title("No patient selected", 16f);
    private final JLabel subline = UiKit.muted(" ");
    private final JPanel details = new JPanel(new GridBagLayout());
    private final JLabel triageValue = new JLabel();
    private final JLabel complaintValue = new JLabel();
    private final JLabel statusValue = new JLabel();
    private final JLabel arrivedValue = new JLabel();
    private final JLabel staffValue = new JLabel();
    private final JLabel locationValue = new JLabel();
    private final JPanel recentCare = new JPanel();
    private final JButton openVisitButton = new JButton("Open visit");
    private Patient shownPatient;                 // whoever is in the sidebar right now
    private Consumer<Patient> onOpenVisit = p -> { }; // MainWindow sets this to jump to the Visit tab

    public SelectedPatientPanel() {
        super(new BorderLayout());
        setName("selectedPatient");
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(230, 0)); // fixed width, full height
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, UiKit.BORDER), // thin line on the right edge
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));

        heading.setName("selectedName");
        subline.setName("selectedSubline");

        // the label/value rows (Triage, Complaint, Status, ...)
        addDetailRow(0, "Triage", triageValue);
        addDetailRow(1, "Complaint", complaintValue);
        addDetailRow(2, "Status", statusValue);
        addDetailRow(3, "Arrived", arrivedValue);
        addDetailRow(4, "Staff", staffValue);
        addDetailRow(5, "Location", locationValue);
        details.setOpaque(false);

        // recent care section (care records come after the prototype)
        recentCare.setLayout(new BoxLayout(recentCare, BoxLayout.Y_AXIS));
        recentCare.setOpaque(false);
        recentCare.add(UiKit.muted("Recent care"));
        recentCare.add(Box.createVerticalStrut(4));
        recentCare.add(new JLabel("Nothing recorded yet"));

        // stacks everything top to bottom. BoxLayout needs everything lined up on the left
        JLabel caption = UiKit.muted("Selected patient");
        for (JLabel label : new JLabel[] { caption, heading, subline }) {
            label.setAlignmentX(LEFT_ALIGNMENT);
        }
        details.setAlignmentX(LEFT_ALIGNMENT);
        recentCare.setAlignmentX(LEFT_ALIGNMENT);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(caption);
        top.add(Box.createVerticalStrut(10));
        top.add(heading);
        top.add(Box.createVerticalStrut(2));
        top.add(subline);
        top.add(Box.createVerticalStrut(14));
        top.add(details);
        top.add(Box.createVerticalStrut(16));
        top.add(recentCare);

        // open visit button at the bottom, on whenever a patient is showing
        openVisitButton.setName("openVisitButton");
        openVisitButton.setEnabled(false);
        openVisitButton.addActionListener(e -> {
            if (shownPatient != null) {
                onOpenVisit.accept(shownPatient);
            }
        });

        add(top, BorderLayout.NORTH);
        add(openVisitButton, BorderLayout.SOUTH);
        clear();
    }

    // whoever is in the sidebar right now, or null
    public Patient getShownPatient() {
        return shownPatient;
    }

    // swaps in the visit's status and staff once the patient has a visit
    public void showVisit(Visit visit) {
        if (visit == null) {
            return;
        }
        VisitStatus status = visit.getStatus();
        statusValue.setText(status == VisitStatus.WAITING ? "Waiting for staff"
                : status == VisitStatus.ASSIGNED ? "Assigned" : "Visit complete");
        StaffMember staff = visit.getAssignedStaff();
        staffValue.setText(staff == null ? "Not assigned" : staff.getName() + " (" + staff.getStaffId() + ")");
    }

    // fills Recent care with the newest few actions on the patient's visit, newest first
    public void showCare(List<TreatmentRecord> care) {
        recentCare.removeAll();
        recentCare.add(UiKit.muted("Recent care"));
        recentCare.add(Box.createVerticalStrut(4));
        JLabel list = new JLabel(care.isEmpty() ? "Nothing recorded yet" : UiKit.careList(care, 3));
        list.setName("sidebarCare");
        recentCare.add(list);
        recentCare.revalidate();
        recentCare.repaint();
    }

    // what happens when someone clicks Open visit
    public void setOnOpenVisit(Consumer<Patient> listener) {
        onOpenVisit = listener;
    }

    // shows one patient's summary
    public void showPatient(Patient p) {
        shownPatient = p;
        openVisitButton.setEnabled(true);
        heading.setText(UiKit.displayName(p));
        subline.setText(p.getAge() + "y, ID " + p.getPatientID());
        triageValue.setIcon(TriageLevels.badge(p.getTriageLevel()));
        triageValue.setText(TriageLevels.name(p.getTriageLevel()));
        complaintValue.setText(UiKit.wrap(p.getChiefComplaint(), 125)); // long complaints wrap instead of getting cut off
        statusValue.setText(p.getCurrentStage());
        arrivedValue.setText(UiKit.hour(p.getArrivalHour()));
        staffValue.setText("Not assigned"); // staff assignment comes after the prototype
        locationValue.setText(p.getAssignedRoom());
        details.setVisible(true);
        recentCare.setVisible(true);
    }

    // what find shows when nobody has that ID
    public void showNotFound(String patientId) {
        shownPatient = null;
        openVisitButton.setEnabled(false);
        heading.setText(UiKit.wrap("No patient with ID " + patientId, TEXT_WIDTH));
        subline.setText(UiKit.wrap("Check the ID, or register them as a new patient on the Patient tab.", TEXT_WIDTH));
        details.setVisible(false);
        recentCare.setVisible(false);
    }

    // back to the empty "No patient selected" message
    public void clear() {
        shownPatient = null;
        openVisitButton.setEnabled(false);
        heading.setText("No patient selected");
        subline.setText(UiKit.wrap("Find someone by ID, or pick a row on the Dashboard. "
                + "A patient you register is selected automatically.", TEXT_WIDTH));
        details.setVisible(false);
        recentCare.setVisible(false);
    }

    // adds one gray label on the left with its value on the right
    private void addDetailRow(int row, String name, JLabel value) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(3, 0, 3, 10);
        c.gridx = 0;
        details.add(UiKit.muted(name), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        details.add(value, c);
    }
}
