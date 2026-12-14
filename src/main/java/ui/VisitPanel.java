package ui;

// imports (other files)
import model.Patient;
import model.Seniority;
import model.StaffMember;
import service.Result;
import service.Visit;
import service.VisitService;
import service.VisitStatus;

// imports (dependencies)
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

// visit tab (wireframe screen C). shows one patient's visit and lets you assign staff and complete it.
// every button goes through VisitService, so the rules (assign once, complete once, nobody available)
// live there and not here. the buttons stay clickable on purpose: a second Complete gets a clear
// "nothing changed" message from the service, which is what the demo video shows
public class VisitPanel extends JPanel {
    private static final int TEXT_WIDTH = 520;

    private final VisitService visitService;
    private final Runnable onChange; // refreshes the dashboard, counts, and saves after anything works

    private final JTextField patientIdField = new JTextField(10);
    private final JLabel visitValue = new JLabel();
    private final JLabel patientValue = new JLabel();
    private final JLabel triageValue = new JLabel();
    private final JLabel statusValue = new JLabel();
    private final JLabel staffValue = new JLabel();
    private final JLabel careValue = new JLabel();
    private final JComboBox<Seniority> seniorityBox = new JComboBox<>(Seniority.values());
    private final JButton assignButton = UiKit.primaryButton("Assign staff");
    private final JButton completeButton = new JButton("Complete visit");
    private final JTextField careField = new JTextField(18);
    private final JButton recordButton = new JButton("Record care");
    private final JLabel messageLabel = new JLabel(" ");
    private final JPanel details = new JPanel(new GridBagLayout());
    private final JPanel actions = new JPanel();

    private String currentPatientId; // whose visit is on screen, or null

