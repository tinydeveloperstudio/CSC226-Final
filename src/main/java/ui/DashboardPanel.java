package ui;

// imports (other files)
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import model.Patient;
import model.StaffMember;
import model.TreatmentRecord;
import service.EmergencyWaitingRoom;
import service.VisitService;

// dashboard tab (wireframe screen A, the waiting room). shows who's next, then every waiting patient
// grouped by lane (lane 1 first, first-come first-served inside each lane). it only reads from the
// waiting room service and never touches the queue nodes. clicking a patient shows them in the sidebar.
// staff on shift, recent actions, and assign and call are placeholders until those features exist
public class DashboardPanel extends JPanel {
    private static final String TABLE_CARD = "table";
    private static final String EMPTY_CARD = "empty";

    // the parts that change when the waiting list changes
    private final EmergencyWaitingRoom waitingRoom;
    private final WaitingTableModel tableModel = new WaitingTableModel();
    private final JTable table = new JTable(tableModel);
    private final CardLayout listCards = new CardLayout(); // switches between the table and the "no one waiting" message
    private final JPanel listArea = new JPanel(listCards);
    private final JLabel waitingSummary = UiKit.muted(" ");
    private final JLabel nextBadge = new JLabel();
    private final JLabel nextName = UiKit.title(" ", 15f);
    private final JLabel nextDetail = UiKit.muted(" ");
    private final JButton openNextButton = UiKit.primaryButton("Open visit");
    private final JLabel staffList = new JLabel(" ");
    private final JLabel recentCareList = new JLabel(" ");
    private final VisitService visitService;
    private Patient nextPatient; // first in line, or null when nobody is waiting

    // onPatientSelected runs when someone clicks a patient (the main window uses it to fill the sidebar).
    // onOpenVisit runs when someone clicks Open visit on the next patient card
    public DashboardPanel(EmergencyWaitingRoom waitingRoom, VisitService visitService,
            Consumer<Patient> onPatientSelected, Consumer<Patient> onOpenVisit) {
        super(new BorderLayout(14, 14));
        this.waitingRoom = waitingRoom;
        this.visitService = visitService;
        openNextButton.addActionListener(e -> {
            if (nextPatient != null) {
                onOpenVisit.accept(nextPatient);
            }
        });
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // next patient on top, waiting list in the middle, staff and recent actions on the right
        add(buildNextPatientCard(), BorderLayout.NORTH);
        add(buildWaitingCard(onPatientSelected), BorderLayout.CENTER);
        add(buildSideColumn(), BorderLayout.EAST);
        refresh();
    }

    // reloads everything from the waiting room. call it after anything changes the queues
    public void refresh() {
        List<Patient> waiting = waitingRoom.getWaitingOrder();
        tableModel.setPatients(waiting);

        // summary line, like "10 patients in 4 lanes, first in, first out"
        long lanesInUse = waiting.stream().map(Patient::getTriageLevel).distinct().count();
        waitingSummary.setText(waiting.size() + " patients in " + lanesInUse + " lanes, first in, first out");
        listCards.show(listArea, waiting.isEmpty() ? EMPTY_CARD : TABLE_CARD);

        // next patient card shows the first person in line, or a message if nobody's waiting
        nextPatient = waiting.isEmpty() ? null : waiting.get(0);
        openNextButton.setEnabled(nextPatient != null);
        if (waiting.isEmpty()) {
            nextBadge.setIcon(null);
            nextName.setText("No one is waiting");
            nextDetail.setText("New patients show up here after intake.");
        } else {
            Patient next = waiting.get(0);
            nextBadge.setIcon(TriageLevels.bigBadge(next.getTriageLevel()));
            nextName.setText(UiKit.displayName(next));
            nextDetail.setText(next.getChiefComplaint() + ", arrived " + UiKit.hour(next.getArrivalHour()));
        }

        staffList.setText(staffText(visitService.getStaff()));
        recentCareList.setText(recentCareText(visitService.getRecentCare(5)));
    }

