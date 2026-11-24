package ui;

// imports (other files)
import model.Patient;
import service.EmergencyWaitingRoom;
import service.IntakeService;
import service.PatientRegistry;

// imports (dependencies)
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;

// patient tab (wireframe screen B, patient intake). collects a new fictional patient in two parts
// (the Patient and This visit) and hands it to IntakeService. the save handler stays thin: it turns
// the text boxes into values, calls the service, and shows what came back. the rules (blank fields,
// duplicate IDs) live in IntakeService so they can be tested without the GUI.
// the waiting lanes card on the right shows where the new patient will land
public class PatientPanel extends JPanel {
    // services and what to do after a successful intake
    private final IntakeService intakeService;
    private final PatientRegistry registry;              // only for the duplicate ID check
    private final EmergencyWaitingRoom waitingRoom;          // read only, for the lane counts
    private final Consumer<Patient> onPatientRegistered;     // the main window refreshes and selects the new patient

    // form fields (names make them easy to find in tests and screenshots)
    private final JTextField firstNameField = field("firstNameField");
    private final JTextField lastNameField = field("lastNameField");
    private final JTextField patientIdField = field("patientIdField");
    private final JTextField ageField = field("ageField");
    private final JTextField insuranceField = field("insuranceField");
    private final JTextField complaintField = field("complaintField");
    private final JSpinner arrivalHourSpinner = new JSpinner(new SpinnerNumberModel(currentHour(), 0, 23, 1));
    private final ButtonGroup triageGroup = new ButtonGroup(); // only one triage level at a time
    private final JToggleButton[] triageButtons = new JToggleButton[TriageLevels.HIGHEST + 1];
    private final JLabel messageLabel = new JLabel(" ");

    // waiting lanes card on the right
    private final JPanel[] laneRows = new JPanel[TriageLevels.HIGHEST + 1];
    private final JLabel[] laneCounts = new JLabel[TriageLevels.HIGHEST + 1];
    private final JLabel laneHint = new JLabel();

        public PatientPanel(IntakeService intakeService, PatientRegistry registry, EmergencyWaitingRoom waitingRoom,
                        Consumer<Patient> onPatientRegistered) {
        super(new BorderLayout(14, 14));
        this.registry = registry;
        this.intakeService = intakeService;
        this.waitingRoom = waitingRoom;
        this.onPatientRegistered = onPatientRegistered;
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // form card in the middle (NORTH keeps it at the top instead of stretching)
        JPanel formColumn = new JPanel(new BorderLayout());
        formColumn.setOpaque(false);
        formColumn.add(UiKit.card(buildForm()), BorderLayout.NORTH);

        // waiting lanes card on the right
        JPanel lanesColumn = new JPanel(new BorderLayout());
        lanesColumn.setOpaque(false);
        lanesColumn.setPreferredSize(new Dimension(250, 0));
        lanesColumn.add(UiKit.card(buildLanes()), BorderLayout.NORTH);

        add(formColumn, BorderLayout.CENTER);
        add(lanesColumn, BorderLayout.EAST);
        refreshLanes();
    }

    // updates the lane counts, highlights the picked lane, and says where the new patient would land
    public void refreshLanes() {
        int[] counts = laneCounts();
        Integer selected = selectedTriageLevel();
        for (int level = TriageLevels.LOWEST; level <= TriageLevels.HIGHEST; level++) {
            laneCounts[level].setText(counts[level] + " waiting");
            boolean isSelected = selected != null && selected == level;
            laneRows[level].setOpaque(isSelected); // only the picked lane gets the blue background
            laneRows[level].setBackground(UiKit.HIGHLIGHT);
            laneRows[level].repaint();
        }
        String hint = selected == null
                ? "Pick a triage level to see where the new patient lands."
                : "A new lane " + selected + " patient joins the back as #" + (counts[selected] + 1) + ".";
        laneHint.setText(UiKit.wrap(hint, 215));
    }