    public VisitPanel(VisitService visitService, Runnable onChange) {
        super(new BorderLayout());
        this.visitService = visitService;
        this.onChange = onChange;
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14)); // space around the edges

        // names so tests (and our video checklist) can find each part
        patientIdField.setName("visitPatientId");
        seniorityBox.setName("visitSeniority");
        assignButton.setName("assignButton");
        completeButton.setName("completeButton");
        careField.setName("careField");
        recordButton.setName("recordButton");
        messageLabel.setName("visitMessage");
        statusValue.setName("visitStatus");
        staffValue.setName("visitStaff");
        visitValue.setName("visitId");
        careValue.setName("visitCare");

        // look up any patient's visit by ID (the sidebar's Open visit button fills this in too)
        JButton openButton = new JButton("Open");
        openButton.setName("openVisitByIdButton");
        openButton.addActionListener(e -> showVisit(patientIdField.getText()));
        patientIdField.addActionListener(e -> showVisit(patientIdField.getText())); // Enter works too
        JPanel lookup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        lookup.setOpaque(false);
        lookup.add(new JLabel("Patient ID"));
        lookup.add(patientIdField);
        lookup.add(openButton);

        // the visit's details, label on the left and value on the right
        addDetailRow(0, "Visit", visitValue);
        addDetailRow(1, "Patient", patientValue);
        addDetailRow(2, "Triage", triageValue);
        addDetailRow(3, "Status", statusValue);
        addDetailRow(4, "Staff", staffValue);
        addDetailRow(5, "Care", careValue);
        details.setOpaque(false);

        // assign: pick the lowest seniority that can handle this visit, and the roster picks who
        seniorityBox.setSelectedItem(Seniority.NURSE);
        assignButton.addActionListener(e -> assign());
        JPanel assignRow = row(new JLabel("Needs at least"), seniorityBox, assignButton);

        // complete: lowers the staff member's workload once
        completeButton.addActionListener(e -> complete());
        recordButton.addActionListener(e -> recordCare());
        JPanel completeRow = row(completeButton);

        // record care turns on once care records are linked to visits (Eliseo's part)
        careField.setEnabled(false);
        recordButton.setEnabled(false);
        recordButton.setToolTipText("Turns on once care records are linked to visits.");
        JPanel careRow = row(new JLabel("Care action"), careField, recordButton);

        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        actions.setOpaque(false);
        for (JPanel part : new JPanel[] { assignRow, completeRow, careRow }) {
            part.setAlignmentX(LEFT_ALIGNMENT);
            actions.add(part);
            actions.add(Box.createVerticalStrut(10));
        }

        // stacks everything top to bottom inside one white card
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JLabel title = UiKit.title("Patient visit", 16f);
        for (JComponent part : new JComponent[] { title, lookup, details, actions, messageLabel }) {
            part.setAlignmentX(LEFT_ALIGNMENT);
        }
        body.add(title);
        body.add(Box.createVerticalStrut(10));
        body.add(lookup);
        body.add(Box.createVerticalStrut(14));
        body.add(details);
        body.add(Box.createVerticalStrut(14));
        body.add(actions);
        body.add(Box.createVerticalStrut(4));
        body.add(messageLabel);

        add(UiKit.card(body), BorderLayout.NORTH); // NORTH keeps the card from stretching down the screen
        clear();
    }

    // shows a patient's visit. a waiting patient gets a visit opened for them the first time
    public void showVisit(String patientId) {
        Result<Visit> result = visitService.getVisit(patientId);
        if (!result.isSuccess()) {
            clear();
            showMessage(result.getMessage(), true);
            return;
        }
        Visit visit = result.getData();
        currentPatientId = visit.getPatient().getPatientID();
        patientIdField.setText(currentPatientId);
        fill(visit);
        showMessage(result.getMessage(), false);
    }

    private void assign() {
        if (currentPatientId == null) {
            showMessage("Open a patient's visit first.", true);
            return;
        }
        Result<StaffMember> result = visitService.assignStaff(currentPatientId, (Seniority) seniorityBox.getSelectedItem());
        refreshVisit();
        showMessage(result.getMessage(), !result.isSuccess());
        if (result.isSuccess()) {
            onChange.run(); // the patient left the waiting list, so the dashboard and counts change
        }
    }

    private void complete() {
        if (currentPatientId == null) {
            showMessage("Open a patient's visit first.", true);
            return;
        }
        Result<Visit> result = visitService.completeVisit(currentPatientId);
        refreshVisit();
        showMessage(result.getMessage(), !result.isSuccess());
        if (result.isSuccess()) {
            onChange.run();
        }
    }
    private void recordCare() {
        if (currentPatientId == null) {
            showMessage("Open a patient's visit first.", true);
            return;
        }

        Result<String> result = visitService.recordCare(
                currentPatientId, careField.getText());

        refreshVisit(); // the new action shows up at the top of the Care row
        showMessage(result.getMessage(), !result.isSuccess());

        if (result.isSuccess()) {
            careField.setText("");
            onChange.run();
        }
    }

    // redraws the details after an action, without replacing the action's message
    private void refreshVisit() {
        Result<Visit> result = visitService.getVisit(currentPatientId);
        if (result.isSuccess()) {
            fill(result.getData());
        }
    }

    private void fill(Visit visit) {
        Patient p = visit.getPatient();
        visitValue.setText(visit.getVisitID());
        patientValue.setText(UiKit.displayName(p) + "  ·  ID " + p.getPatientID());
        triageValue.setIcon(TriageLevels.badge(p.getTriageLevel()));
        triageValue.setText(TriageLevels.name(p.getTriageLevel()));
        statusValue.setText(statusText(visit.getStatus()));
        StaffMember staff = visit.getAssignedStaff();
        staffValue.setText(staff == null ? "Not assigned"
                : staff.getName() + " (" + staff.getStaffId() + ", " + staff.getSeniority()
                        + ")  ·  workload " + staff.getCaseLoad());

        careValue.setText(UiKit.careList(visitService.getCare(p.getPatientID()), 5)); // newest first

        boolean canRecordCare = visit.getStatus() == VisitStatus.ASSIGNED;
        
        careField.setEnabled(canRecordCare);
        recordButton.setEnabled(canRecordCare);

        details.setVisible(true);
        actions.setVisible(true);
    }

    private void clear() {
        currentPatientId = null;
        details.setVisible(false);
        actions.setVisible(false);
        showMessage("Pick a patient on the Dashboard and click Open visit, or type a patient ID above.", false);
        messageLabel.setForeground(UiKit.MUTED);
    }

    private void showMessage(String text, boolean isError) {
        messageLabel.setForeground(isError ? UiKit.ERROR : UiKit.SUCCESS);
        messageLabel.setText(UiKit.wrap(text, TEXT_WIDTH));
    }

    private static String statusText(VisitStatus status) {
        switch (status) {
            case WAITING:
                return "Waiting for staff";
            case ASSIGNED:
                return "Assigned";
            default:
                return "Complete";
        }
    }

    // one row of controls, left to right
    private static JPanel row(JComponent... parts) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        for (JComponent part : parts) {
            row.add(part);
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    // a gray label on the left with its value on the right, like the sidebar
    private void addDetailRow(int rowIndex, String name, JLabel value) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = rowIndex;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 0, 3, 16);
        c.gridx = 0;
        JLabel label = new JLabel(name);
        label.setForeground(UiKit.MUTED);
        details.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        c.insets = new Insets(3, 0, 3, 0);
        details.add(value, c);
    }

}