    // two short lines per staff member: their name, then their level and workload, or "off shift"
    private static String staffText(List<StaffMember> staff) {
        if (staff.isEmpty()) {
            return "No staff loaded";
        }
        StringBuilder html = new StringBuilder("<html>");
        for (int i = 0; i < staff.size(); i++) {
            StaffMember s = staff.get(i);
            String level = s.getSeniority().name().charAt(0) + s.getSeniority().name().substring(1).toLowerCase();
            String load = s.isAvailable() ? "workload " + s.getCaseLoad() : "off shift";
            html.append(i == 0 ? "" : "<br>").append(UiKit.escapeHtml(s.getName()))
                    .append("<br><font color='#6b7280'>").append(level).append("  \u00b7  ").append(load).append("</font>");
        }
        return html.append("</html>").toString();
    }

    // the newest care across the hospital, newest first, each with its patient ID
    private static String recentCareText(List<TreatmentRecord> care) {
        if (care.isEmpty()) {
            return "No care recorded yet";
        }
        StringBuilder html = new StringBuilder("<html>");
        for (int i = 0; i < care.size(); i++) {
            html.append(i == 0 ? "" : "<br>").append(care.get(i).getPatientID()).append("  \u00b7  ")
                    .append(UiKit.careLine(care.get(i)));
        }
        return html.append("</html>").toString();
    }

    // builds the "next patient" card across the top
    private JPanel buildNextPatientCard() {
        // left side: lane badge, then "Next patient", their name, and complaint
        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(UiKit.muted("Next patient"));
        text.add(nextName);
        text.add(nextDetail);
        nextName.setName("nextPatientName");

        JPanel left = new JPanel(new BorderLayout(12, 0));
        left.add(nextBadge, BorderLayout.WEST);
        left.add(text, BorderLayout.CENTER);

        // right side: opens the next patient's visit on the Visit tab, where staff get assigned
        openNextButton.setName("openNextVisitButton");
        JPanel right = new JPanel(new BorderLayout(0, 4));
        right.add(openNextButton, BorderLayout.NORTH);
        right.add(UiKit.muted("Assign staff from their visit."), BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout());
        body.add(left, BorderLayout.WEST);
        body.add(right, BorderLayout.EAST);
        return UiKit.card(body);
    }

