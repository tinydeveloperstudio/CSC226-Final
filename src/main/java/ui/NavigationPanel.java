package ui;

// imports (other files)
import service.LayoutService;
import service.LayoutSummary;
import service.Result;

// imports (dependencies)
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

// navigation tab (wireframe screen D, hospital map). for the prototype it loads the map through
// LayoutService and shows how many locations and hallways the graph has. find a route plugs in on the
// left once Dijkstra is ready. a missing map only breaks this tab, not the rest of the app
public class NavigationPanel extends JPanel {
    private final LayoutService layoutService;
    private final String layoutPath;
    private final JLabel resultLabel = new JLabel(" "); // the counts, or the error

    public NavigationPanel(LayoutService layoutService, String layoutPath) {
        super(new BorderLayout(14, 14));
        this.layoutService = layoutService;
        this.layoutPath = layoutPath;
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // left card: find a route, turned off until Dijkstra is ready
        JPanel routeBody = new JPanel();
        routeBody.setLayout(new BoxLayout(routeBody, BoxLayout.Y_AXIS));
        routeBody.add(UiKit.title("Find a route", 14f));
        routeBody.add(Box.createVerticalStrut(8));
        routeBody.add(UiKit.mutedWrapped("Pick a From and To location and get the shortest route. "
                + "This turns on once Dijkstra is ready.", 215));
        routeBody.add(Box.createVerticalStrut(10));
        JButton findRoute = UiKit.primaryButton("Find route");
        findRoute.setEnabled(false);
        routeBody.add(findRoute);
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
        } else {
            resultLabel.setForeground(UiKit.ERROR);
            resultLabel.setText(UiKit.wrap(result.getMessage()
                    + " Routing is off until the file is fixed. The other screens still work.", 560));
        }
    }
}
