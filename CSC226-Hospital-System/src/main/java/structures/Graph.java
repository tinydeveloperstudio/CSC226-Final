package hospital_graph;

import java.util.List;

public class Graph {

    //adds the location
    public void addLocation(String locationName) {

    }
    
    // adds the edge of two nodes with the weight
    public void addConnection(String startingNode, String destinationNode, int distance) {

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
        return false;
    }

}