    // builds the waiting list card with the table
    private JPanel buildWaitingCard(Consumer<Patient> onPatientSelected) {
        // table setup. sorting stays off because queue order is the whole point of this screen
        table.setName("waitingTable");
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(UiKit.HIGHLIGHT);
        table.setSelectionForeground(Color.BLACK);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new WaitingRenderer());
        int[] widths = { 40, 190, 80, 50, 240, 70 };
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // clicking a patient row shows them in the sidebar (lane header rows have no patient, so they're ignored)
        table.getSelectionModel().addListSelectionListener(e -> {
            int row = table.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0) {
                Patient patient = tableModel.patientAt(row);
                if (patient != null) {
                    onPatientSelected.accept(patient);
                }
            }
        });

        // the table, or a message when nobody's waiting
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        JLabel empty = new JLabel("No one is waiting. New patients show up here after intake.", SwingConstants.CENTER);
        empty.setForeground(UiKit.MUTED);
        listArea.add(scroll, TABLE_CARD);
        listArea.add(empty, EMPTY_CARD);

        // "Waiting" title with the summary next to it
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.add(UiKit.title("Waiting", 14f), BorderLayout.WEST);
        header.add(waitingSummary, BorderLayout.CENTER);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        JPanel body = new JPanel(new BorderLayout());
        body.add(header, BorderLayout.NORTH);
        body.add(listArea, BorderLayout.CENTER);
        JPanel card = UiKit.card(body);
        listArea.setOpaque(true); // card() made it see-through, but the table area should stay white
        listArea.setBackground(Color.WHITE);
        return card;
    }

    // right column: the staff roster with workloads, and the newest care across the hospital
    private JPanel buildSideColumn() {
        JPanel column = new JPanel(new GridLayout(2, 1, 0, 14));
        column.setOpaque(false);
        column.setPreferredSize(new Dimension(250, 0));
        staffList.setName("dashboardStaff");
        recentCareList.setName("dashboardRecentCare");
        column.add(sideCard("Staff", "Workloads and who's off shift", staffList));
        column.add(sideCard("Recent care", "All visits, newest first", recentCareList));
        return column;
    }

    // a card with a title, a gray note, and the label that refresh() fills in
    private static JPanel sideCard(String title, String note, JLabel content) {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(UiKit.title(title, 14f));
        body.add(UiKit.mutedWrapped(note, 210));
        body.add(Box.createVerticalStrut(8));
        body.add(content);
        for (Component part : body.getComponents()) {
            ((javax.swing.JComponent) part).setAlignmentX(LEFT_ALIGNMENT);
        }
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(body, BorderLayout.NORTH); // keeps the text at the top of the card
        return UiKit.card(wrapper);
    }

    // one table row: either a lane header ("Emergent, 3 waiting") or a patient in that lane
    private static final class Row {
        final int lane;
        final int laneSize;
        final int position;
        final Patient patient; // null for lane header rows

        private Row(int lane, int laneSize, int position, Patient patient) {
            this.lane = lane;
            this.laneSize = laneSize;
            this.position = position;
            this.patient = patient;
        }

        boolean isHeader() {
            return patient == null;
        }
    }

    // the table's data. read-only rows built from the waiting list, with a header row above each lane
    private static class WaitingTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = { "#", "Patient", "ID", "Age", "Chief complaint", "Arrived" };
        private final List<Row> rows = new ArrayList<>();

        // rebuilds the rows from the waiting list
        void setPatients(List<Patient> waiting) {
            rows.clear();
            for (int lane = TriageLevels.LOWEST; lane <= TriageLevels.HIGHEST; lane++) {
                // pulls out this lane's patients. waiting is already in queue order, so this keeps FIFO
                List<Patient> inLane = new ArrayList<>();
                for (Patient p : waiting) {
                    if (p.getTriageLevel() == lane) {
                        inLane.add(p);
                    }
                }
                if (inLane.isEmpty()) {
                    continue; // empty lanes don't get a header
                }
                rows.add(new Row(lane, inLane.size(), 0, null));
                for (int i = 0; i < inLane.size(); i++) {
                    rows.add(new Row(lane, inLane.size(), i + 1, inLane.get(i)));
                }
            }
            fireTableDataChanged(); // tells the table to redraw
        }

        Row rowAt(int index) {
            return rows.get(index);
        }

        Patient patientAt(int index) {
            return rows.get(index).patient;
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        // what shows in each cell
        @Override
        public Object getValueAt(int index, int column) {
            Row row = rows.get(index);
            if (row.isHeader()) {
                return column == 1 ? TriageLevels.name(row.lane) : "";
            }
            Patient p = row.patient;
            switch (column) {
                case 0: return row.position;
                case 1: return UiKit.displayName(p);
                case 2: return p.getPatientID();
                case 3: return p.getAge();
                case 4: return p.getChiefComplaint();
                case 5: return UiKit.hour(p.getArrivalHour());
                default: return "";
            }
        }
    }

    // draws the lane header rows with a badge and a light gray tint, and patient rows plain
    private class WaitingRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                       boolean hasFocus, int index, int column) {
            super.getTableCellRendererComponent(t, value, isSelected, false, index, column);
            Row row = tableModel.rowAt(index);
            setIcon(null);
            setHorizontalAlignment(LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            if (row.isHeader()) {
                setBackground(UiKit.ROW_TINT);
                setForeground(Color.BLACK);
                setFont(getFont().deriveFont(Font.BOLD));
                if (column == 0) {
                    setIcon(TriageLevels.badge(row.lane));
                } else if (column == 1) {
                    setText("<html><b>" + TriageLevels.name(row.lane) + "</b>&nbsp;&nbsp;<font color='#6B7280'>"
                            + row.laneSize + " waiting</font></html>");
                }
            } else {
                setFont(getFont().deriveFont(column == 1 ? Font.BOLD : Font.PLAIN)); // names in bold
                if (!isSelected) {
                    setBackground(Color.WHITE);
                    setForeground(Color.BLACK);
                }
            }
            return this;
        }
    }
}
