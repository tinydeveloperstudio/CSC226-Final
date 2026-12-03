package service;

import structures.Graph; //uses the hospital graph
import java.io.BufferedReader; //reads the CSV file line by line
import java.io.FileReader; // opens the CSV file
import java.io.IOException; //handles file reading errors
import java.util.Set;
import java.util.HashSet;

public class LayoutService {

    private Graph graph;
    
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
            reader.readLine();
            
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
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

            int locationCount = locations.size();

            LayoutSummary summary = new LayoutSummary(locationCount, connectionCount, "Hospital layout loaded successfully.");

            return new Result<>(true, summary, "Layout loaded successfully.");

        }
        catch (IOException e) {
            return new Result<>(false, null, "Error reading hospital layout: " + e.getMessage());
        }
    }

}