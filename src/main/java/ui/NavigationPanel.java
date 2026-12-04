package ui;

// imports (other files)
import service.LayoutService;
import service.LayoutSummary;
import service.Result;
import service.Route;

// imports (dependencies)
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.util.List;

// navigation tab (wireframe screen D, hospital map). the right card loads the map through LayoutService
// and shows how many locations and hallways the graph has. the left card picks a From and To location
// and asks LayoutService.findRoute for the shortest route, so no graph logic lives in this panel.
// a missing map only breaks this tab, not the rest of the app
public class NavigationPanel extends JPanel {
    private final LayoutService layoutService;
    private final String layoutPath;
    private final JLabel resultLabel = new JLabel(" "); // the counts, or the error
    private final JComboBox<String> fromBox = new JComboBox<>(); // where you're starting
    private final JComboBox<String> toBox = new JComboBox<>();   // where you're going
    private final JButton findRouteButton = UiKit.primaryButton("Find route");
    private final JLabel routeLabel = new JLabel(" ");  // the stops, or why there's no route
    private final JLabel weightLabel = new JLabel(" "); // "Total weight: 15"

    public NavigationPanel(LayoutService layoutService, String layoutPath) {
        super(new BorderLayout(14, 14));
        this.layoutService = layoutService;
        this.layoutPath = layoutPath;
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // left card: pick From and To, then find the shortest route
        fromBox.setName("routeFrom");
        toBox.setName("routeTo");
        findRouteButton.setName("findRouteButton");
        routeLabel.setName("routeResult");
        weightLabel.setName("routeWeight");
        weightLabel.setFont(weightLabel.getFont().deriveFont(java.awt.Font.BOLD));
        findRouteButton.addActionListener(e -> findRoute());

        JLabel routeTitle = UiKit.title("Find a route", 14f);
        JLabel routeHint = UiKit.mutedWrapped("Pick where you're starting and where you're going.", 215);
        JPanel fromField = UiKit.labeled("From", fromBox);
        JPanel toField = UiKit.labeled("To", toBox);
        // BoxLayout stretches panels to fill the height unless we cap them
        for (JPanel field : new JPanel[] { fromField, toField }) {
            field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));
        }
        JPanel routeBody = new JPanel();
        routeBody.setLayout(new BoxLayout(routeBody, BoxLayout.Y_AXIS));
        for (JComponent part : new JComponent[] { routeTitle, routeHint, fromField, toField,
                findRouteButton, routeLabel, weightLabel }) {
            part.setAlignmentX(LEFT_ALIGNMENT);
        }
        routeBody.add(routeTitle);
        routeBody.add(Box.createVerticalStrut(8));
        routeBody.add(routeHint);
        routeBody.add(Box.createVerticalStrut(10));
        routeBody.add(fromField);
        routeBody.add(Box.createVerticalStrut(8));
        routeBody.add(toField);
        routeBody.add(Box.createVerticalStrut(12));
        routeBody.add(findRouteButton);
        routeBody.add(Box.createVerticalStrut(12));
        routeBody.add(routeLabel);
        routeBody.add(Box.createVerticalStrut(4));
        routeBody.add(weightLabel);
        JPanel routeColumn = new JPanel(new BorderLayout());
        routeColumn.setOpaque(false);
        routeColumn.setPreferredSize(new Dimension(250, 0));
        routeColumn.add(UiKit.card(routeBody), BorderLayout.NORTH);

        // right card: the map counts and a reload button
        resultLabel.setName("layoutResult");
        resultLabel.setFont(resultLabel.getFont().deriveFont(14f));
        JButton reloadButton = new JButton("Reload map");
        reloadButton.setName("reloadMapButton");
        reloadButton.addActionListener(e -> reload());

        JLabel mapTitle = UiKit.title("Hospital map", 14f);
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttonRow.add(reloadButton);
        JLabel drawingNote = UiKit.muted("Drawing the floor map is an optional extension for later.");
        // BoxLayout needs everything lined up on the left
        for (JComponent part : new JComponent[] { mapTitle, resultLabel, buttonRow, drawingNote }) {
            part.setAlignmentX(LEFT_ALIGNMENT);
        }

        JPanel mapBody = new JPanel();
        mapBody.setLayout(new BoxLayout(mapBody, BoxLayout.Y_AXIS));
        mapBody.add(mapTitle);
        mapBody.add(Box.createVerticalStrut(10));
        mapBody.add(resultLabel);
        mapBody.add(Box.createVerticalStrut(10));
        mapBody.add(buttonRow);
        mapBody.add(Box.createVerticalStrut(10));
        mapBody.add(drawingNote);
        JPanel mapColumn = new JPanel(new BorderLayout());
        mapColumn.setOpaque(false);
        mapColumn.add(UiKit.card(mapBody), BorderLayout.NORTH);

        add(routeColumn, BorderLayout.WEST);
        add(mapColumn, BorderLayout.CENTER);
        reload();
    }

    // loads the map again and shows the counts, or the error in red
    public void reload() {
        Result<LayoutSummary> result = layoutService.loadLayout(layoutPath);
        if (result.isSuccess()) {
            LayoutSummary summary = result.getData();
            resultLabel.setForeground(Color.BLACK);
            resultLabel.setText(summary.getLocationCount() + " locations and " + summary.getConnectionCount()
                    + " hallways loaded from " + layoutPath);
            fillLocations(layoutService.getLocationNames());
        } else {
            resultLabel.setForeground(UiKit.ERROR);
            resultLabel.setText(UiKit.wrap(result.getMessage()
                    + " Routing is off until the file is fixed. The other screens still work.", 560));
            fillLocations(List.of());
        }
        showRouteMessage(" ", false);
        weightLabel.setText(" ");
    }

    // asks LayoutService for the shortest route and shows the stops and total weight, or the reason it failed
    private void findRoute() {
        String from = (String) fromBox.getSelectedItem();
        String to = (String) toBox.getSelectedItem();
        Result<Route> result = layoutService.findRoute(from, to);
        if (result.isSuccess()) {
            Route route = result.getData();
            showRouteMessage(route.describe(), false);
            weightLabel.setText("Total weight: " + route.getTotalWeight());
        } else {
            showRouteMessage(result.getMessage(), true);
            weightLabel.setText(" ");
        }
    }

    // refills both dropdowns after a (re)load and keeps what was picked if it's still on the map
    private void fillLocations(List<String> names) {
        String oldFrom = (String) fromBox.getSelectedItem();
        String oldTo = (String) toBox.getSelectedItem();
        fromBox.removeAllItems();
        toBox.removeAllItems();
        for (String name : names) {
            fromBox.addItem(name);
            toBox.addItem(name);
        }
        if (names.isEmpty()) {
            findRouteButton.setEnabled(false);
            return;
        }
        findRouteButton.setEnabled(true);
        // start from the main entrance when we can, since that's where most visitors come in
        String from = names.contains(oldFrom) ? oldFrom
                : names.contains("Main Entrance") ? "Main Entrance" : names.get(0);
        fromBox.setSelectedItem(from);
        String to = names.contains(oldTo) ? oldTo : null;
        if (to == null) {
            for (String name : names) {
                if (!name.equals(from)) {
                    to = name;
                    break;
                }
            }
        }
        toBox.setSelectedItem(to == null ? from : to);
    }

    // wrapped text so long routes don't get cut off. red for problems, black for a real route
    private void showRouteMessage(String text, boolean isError) {
        routeLabel.setForeground(isError ? UiKit.ERROR : Color.BLACK);
        routeLabel.setText(text.isBlank() ? " " : UiKit.wrap(text, 215));
    }
}
