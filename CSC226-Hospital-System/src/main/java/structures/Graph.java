package structures;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class Graph {

    private Map<String, Map<String, Integer>> adjacencyList = new HashMap<>();

    //adds the location
    public void addLocation(String locationName) {
        adjacencyList.putIfAbsent(locationName, new HashMap<>()); //ifAbsent() checks if the location already exists 
        // if it doesn't it adds the location
    }
    
    // adds the edge of two nodes with the weight
    public void addConnection(String startingNode, String destinationNode, int distance) {
        if (distance <= 0) {
            throw new IllegalArgumentException("Distance must be larger than zero");
        }
        if (!containsLocation(startingNode) || !containsLocation(destinationNode)) {
            throw new IllegalArgumentException("Location does not exist.");
        }
        adjacencyList.get(startingNode).put(destinationNode, distance);
        adjacencyList.get(destinationNode).put(startingNode, distance);
    }

    //This method displays the shortest path as a list.
    public List<String> findShortestPath(String startingNode, String destinationNode) {
        return null;
    }

    //This method uses the destinations in findShortestPath() to return the distance.
    public int getShortestDistance(String startingNode, String destinationNode) {
        return -1;
    }
    
    //Checks is the location inputed exists.
    public boolean containsLocation (String locationName) {
        return adjacencyList.containsKey(locationName);
    }

}