    // builds the form, one row at a time from top to bottom
    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 8, 0);

        // title and subtitle
        c.gridy = 0;
        form.add(UiKit.title("Register a patient", 16f), c);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 14, 0);
        form.add(UiKit.muted("Everything is required except insurance. Use fictional data only."), c);

        // "Patient" section: the person, which stays the same across visits
        c.insets = new Insets(0, 0, 8, 0);
        c.gridy = 2;
        form.add(section("Patient"), c);
        c.gridy = 3;
        form.add(row(new int[] { 1, 1 },
                UiKit.labeled("First name", firstNameField), UiKit.labeled("Last name", lastNameField)), c);
        c.gridy = 4;
        form.add(row(new int[] { 2, 1, 2 }, UiKit.labeled("Patient ID", patientIdField),
                UiKit.labeled("Age", ageField), UiKit.labeled("Insurance ID (optional)", insuranceField)), c);
        c.gridy = 5;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(UiKit.muted("Must not match an existing patient."), c);
        c.gridy = 6;
        form.add(new JSeparator(), c);

        // "This visit" section: why they came in today
        c.insets = new Insets(0, 0, 8, 0);
        c.gridy = 7;
        form.add(section("This visit"), c);
        arrivalHourSpinner.setName("arrivalHourSpinner");
        c.gridy = 8;
        form.add(row(new int[] { 4, 1 }, UiKit.labeled("Chief complaint", complaintField),
                UiKit.labeled("Arrived (hour)", arrivalHourSpinner)), c);
        c.gridy = 9;
        c.insets = new Insets(4, 0, 4, 0);
        form.add(new JLabel("Triage level"), c);
        c.gridy = 10;
        c.insets = new Insets(0, 0, 4, 0);
        form.add(buildTriageButtons(), c);
        c.gridy = 11;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(UiKit.muted("The triage nurse picks this. The program only uses it to choose the lane."), c);
        c.gridy = 12;
        form.add(new JSeparator(), c);

        // save and clear buttons
        JButton saveButton = UiKit.primaryButton("Save and add to waiting room");
        saveButton.setName("saveButton");
        saveButton.addActionListener(e -> save());
        JButton clearButton = new JButton("Clear");
        clearButton.setName("clearButton");
        clearButton.addActionListener(e -> {
            clearForm();
            showMessage(" ", Color.BLACK);
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(saveButton);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(clearButton);
        c.gridy = 13;
        c.insets = new Insets(0, 0, 8, 0);
        form.add(buttons, c);

        // success or error message under the buttons
        messageLabel.setName("messageLabel");
        c.gridy = 14;
        c.insets = new Insets(0, 0, 0, 0);
        form.add(messageLabel, c);

        // pressing Enter in any text box saves, same as clicking the button
        for (JTextField f : textFields()) {
            f.addActionListener(e -> save());
        }
        return form;
    }

    // the four triage toggle buttons with their lane badges
    private JPanel buildTriageButtons() {
        JPanel buttons = new JPanel(new GridLayout(1, 4, 8, 0));
        for (int level = TriageLevels.LOWEST; level <= TriageLevels.HIGHEST; level++) {
            JToggleButton button = new JToggleButton(TriageLevels.name(level), TriageLevels.badge(level));
            button.setName("triage" + level);
            button.setHorizontalAlignment(JToggleButton.LEFT);
            button.setIconTextGap(8);
            button.putClientProperty("FlatLaf.style", "selectedBackground: #DCE7F7; selectedForeground: #000000"); // light blue when picked
            button.addItemListener(e -> refreshLanes()); // updates the lanes card whenever the pick changes
            triageButtons[level] = button;
            triageGroup.add(button);
            buttons.add(button);
        }
        return buttons;
    }

    // the waiting lanes card: one row per lane with how many are waiting, plus the hint under them
    private JPanel buildLanes() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JLabel title = UiKit.title("Waiting lanes", 14f);
        title.setAlignmentX(LEFT_ALIGNMENT);
        body.add(title);
        body.add(Box.createVerticalStrut(8));
        for (int level = TriageLevels.LOWEST; level <= TriageLevels.HIGHEST; level++) {
            JPanel row = new JPanel(new BorderLayout());
            row.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            JLabel name = new JLabel(TriageLevels.name(level), TriageLevels.badge(level), JLabel.LEFT);
            name.setIconTextGap(8);
            laneCounts[level] = UiKit.muted("");
            laneCounts[level].setName("laneCount" + level);
            row.add(name, BorderLayout.WEST);
            row.add(laneCounts[level], BorderLayout.EAST);
            laneRows[level] = row;
            body.add(row);
        }
        body.add(Box.createVerticalStrut(10));
        laneHint.setName("laneHint");
        laneHint.setForeground(UiKit.MUTED);
        laneHint.setFont(laneHint.getFont().deriveFont(12f));
        laneHint.setAlignmentX(LEFT_ALIGNMENT);
        body.add(laneHint);
        return body;
    }

    // turns the inputs into values, calls the service, and shows the result
    private void save() {
        // age and triage have to be real values before the service can check anything else
        List<String> inputProblems = new ArrayList<>();
        Integer age = parseWholeNumber(ageField.getText());
        if (age == null) {
            inputProblems.add("Age must be a whole number, like 29.");
        }
        Integer triageLevel = selectedTriageLevel();
        if (triageLevel == null) {
            inputProblems.add("Pick a triage level.");
        }
        if (!inputProblems.isEmpty()) {
            showErrors(inputProblems);
            return;
        }

        // Beck's IntakeService saves without checking anything, so the blank and duplicate checks happen here
        String id = patientIdField.getText().trim();
        if (id.isEmpty() || firstNameField.getText().isBlank() || lastNameField.getText().isBlank()
                || complaintField.getText().isBlank()) {
            showErrors(List.of("Fill in the first name, last name, patient ID, and chief complaint."));
            return;
        }
        Patient existing = registry.getPatientByID(id);
        if (existing != null) {
            String owner = existing.getFirstName() + " " + existing.getLastName();
            showErrors(List.of(id + " already belongs to " + owner + "."));
            return;
        }

        // saves through Beck's IntakeService, then puts the new patient at the back of their lane
        Patient p = intakeService.registerPatient(id, firstNameField.getText().trim(),
                lastNameField.getText().trim(), age, complaintField.getText().trim(), triageLevel,
                "Waiting", "Waiting Room", (Integer) arrivalHourSpinner.getValue(),
                insuranceField.getText().trim());
        int position = laneCounts()[p.getTriageLevel()]; // they're the last one in their lane now
        clearForm();
        showMessage(UiKit.displayName(p) + " was registered and is #" + position + " in lane "
                + p.getTriageLevel() + ".", UiKit.SUCCESS);
        onPatientRegistered.accept(p); // lets the main window refresh the dashboard and sidebar
    }

    // counts how many patients are waiting in each lane
    private int[] laneCounts() {
        int[] counts = new int[TriageLevels.HIGHEST + 1];
        for (Patient p : waitingRoom.getWaitingInOrder()) {
            int level = p.getTriageLevel();
            if (level >= TriageLevels.LOWEST && level <= TriageLevels.HIGHEST) {
                counts[level]++;
            }
        }
        return counts;
    }

    // which triage button is picked, or null if none
    private Integer selectedTriageLevel() {
        for (int level = TriageLevels.LOWEST; level <= TriageLevels.HIGHEST; level++) {
            if (triageButtons[level] != null && triageButtons[level].isSelected()) {
                return level;
            }
        }
        return null;
    }

    // empties every field and resets the arrival hour to now
    private void clearForm() {
        for (JTextField f : textFields()) {
            f.setText("");
        }
        triageGroup.clearSelection();
        arrivalHourSpinner.setValue(currentHour());
        refreshLanes();
        firstNameField.requestFocusInWindow(); // puts the cursor back in the first box
    }

    // shows a red list of what to fix
    private void showErrors(List<String> errors) {
        StringBuilder html = new StringBuilder("<html>Nothing was saved. Please fix:");
        for (String error : errors) {
            html.append("<br>&bull; ").append(UiKit.escapeHtml(error));
        }
        showMessage(html.append("</html>").toString(), UiKit.ERROR);
    }

    private void showMessage(String text, Color color) {
        messageLabel.setForeground(color);
        messageLabel.setText(text);
    }

    private JTextField[] textFields() {
        return new JTextField[] { firstNameField, lastNameField, patientIdField, ageField, insuranceField,
                complaintField };
    }

    // small gray bold section label, like "Patient" or "This visit"
    private static JLabel section(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UiKit.MUTED);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }

    // puts fields side by side, with widths in the given proportions (like 2:1:2)
    private static JPanel row(int[] weights, JComponent... cells) {
        JPanel row = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = 0;
        for (int i = 0; i < cells.length; i++) {
            c.gridx = i;
            c.weightx = weights[i];
            c.insets = new Insets(0, 0, 0, i < cells.length - 1 ? 12 : 0);
            row.add(cells[i], c);
        }
        return row;
    }

    // turns text into a whole number, or null if it isn't one
    private static Integer parseWholeNumber(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int currentHour() {
        return LocalTime.now().getHour();
    }

    private static JTextField field(String name) {
        JTextField f = new JTextField(10);
        f.setName(name);
        return f;
    }
}
