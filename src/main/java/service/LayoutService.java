package service;

import structures.Graph; //uses the hospital graph
import java.io.BufferedReader; //reads the CSV file line by line
import java.io.FileReader; // opens the CSV file
import java.io.IOException; //handles file reading errors
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class LayoutService {

    private Graph graph;
    private final Set<String> locationNames = new TreeSet<>(); // every location from the last good load, A to Z
    
    public LayoutService(Graph graph) {
        this.graph = graph;
    }
    
    public Graph getGraph() {
        return graph;
    }   

   public Result<LayoutSummary> loadLayout(String path) {

        Set<String> locations = new HashSet<>();
        int connectionCount = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {

            String line;
            reader.readLine(); // Skip CSV header

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                String[] parts = line.split(",", -1);

                // Location-only row (no hallway connection)
                if (parts.length == 1) {

                    String location = parts[0].trim();

                    locations.add(location);
                    graph.addLocation(location);
                }

                // Hallway connection row
                else if (parts.length == 3) {

                    String startingNode = parts[0].trim();
                    String destinationNode = parts[1].trim();
                    int distance = Integer.parseInt(parts[2].trim());

                    locations.add(startingNode);
                    locations.add(destinationNode);

                    graph.addLocation(startingNode);
                    graph.addLocation(destinationNode);

                    graph.addConnection(startingNode, destinationNode, distance);
                    connectionCount++;
                }
            }

            locationNames.clear();
            locationNames.addAll(locations);

            int locationCount = locations.size();

            LayoutSummary summary = new LayoutSummary(
                    locationCount,
                    connectionCount,
                    "Hospital layout loaded successfully."
            );

            return new Result<>(true, summary, "Layout loaded successfully.");

        } catch (IOException e) {
            return new Result<>(false, null,
                    "Error reading hospital layout: " + e.getMessage());
        }
    }

    // the location names for the Navigation tab's From and To dropdowns, A to Z
    public List<String> getLocationNames() {
        return new ArrayList<>(locationNames);
    }

    // finds the shortest route for the Navigation tab. the GUI only calls this, never the graph itself.
    // the success flag and message come from Result, and the stops and total weight come from Route
    public Result<Route> findRoute(String from, String to) {
        if (from == null || from.isBlank() || to == null || to.isBlank()) {
            return new Result<>(false, null, "Pick both a starting location and a destination.");
        }
        from = from.trim();
        to = to.trim();
        if (!graph.containsLocation(from)) {
            return new Result<>(false, null, "\"" + from + "\" isn't a location on the hospital map.");
        }
        if (!graph.containsLocation(to)) {
            return new Result<>(false, null, "\"" + to + "\" isn't a location on the hospital map.");
        }
        if (from.equals(to)) {
            List<String> here = new ArrayList<>();
            here.add(from);
            return new Result<>(true, new Route(here, 0), "You're already at " + from + ".");
        }

        // Dijkstra lives in Graph (Eliseo's part). it gives back the stops in order, or null when there's no route
        List<String> path = graph.findShortestPath(from, to);
        if (path == null || path.isEmpty()) {
            return new Result<>(false, null, "No route found from " + from + " to " + to + ".");
        }

        // add up each hallway along the way so the total always matches the stops we show
        int totalWeight = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            totalWeight += graph.getConnectionDistance(path.get(i), path.get(i + 1));
        }
        return new Result<>(true, new Route(path, totalWeight), "Shortest route found.");
    }

}
