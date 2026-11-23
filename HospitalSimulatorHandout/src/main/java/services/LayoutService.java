package services;

import hospital_graph.Graph; //uses the hospital graph
import java.io.BufferedReader; //reads the CSV file line by line
import java.io.FileReader; // opens the CSV file
import java.io.IOException; //handles file reading errors

public class LayoutService {

    private Graph graph;
    
    public LayoutService(Graph graph) {
        this.graph = graph;
    }
    
    public Graph getGraph() {
        return graph;
    }   

    public Result<LayoutSummary> loadLayout(String path) {

        int locationCount = 0;
        int connectionCount = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {

            String line;
            reader.readLine();
            
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                String startingNode = parts[0].trim();
                String destinationNode = parts[1].trim();
                int distance = Integer.parseInt(parts[2].trim());

                if (!graph.containsLocation(startingNode)) {
                    graph.addLocation(startingNode);
                    locationCount++;
                }

                if (!graph.containsLocation(destinationNode)) {
                    graph.addLocation(destinationNode);
                    locationCount++;
                }

                graph.addConnection(startingNode, destinationNode, distance);
                connectionCount++;
            }
            LayoutSummary summary = new LayoutSummary(locationCount, connectionCount, "Hospital layout loaded successfully.");

            return new Result<>(true, summary, "Layout loaded successfully.");

        }
        catch (IOException e) {
            return new Result<>(false, null, "Error reading hospital layout: " + e.getMessage());
        }
    }

}