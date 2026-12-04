package structures;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.PriorityQueue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.HashSet;

public class Graph {

    private static class Route {
        String fromLocation;
        String toLocation;
        int distance;

        Route(String fromLocation, String toLocation, int distance) {
            this.fromLocation = fromLocation;
            this.toLocation = toLocation;
            this.distance = distance;
        }
    }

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
        if (!adjacencyList.containsKey(startingNode) || !adjacencyList.containsKey(destinationNode)) {
            return new ArrayList<>(); //checks if the locations exists in graph. returns an empty list if not
        }

        Map <String, Integer> distances = new HashMap<>(); //tracks shortest known distance to each location 
        Map <String, String>  previousLocations = new HashMap<>(); // remembers which location came before another
        Set <String> visitedLocations = new HashSet<>(); //tracks locations already visited
        ArrayList<Route> routes = new ArrayList<>(); // holds the routes ready to be examined  

        for (String location : adjacencyList.keySet()) {
            distances.put(location, Integer.MAX_VALUE);
        }
        distances.put(startingNode, 0); //starting distacne is 0

        routes.add(new Route(null, startingNode, 0)); //creates first route
        while (!routes.isEmpty()) {
            int smallestRouteSoFar = 0;
            for (int i = 1; i < routes.size(); i++) {
                if (routes.get(i).distance < routes.get(smallestRouteSoFar).distance) {
                    smallestRouteSoFar = i;
                }
            }
            Route currentRoute = routes.get(smallestRouteSoFar);
            routes.remove(smallestRouteSoFar);

            //checks whether the location is already visited
            String currentLocation = currentRoute.toLocation;

            if (visitedLocations.contains(currentLocation)) {
                continue;
            }
            else {
                visitedLocations.add(currentLocation);
            }

            if (currentLocation.equals(destinationNode)) {
                break;
            }

            Map<String, Integer> neighbors = adjacencyList.get(currentLocation);
            for (Map.Entry<String, Integer> neighbor : neighbors.entrySet()) {
                String neighborLocation = neighbor.getKey();
                if (visitedLocations.contains(neighborLocation)) {
                    continue;
                }
                int connectionDistance = neighbor.getValue();

                int newDistance = currentRoute.distance + connectionDistance;
                if (newDistance < distances.get(neighborLocation)) {
                    distances.put(neighborLocation, newDistance);
                    previousLocations.put(neighborLocation, currentLocation);
                    routes.add(new Route(currentLocation, neighborLocation, newDistance));
                }
            }
        }
        List<String> shortestPath = new ArrayList<>();
        String current = destinationNode;

       if (distances.get(destinationNode) == Integer.MAX_VALUE) {
            return new ArrayList<>();
        }
        while (current != null) {
            shortestPath.add(current);
            current = previousLocations.get(current);
        }
        Collections.reverse(shortestPath);
        return shortestPath;
    }

    //This method uses the destinations in findShortestPath() to return the distance.
    public int getShortestDistance(String startingNode, String destinationNode) {
        List<String> path = findShortestPath(startingNode, destinationNode);
        int totalDistance = 0;
        if (path.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < path.size() - 1; i++) {
            totalDistance += getConnectionDistance(path.get(i), path.get(i + 1));
        }
        return totalDistance;
    }
    
    //Checks is the location inputed exists.
    public boolean containsLocation (String locationName) {
        return adjacencyList.containsKey(locationName);
    }

    //Checks if the two locations are directly connected
    public boolean containsConnection(String startingNode, String destinationNode) {
        return adjacencyList.containsKey(startingNode)
            && adjacencyList.get(startingNode).containsKey(destinationNode);
    }
    // Adds the connection distance
    public int getConnectionDistance(String startingNode, String destinationNode) {
        if (!containsConnection(startingNode, destinationNode)) {
            throw new IllegalArgumentException("Connection does not exist");
        }
        return adjacencyList.get(startingNode).get(destinationNode);
    }

}